
package sinarmartpos;

import config.Koneksi;
import java.awt.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class FormLaporan extends JFrame {

    private JTextField txtTanggalAwal;
    private JTextField txtTanggalAkhir;

    private JLabel lblJumlahTransaksi;
    private JLabel lblOmzet;
    private JLabel lblModal;
    private JLabel lblKeuntungan;

    private JTable tabel;
    private DefaultTableModel model;

    public FormLaporan() {
        setTitle("SINAR MART POS - Laporan Penjualan");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        LocalDate hariIni = LocalDate.now();
        LocalDate awalBulan = hariIni.withDayOfMonth(1);

        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // JUDUL
        JLabel judul = new JLabel("LAPORAN PENJUALAN");
        judul.setFont(new Font("Arial", Font.BOLD, 26));

        // FILTER TANGGAL
        txtTanggalAwal = new JTextField(
            awalBulan.toString(), 10
        );

        txtTanggalAkhir = new JTextField(
            hariIni.toString(), 10
        );

        JButton btnTampilkan = new JButton("Tampilkan Laporan");
        JButton btnHariIni = new JButton("Hari Ini");
        JButton btnBulanIni = new JButton("Bulan Ini");

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));

        filter.add(new JLabel("Tanggal Awal (YYYY-MM-DD):"));
        filter.add(txtTanggalAwal);

        filter.add(new JLabel("Tanggal Akhir:"));
        filter.add(txtTanggalAkhir);

        filter.add(btnTampilkan);
        filter.add(btnHariIni);
        filter.add(btnBulanIni);

        JPanel bagianAtas = new JPanel(new BorderLayout(5, 10));
        bagianAtas.add(judul, BorderLayout.NORTH);
        bagianAtas.add(filter, BorderLayout.SOUTH);

        // RINGKASAN LAPORAN
        lblJumlahTransaksi = new JLabel("0");
        lblOmzet = new JLabel("Rp0");
        lblModal = new JLabel("Rp0");
        lblKeuntungan = new JLabel("Rp0");

        JPanel ringkasan = new JPanel(new GridLayout(1, 4, 10, 10));

        ringkasan.add(
            buatPanelRingkasan("Jumlah Transaksi", lblJumlahTransaksi)
        );

        ringkasan.add(
            buatPanelRingkasan("Total Omzet", lblOmzet)
        );

        ringkasan.add(
            buatPanelRingkasan("Modal Barang", lblModal)
        );

        ringkasan.add(
            buatPanelRingkasan("Keuntungan", lblKeuntungan)
        );

        // TABEL LAPORAN
        String[] kolom = {
            "No. Transaksi",
            "Tanggal",
            "Metode",
            "Subtotal",
            "Diskon",
            "Total",
            "Modal",
            "Keuntungan"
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

        tabel.getColumnModel().getColumn(0).setPreferredWidth(160);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabel.getColumnModel().getColumn(2).setPreferredWidth(100);

        for (int i = 3; i < 8; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(130);
        }

        JScrollPane scroll = new JScrollPane(tabel);

        // TOMBOL BAWAH
        JButton btnCetak = new JButton("Cetak Laporan");
        JButton btnTutup = new JButton("Tutup");

        JPanel tombolBawah = new JPanel(
            new FlowLayout(FlowLayout.RIGHT)
        );

        tombolBawah.add(btnCetak);
        tombolBawah.add(btnTutup);

        // SUSUN LAYOUT
        JPanel tengah = new JPanel(new BorderLayout(10, 10));

        tengah.add(ringkasan, BorderLayout.NORTH);
        tengah.add(scroll, BorderLayout.CENTER);

        utama.add(bagianAtas, BorderLayout.NORTH);
        utama.add(tengah, BorderLayout.CENTER);
        utama.add(tombolBawah, BorderLayout.SOUTH);

        add(utama);

        // EVENT TOMBOL
        btnTampilkan.addActionListener(e -> tampilkanLaporan());

        btnHariIni.addActionListener(e -> {
            String hari = LocalDate.now().toString();

            txtTanggalAwal.setText(hari);
            txtTanggalAkhir.setText(hari);

            tampilkanLaporan();
        });

        btnBulanIni.addActionListener(e -> {
            LocalDate sekarang = LocalDate.now();

            txtTanggalAwal.setText(
                sekarang.withDayOfMonth(1).toString()
            );

            txtTanggalAkhir.setText(sekarang.toString());

            tampilkanLaporan();
        });

        btnCetak.addActionListener(e -> cetakLaporan());

        btnTutup.addActionListener(e -> dispose());

        // TAMPILKAN LAPORAN BULAN INI SAAT FORM DIBUKA
        tampilkanLaporan();
    }

    // PANEL RINGKASAN
    private JPanel buatPanelRingkasan(
        String judul,
        JLabel nilai
    ) {
        JPanel panel = new JPanel(new BorderLayout(5, 10));

        panel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
            )
        );

        JLabel labelJudul = new JLabel(judul);
        labelJudul.setFont(new Font("Arial", Font.BOLD, 13));

        nilai.setFont(new Font("Arial", Font.BOLD, 18));

        panel.add(labelJudul, BorderLayout.NORTH);
        panel.add(nilai, BorderLayout.CENTER);

        return panel;
    }

    // FORMAT RUPIAH
    private String rupiah(BigDecimal nilai) {
        return "Rp" + nilai.setScale(
            2, BigDecimal.ROUND_HALF_UP
        ).toPlainString();
    }

    // AMBIL DATA DARI DATABASE
    private void tampilkanLaporan() {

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
                    "Tanggal akhir tidak boleh lebih awal "
                    + "dari tanggal awal!");
                return;
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Format tanggal salah!\n"
                + "Gunakan format YYYY-MM-DD.\n"
                + "Contoh: 2026-12-03");
            return;
        }

        model.setRowCount(0);

        BigDecimal totalOmzet = BigDecimal.ZERO;
        BigDecimal totalModal = BigDecimal.ZERO;
        BigDecimal totalKeuntungan = BigDecimal.ZERO;

        int jumlahTransaksi = 0;

        String sql =
            "SELECT "
            + "t.no_transaksi, "
            + "t.waktu, "
            + "t.metode_bayar, "
            + "t.subtotal, "
            + "t.diskon, "
            + "t.total, "
            + "COALESCE(SUM(d.jumlah * d.harga_beli), 0) AS modal, "
            + "(COALESCE(SUM(d.jumlah * "
            + "(d.harga_satuan - d.harga_beli)), 0) "
            + "- COALESCE(t.diskon, 0)) AS keuntungan "
            + "FROM transaksi t "
            + "LEFT JOIN detail_transaksi d "
            + "ON t.id = d.transaksi_id "
            + "WHERE t.status = 'lunas' "
            + "AND t.waktu >= ? "
            + "AND t.waktu < ? "
            + "GROUP BY t.id, t.no_transaksi, t.waktu, "
            + "t.metode_bayar, t.subtotal, t.diskon, t.total "
            + "ORDER BY t.waktu DESC";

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

                        String noTransaksi =
                            rs.getString("no_transaksi");

                        Timestamp waktu =
                            rs.getTimestamp("waktu");

                        String metode =
                            rs.getString("metode_bayar");

                        BigDecimal subtotal =
                            rs.getBigDecimal("subtotal");

                        BigDecimal diskon =
                            rs.getBigDecimal("diskon");

                        BigDecimal total =
                            rs.getBigDecimal("total");

                        BigDecimal modal =
                            rs.getBigDecimal("modal");

                        BigDecimal keuntungan =
                            rs.getBigDecimal("keuntungan");

                        model.addRow(new Object[]{
                            noTransaksi,
                            waktu,
                            metode,
                            rupiah(subtotal),
                            rupiah(diskon),
                            rupiah(total),
                            rupiah(modal),
                            rupiah(keuntungan)
                        });

                        totalOmzet = totalOmzet.add(total);
                        totalModal = totalModal.add(modal);
                        totalKeuntungan =
                            totalKeuntungan.add(keuntungan);

                        jumlahTransaksi++;
                    }
                }
            }

            // TAMPILKAN RINGKASAN
            lblJumlahTransaksi.setText(
                String.valueOf(jumlahTransaksi)
            );

            lblOmzet.setText(rupiah(totalOmzet));
            lblModal.setText(rupiah(totalModal));
            lblKeuntungan.setText(rupiah(totalKeuntungan));

            if (jumlahTransaksi == 0) {
                JOptionPane.showMessageDialog(this,
                    "Tidak ada transaksi pada periode tersebut.");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengambil laporan:\n" + e.getMessage(),
                "Kesalahan Database",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // CETAK LAPORAN
    private void cetakLaporan() {

        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada data laporan untuk dicetak!");
            return;
        }

        try {
            tabel.print(
                JTable.PrintMode.FIT_WIDTH,
                new java.text.MessageFormat("LAPORAN PENJUALAN SINAR MART"),
                new java.text.MessageFormat("Halaman {0}")
            );

        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mencetak laporan:\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
            new FormLaporan().setVisible(true)
        );
    }
}
    