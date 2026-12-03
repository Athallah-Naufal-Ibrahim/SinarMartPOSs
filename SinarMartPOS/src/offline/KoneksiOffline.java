
package offline;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Paths;

public class KoneksiOffline {

    private static final String FOLDER =
            System.getProperty("user.home") + "/SinarMartPOS";

    private static final String DATABASE =
            FOLDER + "/sinar_mart_offline.db";

    public static Connection getConnection() {
        try {
            Files.createDirectories(Paths.get(FOLDER));

            return DriverManager.getConnection(
                    "jdbc:sqlite:" + DATABASE
            );

        } catch (Exception e) {
            System.out.println("SQLite gagal: " + e.getMessage());
            return null;
        }
    }

    public static void buatTabel() {

        String transaksi =
                "CREATE TABLE IF NOT EXISTS transaksi_offline ("
                + "id TEXT PRIMARY KEY,"
                + "no_transaksi TEXT NOT NULL,"
                + "kasir_id INTEGER NOT NULL,"
                + "shift_id INTEGER,"
                + "waktu TEXT NOT NULL,"
                + "subtotal TEXT NOT NULL,"
                + "diskon TEXT NOT NULL,"
                + "total TEXT NOT NULL,"
                + "metode_bayar TEXT NOT NULL,"
                + "nominal_bayar TEXT NOT NULL,"
                + "kembalian TEXT NOT NULL,"
                + "status TEXT DEFAULT 'menunggu_kirim'"
                + ")";

        String detail =
                "CREATE TABLE IF NOT EXISTS detail_offline ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "transaksi_id TEXT NOT NULL,"
                + "kode_barang TEXT NOT NULL,"
                + "jumlah INTEGER NOT NULL,"
                + "harga_satuan TEXT NOT NULL,"
                + "harga_beli TEXT NOT NULL"
                + ")";

        String barang =
                "CREATE TABLE IF NOT EXISTS barang_cache ("
                + "kode TEXT PRIMARY KEY,"
                + "nama TEXT NOT NULL,"
                + "harga_jual TEXT NOT NULL,"
                + "harga_beli TEXT NOT NULL,"
                + "stok INTEGER NOT NULL,"
                + "aktif INTEGER DEFAULT 1"
                + ")";

        try (Connection conn = getConnection()) {

            if (conn == null) {
                System.out.println("Database offline gagal dibuka.");
                return;
            }

            try (Statement st = conn.createStatement()) {
                st.execute(transaksi);
                st.execute(detail);
                st.execute(barang);
            }

            System.out.println("Database offline berhasil dibuat!");

        } catch (SQLException e) {
            System.out.println("Gagal membuat tabel offline: "
                    + e.getMessage());
        }
    }
}
