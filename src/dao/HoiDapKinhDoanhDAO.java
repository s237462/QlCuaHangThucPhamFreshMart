package dao;

import model.HoiDapKinhDoanh.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Các truy vấn chỉ đọc, dùng câu lệnh cố định và tham số ngày. Không thi hành SQL do AI tạo. */
public final class HoiDapKinhDoanhDAO {
    public LocalDate ngayHienTai() throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(true);
             PreparedStatement p = c.prepareStatement("SELECT CAST(GETDATE() AS date)");
             ResultSet r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Không xác định được ngày trên SQL Server.");
            return r.getDate(1).toLocalDate();
        }
    }

    private static void ngay(PreparedStatement p, Ky ky) throws SQLException {
        p.setTimestamp(1, Timestamp.valueOf(ky.tu().atStartOfDay()));
        p.setTimestamp(2, Timestamp.valueOf(ky.den().plusDays(1).atStartOfDay()));
        p.setQueryTimeout(15);
    }

    public BaoCao tai(Ky ky, boolean canMatHang) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(true)) {
            Tong tong;
            // V_LoiNhuan đã trừ giảm giá ở cấp hóa đơn và loại hóa đơn hủy.
            // LEFT JOIN giữ cả hóa đơn hủy để đếm trạng thái mà không tính vào doanh thu.
            String sql = """
                SELECT
                    COUNT(CASE WHEN h.TrangThai=N'Đã thanh toán' THEN 1 END),
                    COUNT(CASE WHEN h.TrangThai=N'Đã hủy' THEN 1 END),
                    COALESCE(SUM(CASE WHEN h.TrangThai=N'Đã thanh toán' THEN v.ThanhToan ELSE 0 END),0),
                    COALESCE(SUM(CASE WHEN h.TrangThai=N'Đã thanh toán' THEN v.GiaVon ELSE 0 END),0),
                    COALESCE(SUM(CASE WHEN h.TrangThai=N'Đã thanh toán' THEN v.LoiNhuanGop ELSE 0 END),0)
                FROM dbo.HoaDon h LEFT JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon
                WHERE h.NgayLap>=? AND h.NgayLap<?
                """;
            try (PreparedStatement p = c.prepareStatement(sql)) {
                ngay(p, ky);
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) throw new SQLException("Không đọc được thống kê hóa đơn.");
                    tong = new Tong(r.getLong(1), r.getLong(2), r.getBigDecimal(3),
                        r.getBigDecimal(4), r.getBigDecimal(5));
                }
            }
            List<MatHang> ds = new ArrayList<>();
            if (canMatHang) {
                String sqlHang = """
                    SELECT d.MaSanPham,p.TenSanPham,u.TenDonViTinh,
                           SUM(d.SoLuong),SUM(d.ThanhTien)
                    FROM dbo.V_ChiTietHoaDon d JOIN dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon
                    JOIN dbo.SanPham p ON p.MaSanPham=d.MaSanPham
                    JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
                    WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
                    GROUP BY d.MaSanPham,p.TenSanPham,u.TenDonViTinh
                    ORDER BY 5 DESC, d.MaSanPham
                    """;
                try (PreparedStatement p = c.prepareStatement(sqlHang)) {
                    ngay(p, ky);
                    try (ResultSet r = p.executeQuery()) {
                        while (r.next()) ds.add(new MatHang(r.getInt(1),r.getString(2),
                            r.getString(3),r.getBigDecimal(4),r.getBigDecimal(5)));
                    }
                }
            }
            return new BaoCao(ky,tong,List.copyOf(ds));
        }
    }
}
