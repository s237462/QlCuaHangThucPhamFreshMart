package dao;

import config.DBConnection;

import model.TaiKhoan;

import util.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;

public class TaiKhoanDAO {
    private static final String SQL =
            "SELECT"
                + " t.MaTaiKhoan,n.MaNhanVien,n.HoTen,t.TenDangNhap,v.TenChucVu,n.TrangThai,t.TrangThai,t.NgayTao"
                + " FROM dbo.NhanVien n JOIN dbo.ChucVu v ON n.MaChucVu=v.MaChucVu LEFT JOIN"
                + " dbo.TaiKhoan t ON t.MaNhanVien=n.MaNhanVien ";

    private static TaiKhoan read(ResultSet r) throws SQLException {
        var time = r.getTimestamp(8);
        return new TaiKhoan(
                r.getInt(1),
                r.getInt(2),
                r.getString(3),
                Objects.toString(r.getString(4), ""),
                r.getString(5),
                r.getBoolean(6),
                r.getBoolean(7),
                time == null ? null : time.toLocalDateTime());
    }

    private static String hash(Connection c, int id) throws SQLException {
        try (var p = c.prepareStatement("SELECT MatKhau FROM dbo.TaiKhoan WHERE MaTaiKhoan=?")) {
            p.setInt(1, id);
            try (var r = p.executeQuery()) {
                return r.next() ? r.getString(1) : "";
            }
        }
    }

    private static TaiKhoan get(Connection c, int id) throws SQLException {
        try (var p = c.prepareStatement(SQL + " WHERE t.MaTaiKhoan=?")) {
            p.setInt(1, id);
            try (var r = p.executeQuery()) {
                return r.next() ? read(r) : null;
            }
        }
    }

    public static void check(Connection c, Session s, boolean admin) throws SQLException {
        if (!Session.active(s)) throw new SecurityException("Phiên đã kết thúc.");
        int id = Session.user().id();
        var a = get(c, id);
        if (!s.valid(a, hash(c, id)) || admin && !a.quanLy())
            throw new SecurityException("Tài khoản hoặc quyền đã thay đổi. Đăng nhập lại.");
    }

    static void log(Connection c, int id, String action, String msg) throws SQLException {
        try (var p =
                c.prepareStatement(
                        "INSERT INTO dbo.NhatKyHoatDong(MaTaiKhoan,HanhDong,NoiDung)"
                            + " VALUES(?,?,?)")) {
            p.setInt(1, id);
            p.setNString(2, action);
            p.setNString(3, msg);
            p.executeUpdate();
        }
    }

