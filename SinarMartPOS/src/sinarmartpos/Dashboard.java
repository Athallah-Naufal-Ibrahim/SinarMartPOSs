
package sinarmartpos;

import javax.swing.*;
import java.awt.*;

public class Dashboard extends JFrame {

    public Dashboard() {
        setTitle("SINAR MART POS - Dashboard");
        setSize(850, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        String peran = AuthSession.peran;

        if (peran == null) {
            JOptionPane.showMessageDialog(this,
                    "Sesi login tidak ditemukan. Silakan login kembali.");
            new FormLogin().setVisible(true);
            dispose();
            return;
        }

        JPanel utama = new JPanel(new BorderLayout(20, 20));
        utama.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));
        utama.setBackground(Color.WHITE);

        // HEADER
        JLabel judul = new JLabel("SINAR MART POS");
        judul.setFont(new Font("Arial", Font.BOLD, 30));
        judul.setForeground(new Color(25, 70, 120));

        JLabel sambutan = new JLabel(
                "Selamat datang, " + AuthSession.nama
                + " | Peran: " + peran.toUpperCase()
        );
        sambutan.setFont(new Font("Arial", Font.PLAIN, 15));

        JPanel header = new JPanel(new GridLayout(2, 1, 5, 5));
        header.setBackground(Color.WHITE);
        header.add(judul);
        header.add(sambutan);

        // MENU
        JPanel menu = new JPanel(new GridLayout(0, 2, 15, 15));
        menu.setBackground(Color.WHITE);

        JButton btnBarang = new JButton("DATA BARANG");
        JButton btnTransaksi = new JButton("TRANSAKSI KASIR");
        JButton btnLaporan = new JButton("LAPORAN PENJUALAN");
        JButton btnShift = new JButton("SHIFT KASIR");
        JButton btnRiwayat = new JButton("RIWAYAT TRANSAKSI");

        aturTombol(btnBarang);
        aturTombol(btnTransaksi);
        aturTombol(btnLaporan);
        aturTombol(btnShift);
        aturTombol(btnRiwayat);

        // PEMILIK
        if (peran.equalsIgnoreCase("pemilik")) {
            menu.add(btnBarang);
            menu.add(btnTransaksi);
            menu.add(btnLaporan);
            menu.add(btnShift);
            menu.add(btnRiwayat);
        }

        // KASIR
        else if (peran.equalsIgnoreCase("kasir")) {
            menu.add(btnTransaksi);
            menu.add(btnShift);
            menu.add(btnRiwayat);
        }

        // ADMIN GUDANG
        else if (peran.equalsIgnoreCase("admin_gudang")) {
            menu.add(btnBarang);
        }

        else {
            JOptionPane.showMessageDialog(this,
                    "Peran pengguna tidak dikenali.");
            new FormLogin().setVisible(true);
            dispose();
            return;
        }

        // TOMBOL KELUAR
        JButton btnKeluar = new JButton("LOGOUT");
        aturTombol(btnKeluar);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bawah.setBackground(Color.WHITE);
        bawah.add(btnKeluar);

        utama.add(header, BorderLayout.NORTH);
        utama.add(menu, BorderLayout.CENTER);
        utama.add(bawah, BorderLayout.SOUTH);

        add(utama);

        // AKSI MENU
        btnBarang.addActionListener(e ->
                new FormBarang().setVisible(true));

        btnTransaksi.addActionListener(e ->
                new FormTransaksi().setVisible(true));

        btnLaporan.addActionListener(e ->
                new FormLaporan().setVisible(true));

        btnShift.addActionListener(e ->
                new FormShift().setVisible(true));

        btnRiwayat.addActionListener(e ->
                new FormRiwayatTransaksi().setVisible(true));

        btnKeluar.addActionListener(e -> {
            int pilihan = JOptionPane.showConfirmDialog(
                    this,
                    "Yakin ingin logout?",
                    "Konfirmasi Logout",
                    JOptionPane.YES_NO_OPTION
            );

            if (pilihan == JOptionPane.YES_OPTION) {
                AuthSession.logout();
                new FormLogin().setVisible(true);
                dispose();
            }
        });
    }

    private void aturTombol(JButton tombol) {
        tombol.setFont(new Font("Arial", Font.BOLD, 16));
        tombol.setPreferredSize(new Dimension(200, 75));
        tombol.setFocusPainted(false);
        tombol.setBackground(new Color(230, 240, 250));
    }
}


