package util;

import model.TaiKhoan;
import config.AIConfig;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class Session {
    private static volatile Session now;
    private final TaiKhoan account;
    private final byte[] stamp;
    // Chỉ giữ khóa AI trong bộ nhớ của phiên quản lý hiện tại.
    private AIConfig cauHinhAI;

    private Session(TaiKhoan t, String hash) {
        account = t;
        stamp = digest(hash);
    }

    private static byte[] digest(String hash) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(hash.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static synchronized void start(TaiKhoan t, String hash) {
        if (!t.hopLe() || now != null) throw new SecurityException("Phiên đăng nhập không hợp lệ.");
        now = new Session(t, hash);
    }

    public static Session get() {
        var s = now;
        if (s == null) throw new SecurityException("Vui lòng đăng nhập.");
        return s;
    }

    public static boolean active(Session s) {
        return now == s;
    }

    public static TaiKhoan user() {
        return get().account;
    }

    public boolean valid(TaiKhoan t, String hash) {
        return active(this)
                && t != null
                && t.hopLe()
                && account.equals(t)
                && MessageDigest.isEqual(stamp, digest(hash));
    }

    public AIConfig cauHinhAI() {
        synchronized (Session.class) {
            kiemTraQuanLy();
            return cauHinhAI;
        }
    }

    public void datCauHinhAI(AIConfig config) {
        synchronized (Session.class) {
            kiemTraQuanLy();
            cauHinhAI = config;
        }
    }

    private void kiemTraQuanLy() {
        if (!active(this) || !account.quanLy())
            throw new SecurityException("Chỉ quản lý trong phiên hiện tại được cấu hình AI.");
    }

    public static synchronized void end(Session s) {
        if (s != null && now == s) {
            s.cauHinhAI = null;
            now = null;
        }
    }
}
