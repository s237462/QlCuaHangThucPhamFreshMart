package dao;

import model.DuBaoAI.*;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** Chỉ đọc các bảng/view đã tồn tại của FreshMart; không chạy câu SQL do AI sinh ra. */
public final class AIDAO {
    public static final int LICH_SU = 90;

    public DuLieu tai() throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(true)) {
            LocalDate ngay;
            try (var p = c.prepareStatement("SELECT CAST(GETDATE() AS date)");
                 var r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("Không xác định được ngày hệ thống.");
                ngay = r.getDate(1).toLocalDate();
            }
            LocalDate tu = ngay.minusDays(LICH_SU);
            var ban = new HashMap<Integer, Map<LocalDate, Double>>();
            String sqlBan = """
                SELECT d.MaSanPham, CAST(h.NgayLap AS date) Ngay, SUM(d.SoLuong) SL
                FROM dbo.V_ChiTietHoaDon d JOIN dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon
                WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
                GROUP BY d.MaSanPham, CAST(h.NgayLap AS date)
                """;
            try (var p = c.prepareStatement(sqlBan)) {
                p.setTimestamp(1, Timestamp.valueOf(tu.atStartOfDay()));
                p.setTimestamp(2, Timestamp.valueOf(ngay.atStartOfDay()));
                try (var r = p.executeQuery()) {
                    while (r.next()) ban.computeIfAbsent(r.getInt(1), k -> new HashMap<>())
                        .put(r.getDate(2).toLocalDate(), r.getDouble(3));
                }
            }
            var sp = new ArrayList<SanPham>();
            String sqlSP = """
                SELECT k.MaSanPham,k.TenSanPham,k.DonViTinh,k.TonCoTheBan,
                       k.MucTonToiThieu,s.TrangThai,n.NgayDau
                FROM dbo.V_TonKho k JOIN dbo.SanPham s ON s.MaSanPham=k.MaSanPham
                LEFT JOIN (
                  SELECT d.MaSanPham,MIN(CAST(p.NgayNhap AS date)) NgayDau
                  FROM dbo.ChiTietPhieuNhap d JOIN dbo.PhieuNhap p ON p.MaPhieuNhap=d.MaPhieuNhap
                  GROUP BY d.MaSanPham
                ) n ON n.MaSanPham=k.MaSanPham
                ORDER BY k.MaSanPham
                """;
            try (var p = c.prepareStatement(sqlSP); var r = p.executeQuery()) {
                while (r.next()) {
                    var dau = r.getDate(7);
                    sp.add(new SanPham(r.getInt(1), r.getString(2), r.getString(3),
                        r.getBigDecimal(4), r.getBigDecimal(5), r.getBoolean(6),
                        dau == null ? null : dau.toLocalDate(),
                        Map.copyOf(ban.getOrDefault(r.getInt(1), Map.of()))));
                }
            }
            var lo = new ArrayList<Lo>();
            try (var p = c.prepareStatement("""
                  SELECT MaLoHang,MaSanPham,HanSuDung,SoLuongTon,PhanTramGiamGia
                  FROM dbo.V_CanhBaoHanSuDung WHERE SoLuongTon>0
                  ORDER BY HanSuDung,MaLoHang
                  """); var r = p.executeQuery()) {
                while (r.next()) lo.add(new Lo(r.getInt(1), r.getInt(2),
                    r.getDate(3).toLocalDate(), r.getBigDecimal(4), r.getBigDecimal(5)));
            }
            KinhDoanh kd;
            try (var p = c.prepareStatement("""
                SELECT COUNT(*),COALESCE(SUM(ThanhToan),0),COALESCE(SUM(LoiNhuanGop),0)
                FROM dbo.V_LoiNhuan WHERE NgayLap>=? AND NgayLap<?
                """)) {
                p.setTimestamp(1,Timestamp.valueOf(ngay.minusDays(30).atStartOfDay()));
                p.setTimestamp(2,Timestamp.valueOf(ngay.atStartOfDay()));
                try(var r=p.executeQuery()){
                    r.next(); kd=new KinhDoanh(r.getLong(1),r.getBigDecimal(2),r.getBigDecimal(3));
                }
            }
            return new DuLieu(ngay,List.copyOf(sp),List.copyOf(lo),kd);
        }
    }
}
