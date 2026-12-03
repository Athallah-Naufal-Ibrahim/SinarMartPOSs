package sinarmartpos;

import config.Koneksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class FormBarang extends JFrame {

    private JTable tabel;
    private DefaultTableModel model;
    private JTextField txtCari;

    public FormBarang() {
        setTitle("SINAR MART POS - Data Barang");
        setSize(900, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel judul = new JLabel("DATA BARANG SINAR MART");
        judul.setFont(new Font("Arial", Font.BOLD, 24));

        txtCari = new JTextField(20);
        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");

        JPanel pencarian = new JPanel();
        pencarian.add(new JLabel("Cari kode/nama barang:"));
        pencarian.add(txtCari);
        pencarian.add(btnCari);
        pencarian.add(btnRefresh);

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(judul, BorderLayout.NORTH);
        atas.add(pencarian, BorderLayout.SOUTH);

        String[] kolom = {
            "Kode", "Nama", "Kategori", "Satuan",
            "Harga Jual", "Stok", "Stok Minimum"
        };

        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setRowHeight(25);

        utama.add(atas, BorderLayout.NORTH);
        utama.add(new JScrollPane(tabel), BorderLayout.CENTER);

        add(utama);

        btnCari.addActionListener(e -> tampilBarang(txtCari.getText()));

        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            tampilBarang("");
        });

        tampilBarang("");
    }

    private void tampilBarang(String cari) {

        model.setRowCount(0);

        String sql = "SELECT kode, nama, kategori, satuan, "
                + "harga_jual, stok, stok_minimum "
                + "FROM barang "
                + "WHERE aktif = 1 AND (kode LIKE ? OR nama LIKE ?) "
                + "ORDER BY nama";

        try (
            Connection conn = Koneksi.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                        "Koneksi database gagal!");
                return;
            }

            ps.setString(1, "%" + cari + "%");
            ps.setString(2, "%" + cari + "%");

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("kategori"),
                        rs.getString("satuan"),
                        rs.getBigDecimal("harga_jual"),
                        rs.getInt("stok"),
                        rs.getInt("stok_minimum")
                    });
                }
            }


        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Gagal mengambil data barang:\n" + e.getMessage());
        }
    }
}
