
package sinarmartpos;

import config.Koneksi;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import javax.swing.*;

public class FormTutupShift extends JFrame {

    private JTextField txtKasir;
    private JTextField txtUangFisik;

    private JLabel lblShift;
    private JLabel lblModal;
    private JLabel lblTunai;
    private JLabel lblQris;
    private JLabel lblTransfer;
    private JLabel lblJumlah;
    private JLabel lblSeharusnya;
    private JLabel lblSelisih;

    private int shiftId;
    private BigDecimal modalAwal = BigDecimal.ZERO;
    private BigDecimal penjualanTunai = BigDecimal.ZERO;
    private BigDecimal penjualanQris = BigDecimal.ZERO;
    private BigDecimal penjualanTransfer = BigDecimal.ZERO;
    private int jumlahTransaksi;

    public FormTutupShift() {

        setTitle("SINAR MART POS - Tutup Shift");
        setSize(650, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel judul = new JLabel("TUTUP SHIFT KASIR");
        judul.setFont(new Font("Arial", Font.BOLD, 25));

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("ID Kasir:"));

        txtKasir = new JTextField("2", 10);
        atas.add(txtKasir);

        JButton btnMuat = new JButton("Muat Shift");
        atas.add(btnMuat);

        JPanel informasi = new JPanel(new GridLayout(8, 2, 10, 12));
        informasi.setBorder(
            BorderFactory.createTitledBorder("Rekap Shift")
        );

        lblShift = new JLabel("-");
        lblModal = new JLabel("Rp0");
        lblTunai = new JLabel("Rp0");
        lblQris = new JLabel("Rp0");
        lblTransfer = new JLabel("Rp0");
        lblJumlah = new JLabel("0 transaksi");
        lblSeharusnya = new JLabel("Rp0");
        lblSelisih = new JLabel("Rp0");

        informasi.add(new JLabel("ID Shift:"));
        informasi.add(lblShift);

        informasi.add(new JLabel("Modal Awal:"));
        informasi.add(lblModal);

        informasi.add(new JLabel("Penjualan Tunai:"));
        informasi.add(lblTunai);

        informasi.add(new JLabel("Penjualan QRIS:"));
        informasi.add(lblQris);

        informasi.add(new JLabel("Penjualan Transfer:"));
        informasi.add(lblTransfer);

        informasi.add(new JLabel("Jumlah Transaksi:"));
        informasi.add(lblJumlah);

        informasi.add(new JLabel("Uang Seharusnya:"));
        informasi.add(lblSeharusnya);

        informasi.add(new JLabel("Selisih:"));
        informasi.add(lblSelisih);

        JPanel pembayaran = new JPanel(new GridLayout(2, 2, 10, 10));
        pembayaran.setBorder(
            BorderFactory.createTitledBorder("Penghitungan Uang Kas")
        );

        txtUangFisik = new JTextField();
        pembayaran.add(new JLabel("Uang Fisik di Laci:"));
        pembayaran.add(txtUangFisik);

        JButton btnHitung = new JButton("Hitung Selisih");
        JButton btnTutup = new JButton("Tutup dan Kunci Shift");

        pembayaran.add(btnHitung);
        pembayaran.add(btnTutup);

        JPanel tengah = new JPanel(new BorderLayout(10, 10));
        tengah.add(informasi, BorderLayout.CENTER);
        tengah.add(pembayaran, BorderLayout.SOUTH);

        utama.add(judul, BorderLayout.NORTH);
        utama.add(atas, BorderLayout.CENTER);
        utama.add(tengah, BorderLayout.SOUTH);

        add(utama);

        btnMuat.addActionListener(e -> muatShift());
        btnHitung.addActionListener(e -> hitungSelisih());
        btnTutup.addActionListener(e -> tutupShift());

        txtUangFisik.addActionListener(e -> hitungSelisih());

        muatShift();
    }

    private String rupiah(BigDecimal nilai) {
        return "Rp" + nilai.toPlainString();
    }

