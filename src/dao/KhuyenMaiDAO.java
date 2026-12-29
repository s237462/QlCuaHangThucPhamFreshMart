package dao;



import model.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class KhuyenMaiDAO {
    public record Data(List<KhuyenMai> ds, Map<Integer, ChiTietKhuyenMai> sp, LocalDate ngay) {}

    public Data tai() throws SQLException {
        var ds = new ArrayList<KhuyenMai>();
        var sp = new LinkedHashMap<Integer, ChiTietKhuyenMai>();
        var ids = new HashMap<Integer, Set<Integer>>();
        try (Connection c = util.PhanQuyen.ketNoi(false);
                Statement s = c.createStatement()) {
            try (var r =
                    s.executeQuery(
                            "SELECT p.MaSanPham,p.TenSanPham,u.TenDonViTinh,p.GiaBan,p.TrangThai"
                                + " FROM dbo.SanPham p JOIN dbo.DonViTinh u ON"
                                + " p.MaDonViTinh=u.MaDonViTinh ORDER BY p.TenSanPham")) {
                while (r.next())
                    sp.put(
                            r.getInt(1),
                            new ChiTietKhuyenMai(
                                    r.getInt(1),
                                    r.getString(2),
                                    r.getString(3),
                                    r.getBigDecimal(4),
                                    r.getBoolean(5)));
            }
            try (var r = s.executeQuery("SELECT MaKhuyenMai,MaSanPham FROM dbo.ChiTietKhuyenMai")) {
                while (r.next())
                    ids.computeIfAbsent(r.getInt(1), i -> new HashSet<>()).add(r.getInt(2));
            }
            try (var r =
                    s.executeQuery(
                            "SELECT"
                                + " MaKhuyenMai,TenKhuyenMai,PhanTramGiam,NgayBatDau,NgayKetThuc,TrangThai"
                                + " FROM dbo.KhuyenMai ORDER BY MaKhuyenMai DESC")) {
                while (r.next())
                    ds.add(
                            new KhuyenMai(
                                    r.getInt(1),
                                    r.getString(2),
                                    r.getBigDecimal(3),
                                    r.getDate(4).toLocalDate(),
                                    r.getDate(5).toLocalDate(),
                                    r.getBoolean(6),
                                    ids.getOrDefault(r.getInt(1), Set.of())));
            }
            try (var r = s.executeQuery("SELECT CAST(CURRENT_TIMESTAMP AS date)")) {
                r.next();
                return new Data(ds, sp, r.getDate(1).toLocalDate());
            }
        }
    }

    public int ghi(KhuyenMai k, boolean xoa) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(true)) {
            c.setAutoCommit(false);
            try {
                int id = k.id();
                if (id > 0) {
                    try (var p =
                            c.prepareStatement(
                                    "DELETE FROM dbo.ChiTietKhuyenMai WHERE MaKhuyenMai=?")) {
                        p.setInt(1, id);
                        p.executeUpdate();
                    }
                }
                if (xoa) {
                    try (var p =
                            c.prepareStatement("DELETE FROM dbo.KhuyenMai WHERE MaKhuyenMai=?")) {
                        p.setInt(1, id);
                        if (p.executeUpdate() != 1)
                            throw new SQLException("Không còn chương trình này.");
                    }
                } else {
                    String sql =
                            id == 0
                                    ? "INSERT INTO"
                                          + " dbo.KhuyenMai(TenKhuyenMai,PhanTramGiam,NgayBatDau,NgayKetThuc,TrangThai)"
                                          + " VALUES(?,?,?,?,?)"
                                    : "UPDATE dbo.KhuyenMai SET"
                                          + " TenKhuyenMai=?,PhanTramGiam=?,NgayBatDau=?,NgayKetThuc=?,TrangThai=?"
                                          + " WHERE MaKhuyenMai=?";
                    try (var p =
                            c.prepareStatement(
                                    sql,
                                    id == 0
                                            ? Statement.RETURN_GENERATED_KEYS
                                            : Statement.NO_GENERATED_KEYS)) {
                        p.setNString(1, k.ten().strip());
                        p.setBigDecimal(2, k.giam());
                        p.setDate(3, java.sql.Date.valueOf(k.tu()));
                        p.setDate(4, java.sql.Date.valueOf(k.den()));
                        p.setBoolean(5, k.bat());
                        if (id > 0) p.setInt(6, id);
                        if (p.executeUpdate() != 1)
                            throw new SQLException("Hãy tải lại danh sách.");
                        if (id == 0)
                            try (var r = p.getGeneratedKeys()) {
                                if (!r.next()) throw new SQLException("Không lấy được mã mới.");
                                id = r.getInt(1);
                            }
                    }
                    try (var p =
                            c.prepareStatement(
                                    "INSERT INTO dbo.ChiTietKhuyenMai(MaKhuyenMai,MaSanPham)"
                                        + " VALUES(?,?)")) {
                        for (int ma : k.sp()) {
                            p.setInt(1, id);
                            p.setInt(2, ma);
                            p.addBatch();
                        }
                        p.executeBatch();
                    }
                }
                c.commit();
                return id;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
