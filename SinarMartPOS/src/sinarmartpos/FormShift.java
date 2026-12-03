
package sinarmartpos;

import config.Koneksi;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import javax.swing.*;

public class FormShift extends JFrame {

    private JTextField txtKasir, txtModal, txtUangFisik;
    private JLabel lblStatus;

    public FormShift() {

        setTitle("SINAR MART POS - Shift Kasir");
        setSize(550, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel utama = new JPanel(new GridLayout(0, 2, 10, 15));
        utama.setBorder(
            BorderFactory.createEmptyBorder(25, 25, 25, 25)
        );

        JLabel judul = new JLabel("MANAJEMEN SHIFT KASIR");
        judul.setFont(new Font("Arial", Font.BOLD, 20));

        txtKasir = new JTextField();    
        txtModal = new JTextField();
        txtUangFisik = new JTextField();

        lblStatus = new JLabel("Belum diperiksa");

        JButton btnPeriksa = new JButton("Periksa Shift");
        JButton btnBuka = new JButton("Buka Shift");
        JButton btnTutup = new JButton("Tutup Shift");

        utama.add(judul);
        utama.add(new JLabel(""));

        utama.add(new JLabel("ID Kasir:"));
        utama.add(txtKasir);

        utama.add(new JLabel("Modal Awal:"));
        utama.add(txtModal);

        utama.add(new JLabel("Uang Fisik:"));
        utama.add(txtUangFisik);

        utama.add(new JLabel("Status Shift:"));
        utama.add(lblStatus);

        utama.add(btnPeriksa);
        utama.add(btnBuka);

        utama.add(new JLabel(""));
        utama.add(btnTutup);

        add(utama);

        btnPeriksa.addActionListener(e -> periksaShift());
        btnBuka.addActionListener(e -> bukaShift());
        btnTutup.addActionListener(e -> tutupShift());
    }

    private int getKasirId() {

        try {
            int id = Integer.parseInt(txtKasir.getText().trim());

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "ID kasir harus berupa angka lebih dari 0!");
            return -1;
        }
    }

    private void periksaShift() {

        int kasirId = getKasirId();

        if (kasirId == -1) {
            return;
        }

        String sql = "SELECT id, modal_awal, waktu_buka "
                   + "FROM shift "
                   + "WHERE kasir_id = ? "
                   + "AND waktu_tutup IS NULL "
                   + "AND terkunci = 0 "
                   + "ORDER BY id DESC LIMIT 1";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {

                        lblStatus.setText("SHIFT SEDANG AKTIF");

                        JOptionPane.showMessageDialog(this,
                            "Shift aktif ditemukan!\n"
                            + "ID Shift: " + rs.getInt("id")
                            + "\nModal Awal: Rp"
                            + rs.getBigDecimal("modal_awal")
                            + "\nWaktu Buka: "
                            + rs.getTimestamp("waktu_buka"));

                    } else {

                        lblStatus.setText("BELUM ADA SHIFT AKTIF");

                        JOptionPane.showMessageDialog(this,
                            "Kasir belum membuka shift.");
                    }
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal memeriksa shift:\n" + e.getMessage());
        }
    }

    private void bukaShift() {

        int kasirId = getKasirId();

        if (kasirId == -1) {
            return;
        }

        BigDecimal modal;

        try {
            modal = new BigDecimal(txtModal.getText().trim());

            if (modal.compareTo(BigDecimal.ZERO) < 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Modal awal harus berupa angka 0 atau lebih!");
            return;
        }

        String cek = "SELECT id FROM shift "
                   + "WHERE kasir_id = ? "
                   + "AND waktu_tutup IS NULL "
                   + "AND terkunci = 0";

        String insert = "INSERT INTO shift "
                      + "(kasir_id, waktu_buka, modal_awal) "
                      + "VALUES (?, NOW(), ?)";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(cek)) {

                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        JOptionPane.showMessageDialog(this,
                            "Kasir masih memiliki shift aktif!");
                        return;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insert)) {

                ps.setInt(1, kasirId);
                ps.setBigDecimal(2, modal);

                ps.executeUpdate();

                lblStatus.setText("SHIFT SEDANG AKTIF");

                JOptionPane.showMessageDialog(this,
                    "Shift berhasil dibuka!");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal membuka shift:\n" + e.getMessage());
        }
    }

    private void tutupShift() {

        int kasirId = getKasirId();

        if (kasirId == -1) {
            return;
        }

        BigDecimal uangFisik;

        try {
            uangFisik = new BigDecimal(
                txtUangFisik.getText().trim()
            );

            if (uangFisik.compareTo(BigDecimal.ZERO) < 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Uang fisik harus berupa angka 0 atau lebih!");
            return;
        }

        String cari = "SELECT id, modal_awal FROM shift "
                    + "WHERE kasir_id = ? "
                    + "AND waktu_tutup IS NULL "
                    + "AND terkunci = 0 "
                    + "ORDER BY id DESC LIMIT 1 FOR UPDATE";

        String penjualan = "SELECT COALESCE(SUM(total), 0) "
                         + "FROM transaksi "
                         + "WHERE shift_id = ? "
                         + "AND metode_bayar = 'tunai' "
                         + "AND status = 'lunas'";

        String update = "UPDATE shift SET "
                      + "waktu_tutup = NOW(), "
                      + "uang_fisik = ?, "
                      + "selisih = ?, "
                      + "terkunci = 1 "
                      + "WHERE id = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return;
            }

            conn.setAutoCommit(false);

            try {

                int shiftId;
                BigDecimal modalAwal;

                try (PreparedStatement ps = conn.prepareStatement(cari)) {

                    ps.setInt(1, kasirId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                "Tidak ada shift aktif untuk kasir ini."
                            );
                        }

                        shiftId = rs.getInt("id");
                        modalAwal = rs.getBigDecimal("modal_awal");
                    }
                }

                BigDecimal penjualanTunai;

                try (PreparedStatement ps =
                        conn.prepareStatement(penjualan)) {

                    ps.setInt(1, shiftId);

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        penjualanTunai = rs.getBigDecimal(1);
                    }
                }

                BigDecimal uangSeharusnya =
                    modalAwal.add(penjualanTunai);

                BigDecimal selisih =
                    uangFisik.subtract(uangSeharusnya);

                try (PreparedStatement ps =
                        conn.prepareStatement(update)) {

                    ps.setBigDecimal(1, uangFisik);
                    ps.setBigDecimal(2, selisih);
                    ps.setInt(3, shiftId);

                    ps.executeUpdate();
                }

                conn.commit();

                lblStatus.setText("SHIFT SUDAH DITUTUP");

                JOptionPane.showMessageDialog(this,
                    "SHIFT BERHASIL DITUTUP\n\n"
                    + "Modal Awal: Rp" + modalAwal
                    + "\nPenjualan Tunai: Rp" + penjualanTunai
                    + "\nUang Seharusnya: Rp" + uangSeharusnya
                    + "\nUang Fisik: Rp" + uangFisik
                    + "\nSelisih: Rp" + selisih);

            } catch (SQLException e) {

                conn.rollback();

                JOptionPane.showMessageDialog(this,
                    "Gagal menutup shift:\n" + e.getMessage());

            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Kesalahan database:\n" + e.getMessage());
        }
    }
}
