
package offline;

import config.Koneksi;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SinkronTransaksi {

    private static class Header {
        String id, no, waktu, subtotal, diskon, total;
        String metode, nominal, kembalian;
        int kasirId, shiftId;
    }

    private static class Detail {
        String kode, harga, beli;
        int jumlah;
    }

    public static void kirimSemua() {

        List<Header> daftar = new ArrayList<>();

        String ambil =
                "SELECT * FROM transaksi_offline "
                + "WHERE status = 'menunggu_kirim' ORDER BY waktu";

        try (Connection lokal = KoneksiOffline.getConnection();
             PreparedStatement ps = lokal.prepareStatement(ambil);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Header h = new Header();
                h.id = rs.getString("id");
                h.no = rs.getString("no_transaksi");
                h.kasirId = rs.getInt("kasir_id");
                h.shiftId = rs.getInt("shift_id");
                h.waktu = rs.getString("waktu");
                h.subtotal = rs.getString("subtotal");
                h.diskon = rs.getString("diskon");
                h.total = rs.getString("total");
                h.metode = rs.getString("metode_bayar");
                h.nominal = rs.getString("nominal_bayar");
                h.kembalian = rs.getString("kembalian");
                daftar.add(h);
            }

        } catch (Exception e) {
            System.out.println("Gagal membaca antrean: " + e.getMessage());
            return;
        }

        if (daftar.isEmpty()) {
            System.out.println("Tidak ada transaksi yang menunggu.");
            return;
        }

        try (Connection mysql = Koneksi.getConnection()) {

            if (mysql == null) {
                System.out.println("MySQL belum tersedia.");
                return;
            }

            for (Header h : daftar) {
                kirimSatu(mysql, h);
            }

        } catch (SQLException e) {
            System.out.println("Koneksi sinkronisasi gagal: "
                    + e.getMessage());
        }
    }

    private static void kirimSatu(Connection mysql, Header h) {

        String cek =
                "SELECT id FROM transaksi WHERE kunci_idempoten = ?";

        String insert =
                "INSERT INTO transaksi (no_transaksi, kunci_idempoten, "
                + "shift_id, waktu, subtotal, diskon, total, "
                + "metode_bayar, nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'lunas')";

        String insertDetail =
                "INSERT INTO detail_transaksi (transaksi_id, "
                + "kode_barang, jumlah, harga_satuan, harga_beli) "
                + "VALUES (?, ?, ?, ?, ?)";

        try {
            mysql.setAutoCommit(false);

            // Periksa apakah UUID sudah pernah masuk
            try (PreparedStatement ps = mysql.prepareStatement(cek)) {
                ps.setString(1, h.id);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        mysql.commit();
                        tandaiTerkirim(h.id);
                        System.out.println(h.no + " sudah ada di MySQL.");
                        return;
                    }
                }
            }

            int transaksiId;

            try (PreparedStatement ps = mysql.prepareStatement(
                    insert, Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, h.no);
                ps.setString(2, h.id);
                ps.setInt(3, h.shiftId);
                ps.setTimestamp(4, Timestamp.valueOf(h.waktu));
                ps.setBigDecimal(5, new java.math.BigDecimal(h.subtotal));
                ps.setBigDecimal(6, new java.math.BigDecimal(h.diskon));
                ps.setBigDecimal(7, new java.math.BigDecimal(h.total));
                ps.setString(8, h.metode);
                ps.setBigDecimal(9, new java.math.BigDecimal(h.nominal));
                ps.setBigDecimal(10, new java.math.BigDecimal(h.kembalian));

                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) {
                        throw new SQLException("ID transaksi tidak terbentuk.");
                    }
                    transaksiId = rs.getInt(1);
                }
            }

            List<Detail> detailList = new ArrayList<>();

            String ambilDetail =
                    "SELECT kode_barang, jumlah, harga_satuan, harga_beli "
                    + "FROM detail_offline WHERE transaksi_id = ?";

            try (Connection lokal = KoneksiOffline.getConnection();
                 PreparedStatement ps = lokal.prepareStatement(ambilDetail)) {

                ps.setString(1, h.id);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Detail d = new Detail();
                        d.kode = rs.getString("kode_barang");
                        d.jumlah = rs.getInt("jumlah");
                        d.harga = rs.getString("harga_satuan");
                        d.beli = rs.getString("harga_beli");
                        detailList.add(d);
                    }
                }
            }

            if (detailList.isEmpty()) {
                throw new SQLException("Detail transaksi kosong.");
            }

            try (PreparedStatement ps = mysql.prepareStatement(insertDetail)) {
                for (Detail d : detailList) {
                    ps.setInt(1, transaksiId);
                    ps.setString(2, d.kode);
                    ps.setInt(3, d.jumlah);
                    ps.setBigDecimal(4, new java.math.BigDecimal(d.harga));
                    ps.setBigDecimal(5, new java.math.BigDecimal(d.beli));
                    ps.executeUpdate();
                }
            }

            mysql.commit();
            tandaiTerkirim(h.id);

            System.out.println("Berhasil dikirim: " + h.no);

        } catch (SQLException e) {
            try {
                mysql.rollback();
            } catch (SQLException ex) {
                e.addSuppressed(ex);
            }

            System.out.println("Belum terkirim " + h.no + ": "
                    + e.getMessage());

        } finally {
            try {
                mysql.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
        }
    }

    private static void tandaiTerkirim(String id) {

        String sql =
                "UPDATE transaksi_offline SET status = 'terkirim' "
                + "WHERE id = ?";

        try (Connection lokal = KoneksiOffline.getConnection();
             PreparedStatement ps = lokal.prepareStatement(sql)) {

            ps.setString(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.out.println("Gagal memperbarui status lokal: "
                    + e.getMessage());
        }
    }
}
