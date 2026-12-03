package sinarmartpos;

public class AuthSession {

    public static int id;
    public static String nama;
    public static String username;
    public static String peran;

    public static void setUser(int userId, String userNama,
                               String userUsername, String userPeran) {
        id = userId;
        nama = userNama;
        username = userUsername;
        peran = userPeran;
    }

    public static void logout() {
        id = 0;
        nama = null;
        username = null;
        peran = null;
    }
}