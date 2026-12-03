
package offline;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AntrianOffline {

    public static void tampilkanAntrian() {

        String sql = "SELECT no_transaksi, waktu, total, "
                + "metode_bayar, status "
                + "FROM transaksi_offline ORDER BY waktu DESC";

        try (Connection conn = KoneksiOffline.getConnection()) {

            if (conn == null) {
                System.out.println("Database offline tidak tersedia.");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                System.out.println("\n=== ANTRIAN TRANSAKSI OFFLINE ===");

                int jumlah = 0;

                while (rs.next()) {
                    System.out.println(
                            rs.getString("no_transaksi")
                            + " | "
                            + rs.getString("waktu")
                            + " | Rp"
                            + rs.getString("total")
                            + " | "
                            + rs.getString("metode_bayar")
                            + " | "
                            + rs.getString("status")
                    );

                    jumlah++;
                }

                System.out.println("Total antrean: " + jumlah);
            }

        } catch (SQLException e) {
            System.out.println("Gagal membaca antrean: "
                    + e.getMessage());
        }
    }

    public static int jumlahMenunggu() {

        String sql = "SELECT COUNT(*) FROM transaksi_offline "
                + "WHERE status = 'menunggu_kirim'";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        return 0;
    }
}
