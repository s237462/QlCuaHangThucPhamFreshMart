package dao;



import model.*;

import java.sql.*;
import java.util.*;

public class NhanVienDAO {
    public record DuLieu(List<ChucVu> chucVu, List<NhanVien> ds) {}

    public DuLieu tai() throws SQLException {
        var roles = new ArrayList<ChucVu>();
        var ds = new ArrayList<NhanVien>();
        try (Connection c = util.PhanQuyen.ketNoi(true);
                Statement s = c.createStatement()) {
            try (var r =
                    s.executeQuery(
                            "SELECT MaChucVu,TenChucVu FROM dbo.ChucVu ORDER BY TenChucVu")) {
                while (r.next()) roles.add(new ChucVu(r.getInt(1), r.getString(2)));
            }
            try (var r =
                    s.executeQuery(
                            "SELECT n.*,v.TenChucVu,t.TrangThai AS HoatDong FROM dbo.NhanVien n"
                                + " JOIN dbo.ChucVu v ON v.MaChucVu=n.MaChucVu LEFT JOIN"
                                + " dbo.TaiKhoan t ON t.MaNhanVien=n.MaNhanVien ORDER BY"
                                + " n.NgayVaoLam DESC,n.MaNhanVien DESC")) {
                while (r.next()) {
                    var ngay = r.getDate("NgaySinh");
                    ds.add(
                            new NhanVien(
                                    r.getInt("MaNhanVien"),
                                    r.getString("HoTen"),
                                    str(r, "GioiTinh"),
                                    ngay == null ? null : ngay.toLocalDate(),
                                    r.getDate("NgayVaoLam").toLocalDate(),
                                    str(r, "SoDienThoai"),
                                    str(r, "Email"),
                                    str(r, "DiaChi"),
                                    new ChucVu(r.getInt("MaChucVu"), r.getString("TenChucVu")),
                                    r.getBoolean("TrangThai"),
                                    r.getObject("HoatDong") == null
                                            ? null
                                            : r.getBoolean("HoatDong")));
                }
            }
        }
        return new DuLieu(roles, ds);
    }

    private int quyenHienTai() throws SQLException {
        try(var c=util.PhanQuyen.ketNoi(true);var p=c.prepareStatement("SELECT MaChucVu FROM dbo.NhanVien WHERE MaNhanVien=?")){
            p.setInt(1,util.Session.user().nv());try(var r=p.executeQuery()){if(!r.next())throw new SQLException("Không tìm thấy hồ sơ.");return r.getInt(1);}
        }
    }
    private String str(ResultSet r, String key) throws SQLException {
        return Objects.toString(r.getString(key), "");
    }

    private String opt(String s) {
        return s.isBlank() ? null : s.strip();
    }

    public void ghi(NhanVien v, boolean xoa, boolean chiTrangThai) throws SQLException {
        if(v.id()==util.Session.user().nv() && (xoa||!v.dangLam()||v.chucVu().id()!=quyenHienTai()))
            throw new SecurityException("Không thể xóa, đổi chức vụ hoặc cho chính mình nghỉ việc.");
        try (Connection c = util.PhanQuyen.ketNoi(true)) {
            c.setAutoCommit(false);
            try {
                String sql =
                        xoa
                                ? "DELETE FROM dbo.NhanVien WHERE MaNhanVien=?"
                                : chiTrangThai
                                        ? "UPDATE dbo.NhanVien SET TrangThai=? WHERE MaNhanVien=?"
                                        : v.id() == 0
                                                ? "INSERT INTO"
                                                      + " dbo.NhanVien(HoTen,GioiTinh,NgaySinh,NgayVaoLam,SoDienThoai,Email,DiaChi,MaChucVu,TrangThai)"
                                                      + " VALUES(?,?,?,?,?,?,?,?,?)"
                                                : "UPDATE dbo.NhanVien SET"
                                                      + " HoTen=?,GioiTinh=?,NgaySinh=?,NgayVaoLam=?,SoDienThoai=?,Email=?,DiaChi=?,MaChucVu=?,TrangThai=?"
                                                      + " WHERE MaNhanVien=?";
                try (var p = c.prepareStatement(sql)) {
                    int i = 1;
                    if (!xoa) {
                        if (!chiTrangThai) {
                            p.setNString(i++, v.ten().strip());
                            p.setNString(i++, opt(v.gioiTinh()));
                            p.setDate(
                                    i++, v.sinh() == null ? null : java.sql.Date.valueOf(v.sinh()));
                            p.setDate(i++, java.sql.Date.valueOf(v.vaoLam()));
                            p.setString(i++, opt(v.sdt()));
                            p.setString(i++, opt(v.email()));
                            p.setNString(i++, opt(v.diaChi()));
                            p.setInt(i++, v.chucVu().id());
                        }
                        p.setBoolean(i++, v.dangLam());
                    }
                    if (v.id() > 0) p.setInt(i, v.id());
                    if (p.executeUpdate() != 1)
                        throw new SQLException("Hồ sơ đã thay đổi. Hãy tải lại.");
                }
                // Không tự mở lại tài khoản có thể đã bị khóa vì lý do khác.
                if (!xoa && !v.dangLam() && v.id() > 0)
                    try (var p =
                            c.prepareStatement(
                                    "UPDATE dbo.TaiKhoan SET TrangThai=0 WHERE MaNhanVien=?")) {
                        p.setInt(1, v.id());
                        p.executeUpdate();
                    }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
