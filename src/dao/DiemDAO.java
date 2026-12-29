package dao;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class DiemDAO {
    public record Don(int id, BigDecimal tien, int diem) {
        public Don(int id, BigDecimal tien) {
            this(id, tien, diemCu(tien));
        }

        public String toString() {
            return String.format(
                    Locale.forLanguageTag("vi-VN"), "HD%03d    •    %,.2f đ", id, tien);
        }
    }

    public record TongHop(Map<Integer, LocalDate> lanCuoi, long cong, long tru) {}

    private static int diemCu(BigDecimal tien) {
        return model.CaiDat.macDinh().tich(tien);
    }

    public static int tich(BigDecimal tien) {
        return service.CaiDatService.hienTai().tich(tien);
    }

    public static BigDecimal giam(int diem) {
        return service.CaiDatService.hienTai().giam(diem);
    }

    public static TongHop tongHop() throws SQLException {
        Map<Integer, LocalDate> m = new HashMap<>();
        try (Connection c = util.PhanQuyen.ketNoi(false);
                Statement s = c.createStatement()) {
            try (ResultSet r =
                    s.executeQuery(
                            "SELECT MaKhachHang,MAX(NgayLap) FROM dbo.HoaDon WHERE MaKhachHang IS"
                                    + " NOT NULL AND TrangThai=N'Đã thanh toán' GROUP BY"
                                    + " MaKhachHang")) {
                while (r.next()) m.put(r.getInt(1), r.getDate(2).toLocalDate());
            }
            try (ResultSet r =
                    s.executeQuery(
                            "SELECT SUM(CASE WHEN d.SoDiem>0 THEN CAST(d.SoDiem AS bigint) ELSE 0"
                                + " END),SUM(CASE WHEN d.SoDiem<0 THEN -CAST(d.SoDiem AS bigint)"
                                + " ELSE 0 END) FROM dbo.LichSuDiem d JOIN dbo.HoaDon h ON"
                                + " h.MaHoaDon=d.MaHoaDon WHERE h.TrangThai=N'Đã thanh toán' AND"
                                + " h.MaKhachHang IS NOT NULL AND"
                                + " YEAR(d.NgayGiaoDich)=YEAR(CURRENT_TIMESTAMP) AND"
                                + " MONTH(d.NgayGiaoDich)=MONTH(CURRENT_TIMESTAMP)")) {
                r.next();
                return new TongHop(m, r.getLong(1), r.getLong(2));
            }
        }
    }

    private static final String CHUA =
            "SELECT h.MaHoaDon,v.ThanhToan,COALESCE(h.DiemDuKien,CAST(FLOOR(v.ThanhToan/10000.0) AS"
                + " int)) FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon WHERE"
                + " h.MaKhachHang=? AND h.TrangThai=N'Đã thanh toán' AND (h.DiemDuKien>0 OR"
                + " (h.DiemDuKien IS NULL AND v.ThanhToan>=10000)) AND NOT EXISTS (SELECT 1 FROM"
                + " dbo.LichSuDiem d WHERE d.MaHoaDon=h.MaHoaDon AND d.SoDiem>0) ";

    public static List<Don> choTich(int kh) throws SQLException {
        service.CaiDatService.capNhat();
        List<Don> ds = new ArrayList<>();
        try (Connection c = util.PhanQuyen.ketNoi(false);
                PreparedStatement p = c.prepareStatement(CHUA + "ORDER BY h.MaHoaDon DESC")) {
            p.setInt(1, kh);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) ds.add(new Don(r.getInt(1), r.getBigDecimal(2), r.getInt(3)));
            }
        }
        return ds;
    }

    static void khoa(Connection c, int kh) throws SQLException {
        String sql =
                "SELECT MaKhachHang FROM dbo.KhachHang WITH (UPDLOCK,HOLDLOCK) WHERE MaKhachHang=?";
        if (c.getMetaData().getDatabaseProductName().equals("H2"))
            sql = "SELECT MaKhachHang FROM dbo.KhachHang WHERE MaKhachHang=? FOR UPDATE";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, kh);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("Không tìm thấy khách hàng.");
            }
        }
    }

    public static long soDu(int kh) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(false)) {
            return soDu(c, kh);
        }
    }

    static long soDu(Connection c, int kh) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement(
                        "SELECT DiemTichLuy FROM dbo.V_DiemKhachHang WHERE MaKhachHang=?")) {
            p.setInt(1, kh);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("Không tìm thấy khách hàng.");
                return r.getLong(1);
            }
        }
    }

    static void ghi(Connection c, int hd, int diem) throws SQLException {
        if (diem == 0) return;
        try (PreparedStatement p =
                c.prepareStatement(
                        "INSERT INTO dbo.LichSuDiem(MaHoaDon,SoDiem,GhiChu) VALUES(?,?,?)")) {
            p.setInt(1, hd);
            p.setInt(2, diem);
            p.setNString(3, diem > 0 ? "Tích điểm mua hàng" : "Đổi điểm giảm giá");
            if (p.executeUpdate() != 1) throw new SQLException("Không ghi được điểm.");
        }
    }

    public static void boSung(int kh, Don don) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(false)) {
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            c.setAutoCommit(false);
            try {
                khoa(c, kh);
                try (PreparedStatement p = c.prepareStatement(CHUA + "AND h.MaHoaDon=?")) {
                    p.setInt(1, kh);
                    p.setInt(2, don.id());
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()
                                || r.getBigDecimal(2).compareTo(don.tien()) != 0
                                || r.getInt(3) != don.diem())
                            throw new SQLException(
                                    "Hóa đơn đã tích điểm hoặc đã thay đổi. Hãy tải lại.");
                    }
                }
                ghi(c, don.id(), don.diem());
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
