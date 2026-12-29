package dao;

import model.ThongKe;
import model.ThongKe.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class ThongKeDAO {
    interface Read<T> {
        T read(ResultSet r) throws SQLException;
    }

    private <T> List<T> query(Connection c, LocalDate a, LocalDate b, String sql, Read<T> mapper)
            throws SQLException {
        var list = new ArrayList<T>();
        try (var p = c.prepareStatement(sql)) {
            p.setTimestamp(1, Timestamp.valueOf(a.atStartOfDay()));
            p.setTimestamp(2, Timestamp.valueOf(b.plusDays(1).atStartOfDay()));
            try (var r = p.executeQuery()) {
                while (r.next()) list.add(mapper.read(r));
            }
        }
        return list;
    }

    public ThongKe tai(LocalDate a, LocalDate b) throws SQLException {
        try (var c = util.PhanQuyen.ketNoi(true)) {
            var days =
                    query(
                            c,
                            a,
                            b,
                            """
                            SELECT CAST(NgayLap AS date), COUNT(*),SUM(ThanhToan),SUM(GiaVon)
                            FROM dbo.V_LoiNhuan WHERE NgayLap>=? AND NgayLap<?
                            GROUP BY CAST(NgayLap AS date) ORDER BY 1
                            """,
                            r ->
                                    new Ngay(
                                            r.getDate(1).toLocalDate(),
                                            r.getLong(2),
                                            r.getBigDecimal(3),
                                            r.getBigDecimal(4)));
            var items =
                    query(
                            c,
                            a,
                            b,
                            """
SELECT p.MaSanPham,p.TenSanPham,m.TenDanhMuc,u.TenDonViTinh,SUM(d.SoLuong),SUM(d.ThanhTien)
FROM dbo.V_ChiTietHoaDon d JOIN dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon
JOIN dbo.SanPham p ON p.MaSanPham=d.MaSanPham
JOIN dbo.DanhMuc m ON m.MaDanhMuc=p.MaDanhMuc JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
WHERE h.NgayLap>=? AND h.NgayLap<? AND h.TrangThai=N'Đã thanh toán'
GROUP BY p.MaSanPham,p.TenSanPham,m.TenDanhMuc,u.TenDonViTinh ORDER BY 6 DESC,1
""",
                            r ->
                                    new Hang(
                                            r.getInt(1),
                                            r.getString(2),
                                            r.getString(3),
                                            r.getString(4),
                                            r.getBigDecimal(5),
                                            r.getBigDecimal(6)));
            var waste =
                    query(
                            c,
                            a,
                            b,
                            """
SELECT h.NgayHuy,h.MaPhieuHuy,p.MaSanPham,p.TenSanPham,m.TenDanhMuc,h.MaLoHang,h.SoLuong,u.TenDonViTinh,h.LyDo,h.ThietHai
FROM dbo.V_ThongKeHuyHang h JOIN dbo.SanPham p ON p.MaSanPham=h.MaSanPham
JOIN dbo.DanhMuc m ON m.MaDanhMuc=p.MaDanhMuc JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
WHERE h.NgayHuy>=? AND h.NgayHuy<? ORDER BY 1,2,6
""",
                            r ->
                                    new Huy(
                                            r.getDate(1).toLocalDate(),
                                            r.getInt(2),
                                            r.getInt(3),
                                            r.getString(4),
                                            r.getString(5),
                                            r.getInt(6),
                                            r.getBigDecimal(7),
                                            r.getString(8),
                                            r.getString(9),
                                            r.getBigDecimal(10)));
            return new ThongKe(days, items, waste);
        }
    }
}
