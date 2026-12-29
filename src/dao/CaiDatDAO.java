package dao;

import model.CaiDat;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class CaiDatDAO {
    public record Log(LocalDateTime ngay, String ten, String hd, String noiDung) {}

    public static CaiDat doc(Connection c) throws SQLException {
        try (var p = c.prepareStatement("SELECT * FROM dbo.FreshMartCaiDat WHERE Id=1");
                var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Chưa khởi tạo cài đặt. Chạy CapNhatCaiDat.sql.");
            return new CaiDat(
                    r.getLong("PhienBan"),
                    r.getString("Ten"),
                    r.getString("DiaChi"),
                    r.getString("SDT"),
                    r.getString("Email"),
                    r.getBytes("Logo"),
                    r.getString("TieuDe"),
                    r.getInt("KhoGiay"),
                    r.getString("CamOn"),
                    r.getBoolean("InSauBan"),
                    r.getBoolean("HienDiem"),
                    r.getBoolean("BatDiem"),
                    r.getInt("TienTich"),
                    r.getInt("DiemTich"),
                    r.getInt("DiemDoi"),
                    r.getInt("TienDoi"),
                    r.getInt("CanhBao"),
                    r.getInt("KhanCap"),
                    r.getBigDecimal("TonMacDinh"));
        }
    }

    public CaiDat tai() throws SQLException {
        try (var c = util.PhanQuyen.ketNoi(false)) {
            return doc(c);
        }
    }

    public CaiDat luu(CaiDat d) throws SQLException {
        service.CaiDatService.kiemTra(d);
        try (var c = util.PhanQuyen.ketNoi(true)) {
            c.setAutoCommit(false);
            try (var p =
                    c.prepareStatement(
                            """
UPDATE dbo.FreshMartCaiDat SET Ten=?,DiaChi=?,SDT=?,Email=?,Logo=?,TieuDe=?,KhoGiay=?,CamOn=?,
InSauBan=?,HienDiem=?,BatDiem=?,TienTich=?,DiemTich=?,DiemDoi=?,TienDoi=?,CanhBao=?,KhanCap=?,
TonMacDinh=?,PhienBan=PhienBan+1 WHERE Id=1 AND PhienBan=?
""")) {
                p.setNString(1, d.ten());
                p.setNString(2, d.diaChi());
                p.setString(3, d.sdt());
                p.setString(4, d.email());
                p.setBytes(5, d.logo());
                p.setNString(6, d.tieuDe());
                p.setInt(7, d.khoGiay());
                p.setNString(8, d.camOn());
                p.setBoolean(9, d.inSauBan());
                p.setBoolean(10, d.hienDiem());
                p.setBoolean(11, d.batDiem());
                p.setInt(12, d.tienTich());
                p.setInt(13, d.diemTich());
                p.setInt(14, d.diemDoi());
                p.setInt(15, d.tienDoi());
                p.setInt(16, d.canhBao());
                p.setInt(17, d.khanCap());
                p.setBigDecimal(18, d.tonMacDinh());
                p.setLong(19, d.phienBan());
                if (p.executeUpdate() != 1)
                    throw new SQLException("Cài đặt đã được thay đổi ở máy khác. Hãy làm mới.");
                TaiKhoanDAO.log(
                        c,
                        util.Session.user().id(),
                        "Cập nhật cài đặt",
                        "Phiên bản " + (d.phienBan() + 1));
                var moi = doc(c);
                c.commit();
                return moi;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public List<Log> nhatKy(LocalDate a, LocalDate b) throws SQLException {
        if (a == null || b == null || a.isAfter(b) || b.getYear() > 9998)
            throw new IllegalArgumentException("Khoảng thời gian không hợp lệ.");
        try (var c = util.PhanQuyen.ketNoi(true);
                var p =
                        c.prepareStatement(
                                """
SELECT TOP (2000) l.ThoiGian,t.TenDangNhap,l.HanhDong,l.NoiDung FROM dbo.NhatKyHoatDong l
JOIN dbo.TaiKhoan t ON t.MaTaiKhoan=l.MaTaiKhoan WHERE l.ThoiGian>=? AND l.ThoiGian<?
ORDER BY l.ThoiGian DESC,l.MaNhatKy DESC
""")) {
            p.setTimestamp(1, Timestamp.valueOf(a.atStartOfDay()));
            p.setTimestamp(2, Timestamp.valueOf(b.plusDays(1).atStartOfDay()));
            List<Log> ds = new ArrayList<>();
            try (var r = p.executeQuery()) {
                while (r.next())
                    ds.add(
                            new Log(
                                    r.getTimestamp(1).toLocalDateTime(),
                                    r.getString(2),
                                    r.getString(3),
                                    r.getString(4)));
            }
            return ds;
        }
    }
}
