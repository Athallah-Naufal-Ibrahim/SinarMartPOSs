
package sinarmartpos;

import config.Koneksi;
import java.awt.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class FormRiwayatTransaksi extends JFrame {

    private JTextField txtTanggalAwal;
    private JTextField txtTanggalAkhir;
    private JTable tabel;
    private DefaultTableModel model;

    public FormRiwayatTransaksi() {

        setTitle("SINAR MART POS - Riwayat Transaksi");
        setSize(1100, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        LocalDate hariIni = LocalDate.now();
        LocalDate awalBulan = hariIni.withDayOfMonth(1);

        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        );

        // JUDUL
        JLabel judul = new JLabel("RIWAYAT TRANSAKSI");
        judul.setFont(new Font("Arial", Font.BOLD, 26));

        // FILTER TANGGAL
        txtTanggalAwal = new JTextField(awalBulan.toString(), 10);
        txtTanggalAkhir = new JTextField(hariIni.toString(), 10);

        JButton btnTampilkan = new JButton("Tampilkan");
        JButton btnHariIni = new JButton("Hari Ini");
        JButton btnBulanIni = new JButton("Bulan Ini");

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));

        filter.add(new JLabel("Tanggal Awal:"));
        filter.add(txtTanggalAwal);
        filter.add(new JLabel("Tanggal Akhir:"));
        filter.add(txtTanggalAkhir);
        filter.add(btnTampilkan);
        filter.add(btnHariIni);
        filter.add(btnBulanIni);

        JPanel atas = new JPanel(new BorderLayout(5, 10));
        atas.add(judul, BorderLayout.NORTH);
        atas.add(filter, BorderLayout.SOUTH);

        // TABEL RIWAYAT
        String[] kolom = {
            "ID", "No. Transaksi", "Tanggal",
            "Metode Pembayaran", "Subtotal",
            "Diskon", "Total", "Status"
        };

        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setRowHeight(25);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tabel.getColumnModel().getColumn(0).setMinWidth(0);
        tabel.getColumnModel().getColumn(0).setMaxWidth(0);
        tabel.getColumnModel().getColumn(0).setWidth(0);

        tabel.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabel.getColumnModel().getColumn(2).setPreferredWidth(170);
        tabel.getColumnModel().getColumn(3).setPreferredWidth(140);

        for (int i = 4; i < 8; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(130);
        }

        JScrollPane scroll = new JScrollPane(tabel);

        // TOMBOL BAWAH
        JButton btnDetail = new JButton("Lihat Detail");
        JButton btnCetak = new JButton("Cetak Riwayat");
        JButton btnTutup = new JButton("Tutup");

        JPanel bawah = new JPanel(
            new FlowLayout(FlowLayout.RIGHT)
        );

        bawah.add(btnDetail);
        bawah.add(btnCetak);
        bawah.add(btnTutup);

        utama.add(atas, BorderLayout.NORTH);
        utama.add(scroll, BorderLayout.CENTER);
        utama.add(bawah, BorderLayout.SOUTH);

        add(utama);

        // EVENT TOMBOL
        btnTampilkan.addActionListener(e -> tampilkanRiwayat());

        btnHariIni.addActionListener(e -> {
            String hari = LocalDate.now().toString();

            txtTanggalAwal.setText(hari);
            txtTanggalAkhir.setText(hari);

            tampilkanRiwayat();
        });

        btnBulanIni.addActionListener(e -> {
            LocalDate sekarang = LocalDate.now();

            txtTanggalAwal.setText(
                sekarang.withDayOfMonth(1).toString()
            );

            txtTanggalAkhir.setText(sekarang.toString());

            tampilkanRiwayat();
        });

        btnDetail.addActionListener(e -> lihatDetail());

        btnCetak.addActionListener(e -> cetakRiwayat());

        btnTutup.addActionListener(e -> dispose());

        // DOUBLE CLICK UNTUK MELIHAT DETAIL
        tabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    lihatDetail();
                }
            }
        });

        tampilkanRiwayat();
    }

    // FORMAT RUPIAH
    private String rupiah(BigDecimal nilai) {
        return "Rp" + nilai.toPlainString();
    }

    // MENAMPILKAN RIWAYAT
    private void tampilkanRiwayat() {

        LocalDate tanggalAwal;
        LocalDate tanggalAkhir;

        try {
            tanggalAwal = LocalDate.parse(
                txtTanggalAwal.getText().trim()
            );

            tanggalAkhir = LocalDate.parse(
                txtTanggalAkhir.getText().trim()
            );

            if (tanggalAkhir.isBefore(tanggalAwal)) {
                JOptionPane.showMessageDialog(this,
                    "Tanggal akhir tidak boleh lebih awal!");
                return;
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Format tanggal harus YYYY-MM-DD!\n"
                + "Contoh: 2026-12-03");
            return;
        }

        model.setRowCount(0);

        String sql =
            "SELECT id, no_transaksi, waktu, metode_bayar, "
            + "subtotal, diskon, total, status "
            + "FROM transaksi "
            + "WHERE waktu >= ? AND waktu < ? "
            + "ORDER BY waktu DESC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                    "Koneksi database gagal!");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setTimestamp(
                    1,
                    Timestamp.valueOf(tanggalAwal.atStartOfDay())
                );

                ps.setTimestamp(
                    2,
                    Timestamp.valueOf(
                        tanggalAkhir.plusDays(1).atStartOfDay()
                    )
                );

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        model.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("no_transaksi"),
                            rs.getTimestamp("waktu"),
                            rs.getString("metode_bayar"),
                            rupiah(rs.getBigDecimal("subtotal")),
                            rupiah(rs.getBigDecimal("diskon")),
                            rupiah(rs.getBigDecimal("total")),
                            rs.getString("status")
                        });
                    }
                }
            }

            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this,
                    "Tidak ada riwayat transaksi pada tanggal tersebut.");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengambil riwayat transaksi:\n"
                + e.getMessage(),
                "Kesalahan Database",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // MELIHAT DETAIL BARANG
    private void lihatDetail() {

        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                "Pilih transaksi yang ingin dilihat!");
            return;
        }

        int transaksiId = Integer.parseInt(
            model.getValueAt(baris, 0).toString()
        );

        String noTransaksi =
            model.getValueAt(baris, 1).toString();

        String sql =
            "SELECT d.kode_barang, b.nama, d.jumlah, "
            + "d.harga_satuan, d.harga_beli "
            + "FROM detail_transaksi d "
            + "LEFT JOIN barang b ON d.kode_barang = b.kode "
            + "WHERE d.transaksi_id = ?";

        String[] kolom = {
            "Kode Barang", "Nama Barang",
            "Jumlah", "Harga Jual", "Total"
        };

        DefaultTableModel detailModel =
            new DefaultTableModel(kolom, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

        BigDecimal totalModal = BigDecimal.ZERO;
        BigDecimal totalBarang = BigDecimal.ZERO;

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                    "Koneksi database gagal!");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, transaksiId);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        int jumlah = rs.getInt("jumlah");

                        BigDecimal harga =
                            rs.getBigDecimal("harga_satuan");

                        BigDecimal hargaBeli =
                            rs.getBigDecimal("harga_beli");

                        BigDecimal total = harga.multiply(
                            BigDecimal.valueOf(jumlah)
                        );

                        BigDecimal modal = hargaBeli.multiply(
                            BigDecimal.valueOf(jumlah)
                        );

                        detailModel.addRow(new Object[]{
                            rs.getString("kode_barang"),
                            rs.getString("nama"),
                            jumlah,
                            rupiah(harga),
                            rupiah(total)
                        });

                        totalBarang = totalBarang.add(total);
                        totalModal = totalModal.add(modal);
                    }
                }
            }

            JTable tabelDetail = new JTable(detailModel);
            tabelDetail.setRowHeight(25);

            JScrollPane scroll = new JScrollPane(tabelDetail);
            scroll.setPreferredSize(new Dimension(650, 250));

            JLabel info = new JLabel(
                "<html><b>No. Transaksi:</b> "
                + noTransaksi
                + "<br><b>Total Barang:</b> "
                + rupiah(totalBarang)
                + "<br><b>Modal Barang:</b> "
                + rupiah(totalModal)
                + "</html>"
            );

            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.add(info, BorderLayout.NORTH);
            panel.add(scroll, BorderLayout.CENTER);

            JOptionPane.showMessageDialog(
                this,
                panel,
                "Detail Transaksi",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengambil detail transaksi:\n"
                + e.getMessage(),
                "Kesalahan Database",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // CETAK RIWAYAT
    private void cetakRiwayat() {

        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada data untuk dicetak!");
            return;
        }

        try {
            tabel.print(
                JTable.PrintMode.FIT_WIDTH,
                new java.text.MessageFormat("RIWAYAT TRANSAKSI SINAR MART"),
                new java.text.MessageFormat("Halaman {0}")
            );

        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mencetak:\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
            new FormRiwayatTransaksi().setVisible(true)
        );
    }
}
