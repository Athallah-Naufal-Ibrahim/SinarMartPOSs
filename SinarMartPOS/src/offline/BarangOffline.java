
package offline;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BarangOffline {

    public static class DataBarang {
        public String kode;
        public String nama;
        public BigDecimal hargaJual;
        public BigDecimal hargaBeli;
        public int stok;
        public int aktif;

        public DataBarang(String kode, String nama,
                BigDecimal hargaJual, BigDecimal hargaBeli,
                int stok, int aktif) {

            this.kode = kode;
            this.nama = nama;
            this.hargaJual = hargaJual;
            this.hargaBeli = hargaBeli;
            this.stok = stok;
            this.aktif = aktif;
        }
    }

    public static DataBarang cariBarang(String kode) {

        String sql = "SELECT * FROM barang_cache "
                + "WHERE kode = ? AND aktif = 1";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kode);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new DataBarang(
                            rs.getString("kode"),
                            rs.getString("nama"),
                            new BigDecimal(rs.getString("harga_jual")),
                            new BigDecimal(rs.getString("harga_beli")),
                            rs.getInt("stok"),
                            rs.getInt("aktif")
                    );
                }
            }

        } catch (Exception e) {
            System.out.println("Gagal mencari barang offline: "
                    + e.getMessage());
        }

        return null;
    }

    public static List<DataBarang> ambilSemuaBarang() {

        List<DataBarang> daftar = new ArrayList<>();

        String sql = "SELECT * FROM barang_cache WHERE aktif = 1";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(new DataBarang(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        new BigDecimal(rs.getString("harga_jual")),
                        new BigDecimal(rs.getString("harga_beli")),
                        rs.getInt("stok"),
                        rs.getInt("aktif")
                ));
            }

        } catch (Exception e) {
            System.out.println("Gagal membaca barang offline: "
                    + e.getMessage());
        }

        return daftar;
    }

    public static boolean kurangiStok(String kode, int jumlah) {

        if (jumlah <= 0) {
            return false;
        }

        String sql = "UPDATE barang_cache "
                + "SET stok = stok - ? "
                + "WHERE kode = ? AND aktif = 1 AND stok >= ?";

        try (Connection conn = KoneksiOffline.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, jumlah);
            ps.setString(2, kode);
            ps.setInt(3, jumlah);

            return ps.executeUpdate() == 1;

        } catch (Exception e) {
            System.out.println("Gagal mengurangi stok offline: "
                    + e.getMessage());
        }

        return false;
    }
}
