
package sinarmartpos;

import config.Koneksi;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.*;

public class FormLogin extends JFrame {

    private JTextField txtUsername;
    private JPasswordField txtPassword;

    public FormLogin() {
        setTitle("SINAR MART POS - Login");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel panel = new JPanel(new GridLayout(5, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel judul = new JLabel("LOGIN SINAR MART", SwingConstants.CENTER);
        judul.setFont(new Font("Arial", Font.BOLD, 22));

        txtUsername = new JTextField();
        txtPassword = new JPasswordField();

        JButton btnLogin = new JButton("LOGIN");

        panel.add(judul);
        panel.add(new JLabel("Username:"));
        panel.add(txtUsername);
        panel.add(new JLabel("Password:"));
        panel.add(txtPassword);

        add(panel, BorderLayout.CENTER);
        add(btnLogin, BorderLayout.SOUTH);

        btnLogin.addActionListener(e -> prosesLogin());
        txtPassword.addActionListener(e -> prosesLogin());
    }

    private void prosesLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Username dan password wajib diisi!");
            return;
        }

        String sql = "SELECT id, nama, username, peran "
                + "FROM pengguna "
                + "WHERE username = ? AND password_hash = ? AND aktif = 1";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                JOptionPane.showMessageDialog(this,
                        "Database tidak terhubung!");
                return;
            }

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hasilHash = md.digest(
                    password.getBytes(StandardCharsets.UTF_8));

            StringBuilder hashBuilder = new StringBuilder();
            for (byte b : hasilHash) {
                hashBuilder.append(String.format("%02x", b & 0xff));
            }

            String hash = hashBuilder.toString();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, hash);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {

                        AuthSession.setUser(
                                rs.getInt("id"),
                                rs.getString("nama"),
                                rs.getString("username"),
                                rs.getString("peran")
                        );

                        JOptionPane.showMessageDialog(this,
                                "Login berhasil!");

                        new Dashboard().setVisible(true);
                        dispose();

                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Username atau password salah!");
                    }
                }
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Login gagal: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new FormLogin().setVisible(true);
        });
    }
}