    private void muatShift() {

        int kasirId;

        try {
            kasirId = Integer.parseInt(txtKasir.getText().trim());

            if (kasirId <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "ID kasir tidak valid!");
            return;
        }

        String sql =
            "SELECT s.id, s.modal_awal, "
            + "COALESCE(SUM(CASE WHEN t.metode_bayar = 'tunai' "
            + "THEN t.total ELSE 0 END), 0) AS tunai, "
            + "COALESCE(SUM(CASE WHEN t.metode_bayar = 'qris' "
            + "THEN t.total ELSE 0 END), 0) AS qris, "
            + "COALESCE(SUM(CASE WHEN t.metode_bayar = 'transfer' "
            + "THEN t.total ELSE 0 END), 0) AS transfer, "
            + "COUNT(t.id) AS jumlah "
            + "FROM shift s "
            + "LEFT JOIN transaksi t ON t.shift_id = s.id "
            + "WHERE s.kasir_id = ? "
            + "AND s.waktu_tutup IS NULL "
            + "AND s.terkunci = 0 "
            + "GROUP BY s.id, s.modal_awal "
            + "ORDER BY s.waktu_buka DESC LIMIT 1";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                    "Koneksi database gagal!");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(this,
                            "Tidak ada shift aktif untuk kasir tersebut!");
                        return;
                    }

                    shiftId = rs.getInt("id");
                    modalAwal = rs.getBigDecimal("modal_awal");
                    penjualanTunai = rs.getBigDecimal("tunai");
                    penjualanQris = rs.getBigDecimal("qris");
                    penjualanTransfer = rs.getBigDecimal("transfer");
                    jumlahTransaksi = rs.getInt("jumlah");

                    lblShift.setText(String.valueOf(shiftId));
                    lblModal.setText(rupiah(modalAwal));
                    lblTunai.setText(rupiah(penjualanTunai));
                    lblQris.setText(rupiah(penjualanQris));
                    lblTransfer.setText(rupiah(penjualanTransfer));
                    lblJumlah.setText(jumlahTransaksi + " transaksi");

                    BigDecimal seharusnya =
                        modalAwal.add(penjualanTunai);

                    lblSeharusnya.setText(rupiah(seharusnya));

                    txtUangFisik.setText("");
                    lblSelisih.setText("Rp0");
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal memuat shift:\n" + e.getMessage());
        }
    }

    private BigDecimal ambilUangFisik() {

        try {
            String teks = txtUangFisik.getText()
                .trim().replace(",", "").replace(".", "");

            if (teks.isEmpty()) {
                throw new NumberFormatException();
            }

            BigDecimal uang = new BigDecimal(teks);

            if (uang.compareTo(BigDecimal.ZERO) < 0) {
                throw new NumberFormatException();
            }

            return uang;

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Masukkan uang fisik berupa angka bulat yang valid!");
            return null;
        }
    }

    private void hitungSelisih() {

        BigDecimal uangFisik = ambilUangFisik();

        if (uangFisik == null) {
            return;
        }

        BigDecimal seharusnya =
            modalAwal.add(penjualanTunai);

        BigDecimal selisih =
            uangFisik.subtract(seharusnya);

        lblSelisih.setText(rupiah(selisih));
    }

    private void tutupShift() {

        if (shiftId <= 0) {
            JOptionPane.showMessageDialog(this,
                "Muat shift aktif terlebih dahulu!");
            return;
        }

        BigDecimal uangFisik = ambilUangFisik();

        if (uangFisik == null) {
            return;
        }

        BigDecimal seharusnya =
            modalAwal.add(penjualanTunai);

        BigDecimal selisih =
            uangFisik.subtract(seharusnya);

        int konfirmasi = JOptionPane.showConfirmDialog(
            this,
            "REKAP PENUTUPAN SHIFT"
            + "\nID Shift: " + shiftId
            + "\nModal Awal: " + rupiah(modalAwal)
            + "\nPenjualan Tunai: " + rupiah(penjualanTunai)
            + "\nPenjualan QRIS: " + rupiah(penjualanQris)
            + "\nPenjualan Transfer: " + rupiah(penjualanTransfer)
            + "\nJumlah Transaksi: " + jumlahTransaksi
            + "\nUang Seharusnya: " + rupiah(seharusnya)
            + "\nUang Fisik: " + rupiah(uangFisik)
            + "\nSelisih: " + rupiah(selisih)
            + "\n\nYakin ingin menutup dan mengunci shift?",
            "Konfirmasi Tutup Shift",
            JOptionPane.YES_NO_OPTION
        );

        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        String sql =
            "UPDATE shift SET "
            + "uang_fisik = ?, "
            + "selisih = ?, "
            + "waktu_tutup = NOW(), "
            + "terkunci = 1 "
            + "WHERE id = ? "
            + "AND waktu_tutup IS NULL "
            + "AND terkunci = 0";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                    "Koneksi database gagal!");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setBigDecimal(1, uangFisik);
                ps.setBigDecimal(2, selisih);
                ps.setInt(3, shiftId);

                int hasil = ps.executeUpdate();

                if (hasil == 1) {

                    JOptionPane.showMessageDialog(this,
                        "SHIFT BERHASIL DITUTUP!"
                        + "\nUang Seharusnya: " + rupiah(seharusnya)
                        + "\nUang Fisik: " + rupiah(uangFisik)
                        + "\nSelisih: " + rupiah(selisih)
                        + "\n\nShift sekarang terkunci.",
                        "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE
                    );

                    dispose();

                } else {
                    JOptionPane.showMessageDialog(this,
                        "Shift gagal ditutup. Shift mungkin sudah ditutup.");
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal menutup shift:\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
            new FormTutupShift().setVisible(true)
        );
    }
}
    