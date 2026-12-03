
package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Koneksi {

    public static Connection getConnection() {
        try {
            String url = "jdbc:mysql://localhost:3306/sinar_mart";
            String user = "root";
            String password = "";

            Connection conn = DriverManager.getConnection(
                url, user, password
            );

            System.out.println("Koneksi MySQL BERHASIL!");
            return conn;

        } catch (SQLException e) {
            System.out.println("Koneksi MySQL GAGAL!");
            System.out.println(e.getMessage());
            return null;
        }
    }
}
