
package offline;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class SimpanTransaksiOffline {

    public static class DetailTransaksi {
        public String kodeBarang;
        public int jumlah;
        public BigDecimal hargaSatuan;
        public BigDecimal hargaBeli;

        public DetailTransaksi(String kodeBarang, int jumlah,
                BigDecimal hargaSatuan, BigDecimal hargaBeli) {

            this.kodeBarang = kodeBarang;
            this.jumlah = jumlah;
            this.hargaSatuan = hargaSatuan;
            this.hargaBeli = hargaBeli;
        }
    }

    public static String simpan(
            int kasirId,
            Integer shiftId,
            BigDecimal subtotal,
            BigDecimal diskon,
            BigDecimal total,
            String metodeBayar,
            BigDecimal nominalBayar,
            BigDecimal kembalian,
            List<DetailTransaksi> daftarDetail) {

        if (daftarDetail == null || daftarDetail.isEmpty()) {
            System.out.println("Keranjang masih kosong.");
            return null;
        }

        if (kasirId <= 0 || subtotal == null || diskon == null
                || total == null || nominalBayar == null
                || kembalian == null) {
            System.out.println("Data transaksi tidak lengkap.");
            return null;
        }

        if (!"tunai".equals(metodeBayar)
                && !"qris".equals(metodeBayar)
                && !"transfer".equals(metodeBayar)) {
            System.out.println("Metode pembayaran tidak valid.");
            return null;
        }

        String id = UUID.randomUUID().toString();
        String noTransaksi = "OFF-" + id.substring(0, 8).toUpperCase();
        String waktu = LocalDateTime.now().toString();

        String sqlTransaksi =
                "INSERT INTO transaksi_offline "
                + "(id, no_transaksi, kasir_id, shift_id, waktu, "
                + "subtotal, diskon, total, metode_bayar, "
                + "nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        String sqlDetail =
                "INSERT INTO detail_offline "
                + "(transaksi_id, kode_barang, jumlah, "
                + "harga_satuan, harga_beli) "
                + "VALUES (?, ?, ?, ?, ?)";

        String sqlStok =
                "UPDATE barang_cache SET stok = stok - ? "
                + "WHERE kode = ? AND aktif = 1 AND stok >= ?";

        try (Connection conn = KoneksiOffline.getConnection()) {

            if (conn == null) {
                System.out.println("Database offline tidak tersedia.");
                return null;
            }

            conn.setAutoCommit(false);

            try {
                // Simpan kepala transaksi
                try (PreparedStatement ps =
                        conn.prepareStatement(sqlTransaksi)) {

                    ps.setString(1, id);
                    ps.setString(2, noTransaksi);
                    ps.setInt(3, kasirId);

                    if (shiftId == null) {
                        ps.setNull(4, java.sql.Types.INTEGER);
                    } else {
                        ps.setInt(4, shiftId);
                    }

                    ps.setString(5, waktu);
                    ps.setString(6, subtotal.toPlainString());
                    ps.setString(7, diskon.toPlainString());
                    ps.setString(8, total.toPlainString());
                    ps.setString(9, metodeBayar);
                    ps.setString(10, nominalBayar.toPlainString());
                    ps.setString(11, kembalian.toPlainString());
                    ps.setString(12, "menunggu_kirim");

                    ps.executeUpdate();
                }

                // Simpan detail dan kurangi stok lokal
                try (PreparedStatement psDetail =
                        conn.prepareStatement(sqlDetail);
                     PreparedStatement psStok =
                        conn.prepareStatement(sqlStok)) {

                    for (DetailTransaksi detail : daftarDetail) {

                        if (detail.jumlah <= 0
                                || detail.kodeBarang == null
                                || detail.hargaSatuan == null
                                || detail.hargaBeli == null) {
                            throw new SQLException(
                                    "Detail transaksi tidak valid."
                            );
                        }

                        psStok.setInt(1, detail.jumlah);
                        psStok.setString(2, detail.kodeBarang);
                        psStok.setInt(3, detail.jumlah);

                        if (psStok.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Stok tidak cukup untuk barang "
                                    + detail.kodeBarang
                            );
                        }

                        psDetail.setString(1, id);
                        psDetail.setString(2, detail.kodeBarang);
                        psDetail.setInt(3, detail.jumlah);
                        psDetail.setString(
                                4, detail.hargaSatuan.toPlainString()
                        );
                        psDetail.setString(
                                5, detail.hargaBeli.toPlainString()
                        );

                        psDetail.executeUpdate();
                    }
                }

                conn.commit();

                System.out.println("Transaksi offline tersimpan!");
                System.out.println("Nomor: " + noTransaksi);
                System.out.println("Status: MENUNGGU KIRIM");

                return id;

            } catch (Exception e) {
                conn.rollback();
                System.out.println(
                        "Transaksi offline gagal: " + e.getMessage()
                );
                return null;

            } finally {
                conn.setAutoCommit(true);
            }

        } catch (Exception e) {
            System.out.println(
                    "Kesalahan database offline: " + e.getMessage()
            );
            return null;
        }
    }
}