    public void login(String name, char[] pass) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            TaiKhoan u;
            try (var p = c.prepareStatement(SQL + "WHERE t.TenDangNhap=?")) {
                p.setString(1, name);
                try (var r = p.executeQuery()) {
                    u = r.next() ? read(r) : null;
                }
            }
            String h = u == null ? "" : hash(c, u.id());
            if (u == null || !PasswordUtil.dung(pass, h) || !u.hopLe())
                throw new SecurityException("Sai thông tin hoặc tài khoản không hoạt động.");
            log(c, u.id(), "Đăng nhập", u.ten());
            Session.start(u, h);
        }
    }

    public List<TaiKhoan> list() throws SQLException {
        var l = new ArrayList<TaiKhoan>();
        try (var c = PhanQuyen.ketNoi(true);
                var s = c.createStatement();
                var r = s.executeQuery(SQL + "ORDER BY n.HoTen")) {
            while (r.next()) l.add(read(r));
        }
        return l;
    }

    public boolean empty() throws SQLException {
        try (var c = DBConnection.getConnection();
                var s = c.createStatement();
                var r = s.executeQuery("SELECT COUNT(*) FROM dbo.TaiKhoan")) {
            r.next();
            return r.getInt(1) == 0;
        }
    }

    private interface Work {
        void run(Connection c) throws SQLException;
    }

    private void tx(boolean setup, boolean admin, Work w) throws SQLException {
        Session session = setup ? null : Session.get();
        try (var c = DBConnection.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            c.setAutoCommit(false);
            try {
                if (!setup) check(c, session, admin);
                w.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void create(int nv, String name, String h, String code) throws SQLException {
        boolean first = code != null;
        tx(
                first,
                true,
                c -> {
                    if (first) {
                        try (var st = c.createStatement();
                                var r = st.executeQuery("SELECT COUNT(*) FROM dbo.TaiKhoan")) {
                            r.next();
                            if (r.getInt(1) != 0)
                                throw new SecurityException("Hệ thống đã có tài khoản.");
                        }
                        String digest;
                        try {
                            digest =
                                    HexFormat.of()
                                            .withUpperCase()
                                            .formatHex(
                                                    MessageDigest.getInstance("SHA-256")
                                                            .digest(
                                                                    code.strip()
                                                                            .toUpperCase(
                                                                                    Locale.ROOT)
                                                                            .getBytes(
                                                                                    StandardCharsets
                                                                                            .US_ASCII)));
                        } catch (java.security.NoSuchAlgorithmException ex) {
                            throw new IllegalStateException(ex);
                        }
                        try (var p =
                                c.prepareStatement(
                                        "DELETE FROM dbo.FreshMartKhoiTao WHERE Bam=? AND"
                                            + " HetHan>CURRENT_TIMESTAMP")) {
                            p.setString(1, digest);
                            if (p.executeUpdate() != 1)
                                throw new SecurityException("Mã khởi tạo sai hoặc đã hết hạn.");
                        }
                    }
                    String roles =
                            first
                                    ? "v.TenChucVu=N'Quản lý'"
                                    : "v.TenChucVu IN (N'Quản lý',N'Nhân viên')";
                    try (var p =
                            c.prepareStatement(
                                    "INSERT INTO"
                                        + " dbo.TaiKhoan(TenDangNhap,MatKhau,MaNhanVien,TrangThai)"
                                        + " SELECT ?,?,n.MaNhanVien,1 FROM dbo.NhanVien n JOIN"
                                        + " dbo.ChucVu v ON n.MaChucVu=v.MaChucVu WHERE"
                                        + " n.TrangThai=1 AND n.MaNhanVien=? AND "
                                            + roles,
                                    Statement.RETURN_GENERATED_KEYS)) {
                        p.setString(1, name);
                        p.setString(2, h);
                        p.setInt(3, nv);
                        if (p.executeUpdate() != 1)
                            throw new IllegalArgumentException(
                                    "Kiểm tra mã nhân viên, chức vụ và trạng thái làm việc.");
                        int id;
                        try (var r = p.getGeneratedKeys()) {
                            if (!r.next()) throw new SQLException("Thiếu mã tài khoản.");
                            id = r.getInt(1);
                        }
                        log(
                                c,
                                first ? id : Session.user().id(),
                                first ? "Khởi tạo quản lý" : "Tạo tài khoản",
                                name);
                    }
                });
    }

    public void change(int id, Boolean enabled, String newHash, char[] old) throws SQLException {
        boolean self = old != null;
        tx(
                false,
                !self,
                c -> {
                    int me = Session.user().id();
                    if (self != (id == me) || self && enabled != null)
                        throw new SecurityException(
                                "Hãy dùng Đổi mật khẩu cho tài khoản đang đăng nhập.");
                    TaiKhoan a = get(c, id);
                    if (a == null) throw new IllegalArgumentException("Không tìm thấy tài khoản.");
                    if (Boolean.TRUE.equals(enabled) && !a.lam())
                        throw new IllegalArgumentException(
                                "Không thể mở tài khoản của người đã nghỉ việc.");
                    if (self && !PasswordUtil.dung(old, hash(c, id)))
                        throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
                    try (var p =
                            c.prepareStatement(
                                    "UPDATE dbo.TaiKhoan SET "
                                            + (enabled == null ? "MatKhau" : "TrangThai")
                                            + "=? WHERE MaTaiKhoan=?")) {
                        if (enabled == null) p.setString(1, newHash);
                        else p.setBoolean(1, enabled);
                        p.setInt(2, id);
                        if (p.executeUpdate() != 1) throw new SQLException("Dữ liệu đã thay đổi.");
                    }
                    log(
                            c,
                            me,
                            enabled == null
                                    ? (self ? "Đổi mật khẩu" : "Đặt lại mật khẩu")
                                    : (enabled ? "Mở khóa" : "Khóa tài khoản"),
                            a.ten());
                });
    }

    public void logout(Session session) throws SQLException {
        try (var c = DBConnection.getConnection()) {
            if (Session.active(session))
                log(c, Session.user().id(), "Đăng xuất", Session.user().ten());
        }
    }
}
