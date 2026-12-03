
package sinarmartpos;

import config.Koneksi;
import offline.KoneksiOffline;

import java.awt.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class FormTransaksi extends JFrame {

    private JTextField txtKode, txtJumlah, txtBayar;
    private JLabel lblSubtotal, lblDiskon, lblTotal, lblKembalian;
    private JComboBox<String> cmbMetode;
    private JTable tabel;
    private DefaultTableModel model;

    // MODE KONEKSI
    private boolean modeOffline = false;

    public FormTransaksi() {
        KoneksiOffline.buatTabel();
        buatTabelShiftCache();

        setTitle("SINAR MART POS - Transaksi Kasir");
        setSize(1000, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel judul = new JLabel("TRANSAKSI KASIR");
        judul.setFont(new Font("Arial", Font.BOLD, 26));

        txtKode = new JTextField(15);
        txtJumlah = new JTextField("1", 5);
        txtBayar = new JTextField();

        JButton btnTambah = new JButton("Tambah Barang");
        JButton btnHapus = new JButton("Hapus Barang");

        JPanel input = new JPanel();
        input.add(new JLabel("Kode Barang:"));
        input.add(txtKode);
        input.add(new JLabel("Jumlah:"));
        input.add(txtJumlah);
        input.add(btnTambah);
        input.add(btnHapus);

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(judul, BorderLayout.NORTH);
        atas.add(input, BorderLayout.SOUTH);

        String[] kolom = {
            "Kode", "Nama Barang", "Jumlah",
            "Harga", "Total", "Harga Beli"
        };

        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setRowHeight(25);

        JPanel pembayaran = new JPanel(new GridLayout(5, 2, 10, 10));
        pembayaran.setBorder(
            BorderFactory.createTitledBorder("Pembayaran")
        );

        lblSubtotal = new JLabel("Rp0");
        lblDiskon = new JLabel("Rp0");
        lblTotal = new JLabel("Rp0");
        lblKembalian = new JLabel("Rp0");

        cmbMetode = new JComboBox<>(
            new String[]{"tunai", "qris", "transfer"}
        );

        pembayaran.add(new JLabel("Subtotal:"));
        pembayaran.add(lblSubtotal);
        pembayaran.add(new JLabel("Diskon:"));
        pembayaran.add(lblDiskon);
        pembayaran.add(new JLabel("Total Bayar:"));
        pembayaran.add(lblTotal);
        pembayaran.add(new JLabel("Metode Pembayaran:"));
        pembayaran.add(cmbMetode);
        pembayaran.add(new JLabel("Nominal Bayar:"));
        pembayaran.add(txtBayar);

        JPanel bawah = new JPanel(new BorderLayout(10, 10));

        JButton btnHitung = new JButton("Hitung Pembayaran");
        JButton btnProses = new JButton("Proses Transaksi");
        JButton btnBaru = new JButton("Transaksi Baru");

        // TOMBOL SIMULASI OFFLINE
        JButton btnKoneksi = new JButton("SIMULASI OFFLINE");

        btnKoneksi.addActionListener(e -> {
            modeOffline = !modeOffline;

            if (modeOffline) {
                btnKoneksi.setText("MODE OFFLINE AKTIF");
                btnKoneksi.setBackground(Color.RED);
                btnKoneksi.setForeground(Color.WHITE);

                JOptionPane.showMessageDialog(this,
                    "Mode offline aktif!\n"
                    + "Transaksi sekarang menggunakan SQLite.");
            } else {
                btnKoneksi.setText("SIMULASI OFFLINE");
                btnKoneksi.setBackground(null);
                btnKoneksi.setForeground(Color.BLACK);

                JOptionPane.showMessageDialog(this,
                    "Mode online aktif!\n"
                    + "Transaksi sekarang menggunakan MySQL.");
            }
        });

        JPanel tombol = new JPanel();
        tombol.add(btnHitung);
        tombol.add(btnProses);
        tombol.add(btnBaru);
        tombol.add(btnKoneksi);

        bawah.add(pembayaran, BorderLayout.CENTER);
        bawah.add(tombol, BorderLayout.SOUTH);

        JPanel tengah = new JPanel(new BorderLayout(10, 10));
        tengah.add(new JScrollPane(tabel), BorderLayout.CENTER);
        tengah.add(bawah, BorderLayout.SOUTH);

        JPanel footer = new JPanel(
            new FlowLayout(FlowLayout.RIGHT)
        );

        footer.add(new JLabel("Kembalian: "));
        footer.add(lblKembalian);

        utama.add(atas, BorderLayout.NORTH);
        utama.add(tengah, BorderLayout.CENTER);
        utama.add(footer, BorderLayout.SOUTH);

        add(utama);

        btnTambah.addActionListener(e -> tambahBarang());
        btnHapus.addActionListener(e -> hapusBarang());
        btnHitung.addActionListener(e -> hitungPembayaran());
        btnProses.addActionListener(e -> prosesTransaksi());
        btnBaru.addActionListener(e -> transaksiBaru());

        cmbMetode.addActionListener(e -> hitungPembayaran());
        txtBayar.addActionListener(e -> hitungPembayaran());
    }

    // ================= CACHE SHIFT =================

    private void buatTabelShiftCache() {
        String sql =
            "CREATE TABLE IF NOT EXISTS shift_cache ("
            + "kasir_id INTEGER PRIMARY KEY,"
            + "shift_id INTEGER NOT NULL)";

        try (Connection conn = KoneksiOffline.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void simpanShiftCache(int kasirId, int shiftId) {
        String sql =
            "INSERT OR REPLACE INTO shift_cache (kasir_id, shift_id) "
            + "VALUES (?, ?)";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kasirId);
            ps.setInt(2, shiftId);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    private int ambilShiftCache(int kasirId) throws SQLException {
        String sql =
            "SELECT shift_id FROM shift_cache WHERE kasir_id = ?";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kasirId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("shift_id");
            }
        }

        throw new SQLException(
            "Shift belum tersimpan. Buka shift saat MySQL online dahulu."
        );
    }

    // ================= TAMBAH BARANG =================

    private void tambahBarang() {
        String kode = txtKode.getText().trim();

        if (kode.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Masukkan kode barang!");
            return;
        }

        int jumlah;

        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
            if (jumlah <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Jumlah tidak valid!");
            return;
        }

        Connection conn = modeOffline ? null : Koneksi.getConnection();

        try {
            if (conn != null) {
                tambahBarangMySQL(conn, kode, jumlah);
                conn.close();
            } else {
                tambahBarangOffline(kode, jumlah);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengambil barang:\n" + e.getMessage());
            try {
                if (conn != null) conn.close();
            } catch (SQLException ignored) {}
        }
    }

    private void tambahBarangMySQL(
        Connection conn, String kode, int jumlah
    ) throws SQLException {
        String sql =
            "SELECT kode, nama, harga_jual, harga_beli, stok "
            + "FROM barang WHERE kode = ? AND aktif = 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Barang tidak ditemukan!");

                tambahKeKeranjang(
                    rs.getString("kode"), rs.getString("nama"),
                    rs.getBigDecimal("harga_jual"),
                    rs.getBigDecimal("harga_beli"),
                    rs.getInt("stok"), jumlah
                );
            }
        }
    }

    private void tambahBarangOffline(
        String kode, int jumlah
    ) throws SQLException {
        String sql =
            "SELECT kode, nama, harga_jual, harga_beli, stok "
            + "FROM barang_cache WHERE kode = ? AND aktif = 1";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Barang tidak ditemukan di cache offline!");
                }

                tambahKeKeranjang(
                    rs.getString("kode"), rs.getString("nama"),
                    rs.getBigDecimal("harga_jual"),
                    rs.getBigDecimal("harga_beli"),
                    rs.getInt("stok"), jumlah
                );
            }
        }
    }

    private void tambahKeKeranjang(
        String kode, String nama,
        BigDecimal harga, BigDecimal hargaBeli,
        int stok, int jumlah
    ) throws SQLException {
        int jumlahDiKeranjang = 0;

        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getValueAt(i, 0).toString().equals(kode)) {
                jumlahDiKeranjang += Integer.parseInt(
                    model.getValueAt(i, 2).toString());
            }
        }

        if (jumlah + jumlahDiKeranjang > stok) {
            throw new SQLException("Stok tidak mencukupi! Stok: " + stok);
        }

        BigDecimal total = harga.multiply(BigDecimal.valueOf(jumlah));

        model.addRow(new Object[]{
            kode, nama, jumlah, harga, total, hargaBeli
        });

        hitungPembayaran();
        txtKode.setText("");
        txtJumlah.setText("1");
        txtKode.requestFocus();
    }

    // ================= HAPUS BARANG =================

    private void hapusBarang() {
        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this, "Pilih barang dahulu!");
            return;
        }

        model.removeRow(tabel.convertRowIndexToModel(baris));
        hitungPembayaran();
    }

    // ================= HITUNG =================

    private BigDecimal hitungSubtotal() {
        BigDecimal subtotal = BigDecimal.ZERO;

        for (int i = 0; i < model.getRowCount(); i++) {
            subtotal = subtotal.add(
                new BigDecimal(model.getValueAt(i, 4).toString()));
        }

        return subtotal;
    }

    private BigDecimal hitungDiskon() {
        BigDecimal subtotal = hitungSubtotal();

        if (subtotal.compareTo(new BigDecimal("100000")) > 0) {
            return subtotal.multiply(new BigDecimal("0.05"))
                .setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.ZERO.setScale(2);
    }

    private BigDecimal hitungTotal() {
        return hitungSubtotal().subtract(hitungDiskon());
    }

    private void hitungPembayaran() {
        BigDecimal subtotal = hitungSubtotal();
        BigDecimal diskon = hitungDiskon();
        BigDecimal total = hitungTotal();

        lblSubtotal.setText("Rp" + subtotal.toPlainString());
        lblDiskon.setText("Rp" + diskon.toPlainString());
        lblTotal.setText("Rp" + total.toPlainString());

        try {
            BigDecimal bayar = txtBayar.getText().trim().isEmpty()
                ? BigDecimal.ZERO
                : new BigDecimal(txtBayar.getText().trim());

            BigDecimal kembalian = bayar.subtract(total);

            if ("tunai".equals(cmbMetode.getSelectedItem())) {
                lblKembalian.setText(
                    "Rp" + kembalian.max(BigDecimal.ZERO).toPlainString());
            } else {
                lblKembalian.setText("Rp0");
            }
        } catch (NumberFormatException e) {
            lblKembalian.setText("Nominal tidak valid");
        }
    }

    // ================= PROSES =================

    private void prosesTransaksi() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Keranjang kosong!");
            return;
        }

        BigDecimal subtotal = hitungSubtotal();
        BigDecimal diskon = hitungDiskon();
        BigDecimal total = hitungTotal();
        BigDecimal bayar;

        try {
            bayar = new BigDecimal(txtBayar.getText().trim());

            if (bayar.compareTo(total) < 0 ||
                bayar.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this,
                    "Nominal pembayaran tidak mencukupi!");
                return;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Nominal pembayaran tidak valid!");
            return;
        }

        String metode = cmbMetode.getSelectedItem().toString();

        String inputKasir = JOptionPane.showInputDialog(
            this, "Masukkan ID Kasir:", "2");

        if (inputKasir == null) return;

        int kasirId;

        try {
            kasirId = Integer.parseInt(inputKasir.trim());
            if (kasirId <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "ID kasir tidak valid!");
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog(
            this,
            "Subtotal: Rp" + subtotal
            + "\nDiskon: Rp" + diskon
            + "\nTotal: Rp" + total
            + "\nMetode: " + metode
            + "\nBayar: Rp" + bayar
            + "\n\nLanjutkan?",
            "Konfirmasi Transaksi",
            JOptionPane.YES_NO_OPTION
        );

        if (konfirmasi != JOptionPane.YES_OPTION) return;

        if (modeOffline) {
            simpanOffline(kasirId, metode, subtotal, diskon, total, bayar);
        } else {
            Connection conn = Koneksi.getConnection();

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                    "MySQL tidak tersedia. Aktifkan SIMULASI OFFLINE untuk melanjutkan.");
                return;
            }

            simpanOnline(conn, kasirId, metode,
                subtotal, diskon, total, bayar);
        }
    }

    // ================= SIMPAN ONLINE =================

    private void simpanOnline(
        Connection conn, int kasirId, String metode,
        BigDecimal subtotal, BigDecimal diskon,
        BigDecimal total, BigDecimal bayar
    ) {
        boolean commit = false;

        try {
            conn.setAutoCommit(false);

            String cekKasir =
                "SELECT id FROM pengguna WHERE id = ? "
                + "AND peran = 'kasir' AND aktif = 1";

            try (PreparedStatement ps = conn.prepareStatement(cekKasir)) {
                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Kasir tidak aktif!");
                }
            }

            int shiftId;

            String sqlShift =
                "SELECT id FROM shift WHERE kasir_id = ? "
                + "AND waktu_tutup IS NULL AND terkunci = 0 "
                + "ORDER BY waktu_buka DESC LIMIT 1 FOR UPDATE";

            try (PreparedStatement ps = conn.prepareStatement(sqlShift)) {
                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Shift belum dibuka!");
                    shiftId = rs.getInt("id");
                }
            }

            simpanShiftCache(kasirId, shiftId);

            String tanggal = LocalDate.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd"));

            String sqlNomor =
                "SELECT COALESCE(MAX(CAST(RIGHT(no_transaksi, 4) "
                + "AS UNSIGNED)), 0) + 1 AS nomor "
                + "FROM transaksi WHERE no_transaksi LIKE ?";

            int nomor;

            try (PreparedStatement ps = conn.prepareStatement(sqlNomor)) {
                ps.setString(1, "TRX-" + tanggal + "-%");

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    nomor = rs.getInt("nomor");
                }
            }

            if (nomor > 9999) throw new SQLException("Nomor transaksi penuh!");

            String noTransaksi = String.format("TRX-%s-%04d", tanggal, nomor);
            String kunci = UUID.randomUUID().toString();
            Timestamp waktu = new Timestamp(System.currentTimeMillis());

            BigDecimal kembalian = "tunai".equals(metode)
                ? bayar.subtract(total) : BigDecimal.ZERO;

            String sql =
                "INSERT INTO transaksi (no_transaksi, kunci_idempoten, "
                + "shift_id, waktu, subtotal, diskon, total, metode_bayar, "
                + "nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'lunas')";

            int transaksiId;

            try (PreparedStatement ps = conn.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, noTransaksi);
                ps.setString(2, kunci);
                ps.setInt(3, shiftId);
                ps.setTimestamp(4, waktu);
                ps.setBigDecimal(5, subtotal);
                ps.setBigDecimal(6, diskon);
                ps.setBigDecimal(7, total);
                ps.setString(8, metode);
                ps.setBigDecimal(9, bayar);
                ps.setBigDecimal(10, kembalian);
                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("ID transaksi gagal dibuat!");
                    transaksiId = rs.getInt(1);
                }
            }

            String detail =
                "INSERT INTO detail_transaksi (transaksi_id, kode_barang, "
                + "jumlah, harga_satuan, harga_beli) VALUES (?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(detail)) {
                for (int i = 0; i < model.getRowCount(); i++) {
                    ps.setInt(1, transaksiId);
                    ps.setString(2, model.getValueAt(i, 0).toString());
                    ps.setInt(3, Integer.parseInt(model.getValueAt(i, 2).toString()));
                    ps.setBigDecimal(4, new BigDecimal(model.getValueAt(i, 3).toString()));
                    ps.setBigDecimal(5, new BigDecimal(model.getValueAt(i, 5).toString()));
                    ps.executeUpdate();
                }
            }

            conn.commit();
            commit = true;

            tampilkanStruk(noTransaksi, waktu, subtotal,
                diskon, total, metode, bayar, kembalian);

            transaksiBaru();

        } catch (SQLException e) {
            if (!commit) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
            }

            JOptionPane.showMessageDialog(this,
                "Transaksi online gagal:\n" + e.getMessage());
        } finally {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {}
        }
    }

    // ================= SIMPAN OFFLINE =================

    private void simpanOffline(
        int kasirId, String metode,
        BigDecimal subtotal, BigDecimal diskon,
        BigDecimal total, BigDecimal bayar
    ) {
        Connection conn = null;

        try {
            int shiftId = ambilShiftCache(kasirId);

            conn = KoneksiOffline.getConnection();
            if (conn == null) throw new SQLException("SQLite gagal dibuka!");

            conn.setAutoCommit(false);

            String id = UUID.randomUUID().toString();
            String noTransaksi = "OFF-" + id.substring(0, 8).toUpperCase();
            String waktu = LocalDateTime.now().toString();

            BigDecimal kembalian = "tunai".equals(metode)
                ? bayar.subtract(total) : BigDecimal.ZERO;

            String sql =
                "INSERT INTO transaksi_offline (id, no_transaksi, kasir_id, "
                + "shift_id, waktu, subtotal, diskon, total, metode_bayar, "
                + "nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'menunggu_kirim')";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, noTransaksi);
                ps.setInt(3, kasirId);
                ps.setInt(4, shiftId);
                ps.setString(5, waktu);
                ps.setString(6, subtotal.toPlainString());
                ps.setString(7, diskon.toPlainString());
                ps.setString(8, total.toPlainString());
                ps.setString(9, metode);
                ps.setString(10, bayar.toPlainString());
                ps.setString(11, kembalian.toPlainString());
                ps.executeUpdate();
            }

            String sqlStok =
                "UPDATE barang_cache SET stok = stok - ? "
                + "WHERE kode = ? AND aktif = 1 AND stok >= ?";

            String sqlDetail =
                "INSERT INTO detail_offline (transaksi_id, kode_barang, "
                + "jumlah, harga_satuan, harga_beli) VALUES (?, ?, ?, ?, ?)";

            try (PreparedStatement psStok = conn.prepareStatement(sqlStok);
                 PreparedStatement psDetail = conn.prepareStatement(sqlDetail)) {

                for (int i = 0; i < model.getRowCount(); i++) {
                    String kode = model.getValueAt(i, 0).toString();
                    int jumlah = Integer.parseInt(model.getValueAt(i, 2).toString());

                    psStok.setInt(1, jumlah);
                    psStok.setString(2, kode);
                    psStok.setInt(3, jumlah);

                    if (psStok.executeUpdate() != 1) {
                        throw new SQLException("Stok offline tidak mencukupi: " + kode);
                    }

                    psDetail.setString(1, id);
                    psDetail.setString(2, kode);
                    psDetail.setInt(3, jumlah);
                    psDetail.setString(4, model.getValueAt(i, 3).toString());
                    psDetail.setString(5, model.getValueAt(i, 5).toString());
                    psDetail.executeUpdate();
                }
            }

            conn.commit();

            Timestamp timestamp = Timestamp.valueOf(LocalDateTime.parse(waktu));

            tampilkanStruk(noTransaksi, timestamp, subtotal,
                diskon, total, metode, bayar, kembalian);

            JOptionPane.showMessageDialog(this,
                "Transaksi tersimpan offline!\n"
                + "Nomor: " + noTransaksi
                + "\nStatus: menunggu_kirim");

            transaksiBaru();

        } catch (Exception e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
            }

            JOptionPane.showMessageDialog(this,
                "Gagal menyimpan offline:\n" + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    // ================= STRUK =================

    private void tampilkanStruk(
        String noTransaksi, Timestamp waktu,
        BigDecimal subtotal, BigDecimal diskon,
        BigDecimal total, String metode,
        BigDecimal bayar, BigDecimal kembalian
    ) {
        StringBuilder isi = new StringBuilder();

        isi.append("================================\n");
        isi.append("          SINAR MART\n");
        isi.append("       STRUK PEMBELIAN\n");
        isi.append("================================\n");
        isi.append("No. Transaksi : ").append(noTransaksi).append("\n");
        isi.append("Tanggal       : ").append(waktu).append("\n");
        isi.append("--------------------------------\n");

        for (int i = 0; i < model.getRowCount(); i++) {
            isi.append(model.getValueAt(i, 1)).append("\n");
            isi.append(model.getValueAt(i, 2))
                .append(" x Rp").append(model.getValueAt(i, 3))
                .append(" = Rp").append(model.getValueAt(i, 4))
                .append("\n");
        }

        isi.append("--------------------------------\n");
        isi.append("Subtotal   : Rp").append(subtotal).append("\n");
        isi.append("Diskon     : Rp").append(diskon).append("\n");
        isi.append("TOTAL      : Rp").append(total).append("\n");
        isi.append("Metode     : ").append(metode.toUpperCase()).append("\n");
        isi.append("Bayar      : Rp").append(bayar).append("\n");
        isi.append("Kembalian  : Rp").append(kembalian).append("\n");
        isi.append("================================\n");
        isi.append("         TERIMA KASIH\n");
        isi.append("      SELAMAT BELANJA\n");
        isi.append("================================\n");

        JTextArea areaStruk = new JTextArea(isi.toString());
        areaStruk.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaStruk.setEditable(false);

        JScrollPane scroll = new JScrollPane(areaStruk);
        scroll.setPreferredSize(new Dimension(420, 450));

        int pilihan = JOptionPane.showConfirmDialog(
            this, scroll, "STRUK PEMBELIAN",
            JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (pilihan == JOptionPane.YES_OPTION) {
            try {
                areaStruk.print();
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(this, e.getMessage());
            }
        }
    }

    private void transaksiBaru() {
        model.setRowCount(0);
        txtKode.setText("");
        txtJumlah.setText("1");
        txtBayar.setText("");
        cmbMetode.setSelectedIndex(0);
        hitungPembayaran();
        txtKode.requestFocus();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
            new FormTransaksi().setVisible(true));
    }
}
