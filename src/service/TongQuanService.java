package service;

import model.ThongKe;

import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

public class TongQuanService {
    public record Don(int id, LocalDateTime ngay, String ten, String pt, BigDecimal thu) {}

    public record Data(
            LocalDate date,
            ThongKe stats,
            long moi,
            int[] counts,
            List<Don> dons,
            Map<Integer, java.awt.image.BufferedImage> photos) {}

    public Data tai() throws SQLException {
        LocalDate date;
        long moi;
        var dons = new ArrayList<Don>();
        int[] counts = new int[4];
        try (var c = util.PhanQuyen.ketNoi(true);
                var s = c.createStatement()) {
            try (var r = s.executeQuery("SELECT CAST(CURRENT_TIMESTAMP AS date)")) {
                r.next();
                date = r.getDate(1).toLocalDate();
            }
            try (var p =
                    c.prepareStatement(
                            "SELECT COUNT(*) FROM dbo.KhachHang WHERE NgayDangKy>=? AND"
                                + " NgayDangKy<?")) {
                p.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
                p.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
                try (var r = p.executeQuery()) {
                    r.next();
                    moi = r.getLong(1);
                }
            }
            try (var r =
                    s.executeQuery(
                            """
SELECT TOP (5) h.MaHoaDon,h.NgayLap,k.HoTen,h.PhuongThucThanhToan,v.ThanhToan
FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON h.MaHoaDon=v.MaHoaDon
LEFT JOIN dbo.KhachHang k ON h.MaKhachHang=k.MaKhachHang
ORDER BY h.NgayLap DESC,h.MaHoaDon DESC
""")) {
                while (r.next())
                    dons.add(
                            new Don(
                                    r.getInt(1),
                                    r.getTimestamp(2).toLocalDateTime(),
                                    Objects.toString(r.getString(3), "Khách lẻ"),
                                    r.getString(4),
                                    r.getBigDecimal(5)));
            }
        }
        var cfg = CaiDatService.capNhat();
        for (var p : new KhoHangService().tai()) {
            if (p.trangThai().equals("Sắp hết hàng")) counts[2]++;
            if (p.trangThai().equals("Hết hàng")) counts[3]++;
            for (var l : p.cacLo())
                if (l.ton().signum() > 0) {
                    if (l.soNgay() < 0) counts[0]++;
                    else if (l.soNgay() <= cfg.canhBao()) counts[1]++;
                }
        }
        var stats = new ThongKeService().tai(date.minusDays(6), date);
        var photos = new HashMap<Integer, java.awt.image.BufferedImage>();
        try (var c = util.PhanQuyen.ketNoi(true);
                var q = c.prepareStatement("SELECT HinhAnh FROM dbo.SanPham WHERE MaSanPham=?")) {
            for (var p : stats.hang().stream().limit(5).toList()) {
                q.setInt(1, p.id());
                try (var r = q.executeQuery()) {
                    if (r.next()) photos.put(p.id(), SanPhamService.docAnh(p.ten(), r.getString(1)));
                }
            }
        }
        return new Data(date, stats, moi, counts, dons, photos);
    }
}
