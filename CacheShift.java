
package offline;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CacheShift {

    public static void simpan(int kasirId, int shiftId) {

        String sql = "INSERT OR REPLACE INTO shift_cache "
                + "(kasir_id, shift_id) VALUES (?, ?)";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, kasirId);
            ps.setInt(2, shiftId);
            ps.executeUpdate();

        } catch (Exception e) {
            System.out.println("Gagal menyimpan cache shift: "
                    + e.getMessage());
        }
    }

    public static Integer ambil(int kasirId) {

        String sql = "SELECT shift_id FROM shift_cache "
                + "WHERE kasir_id = ?";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, kasirId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("shift_id");
                }
            }

        } catch (Exception e) {
            System.out.println("Gagal membaca cache shift: "
                    + e.getMessage());
        }

        return null;
    }
}
