
package offline;

public class TesOffline {

    public static void main(String[] args) {

        KoneksiOffline.buatTabel();

        AntrianOffline.tampilkanAntrian();

        System.out.println(
                "Transaksi menunggu kirim: "
                + AntrianOffline.jumlahMenunggu()
        );
    }
}
