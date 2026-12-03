
package offline;

import config.Koneksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SinkronBarang {

    public static void salinBarang() {

        String sqlMySQL =
                "SELECT kode, nama, harga_jual, harga_beli, stok, aktif "
                + "FROM barang";

        String sqlSQLite =
                "INSERT OR REPLACE INTO barang_cache "
                + "(kode, nama, harga_jual, harga_beli, stok, aktif) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection mysql = Koneksi.getConnection()) {

            if (mysql == null) {
                System.out.println("MySQL tidak tersedia.");
                return;
            }

            try (PreparedStatement psMySQL =
                    mysql.prepareStatement(sqlMySQL);
                 ResultSet rs = psMySQL.executeQuery();
                 Connection sqlite =
                    KoneksiOffline.getConnection()) {

                if (sqlite == null) {
                    System.out.println("SQLite tidak tersedia.");
                    return;
                }

                sqlite.setAutoCommit(false);

                try (PreparedStatement psSQLite =
                        sqlite.prepareStatement(sqlSQLite)) {

                    int jumlah = 0;

                    while (rs.next()) {

                        psSQLite.setString(1, rs.getString("kode"));
                        psSQLite.setString(2, rs.getString("nama"));
                        psSQLite.setString(3,
                                rs.getBigDecimal("harga_jual").toString());
                        psSQLite.setString(4,
                                rs.getBigDecimal("harga_beli").toString());
                        psSQLite.setInt(5, rs.getInt("stok"));
                        psSQLite.setInt(6, rs.getInt("aktif"));

                        psSQLite.executeUpdate();
                        jumlah++;
                    }

                    sqlite.commit();

                    System.out.println(
                            "Berhasil menyalin " + jumlah
                            + " barang ke SQLite."
                    );

                } catch (SQLException e) {
                    sqlite.rollback();
                    throw e;
                } finally {
                    sqlite.setAutoCommit(true);
                }

            }

        } catch (SQLException e) {
            System.out.println("Sinkron barang gagal: "
                    + e.getMessage());
        }
    }
}
