package dao;



import model.KhachHang;

import java.sql.*;
import java.util.ArrayList;

public class KhachHangDAO {
    public ArrayList<KhachHang> layDanhSach() throws SQLException {
        String sql =
                "SELECT k.*, v.DiemTichLuy FROM dbo.KhachHang k JOIN dbo.V_DiemKhachHang v ON"
                    + " k.MaKhachHang=v.MaKhachHang ORDER BY k.MaKhachHang DESC";
        ArrayList<KhachHang> ds = new ArrayList<>();
        try (Connection c = util.PhanQuyen.ketNoi(false);
                PreparedStatement p = c.prepareStatement(sql);
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                KhachHang k = new KhachHang();
                k.setMaKhachHang(r.getInt("MaKhachHang"));
                k.setHoTen(r.getString("HoTen"));
                k.setSoDienThoai(r.getString("SoDienThoai"));
                k.setEmail(r.getString("Email"));
                k.setDiaChi(r.getString("DiaChi"));
                k.setNgayDangKy(r.getTimestamp("NgayDangKy").toLocalDateTime());
                k.setDiemTichLuy(r.getLong("DiemTichLuy"));
                ds.add(k);
            }
        }
        return ds;
    }

    public void them(KhachHang k) throws SQLException {
        ghi(k, "INSERT INTO dbo.KhachHang(HoTen,SoDienThoai,Email,DiaChi) VALUES (?,?,?,?)", false);
    }

    public void capNhat(KhachHang k) throws SQLException {
        ghi(
                k,
                "UPDATE dbo.KhachHang SET HoTen=?,SoDienThoai=?,Email=?,DiaChi=? WHERE"
                    + " MaKhachHang=?",
                true);
    }

    private void ghi(KhachHang k, String sql, boolean sua) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(false);
                PreparedStatement p = c.prepareStatement(sql)) {
            p.setNString(1, k.getHoTen());
            p.setString(2, k.getSoDienThoai().isBlank() ? null : k.getSoDienThoai());
            p.setString(3, k.getEmail().isBlank() ? null : k.getEmail());
            p.setNString(4, k.getDiaChi().isBlank() ? null : k.getDiaChi());
            if (sua) p.setInt(5, k.getMaKhachHang());
            if (p.executeUpdate() != 1)
                throw new SQLException("Không tìm thấy khách hàng. Hãy tải lại.");
        }
    }

    public void xoa(KhachHang k) throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(true);
                PreparedStatement p =
                        c.prepareStatement(
                                "DELETE FROM dbo.KhachHang WHERE MaKhachHang=? AND NOT EXISTS"
                                    + " (SELECT 1 FROM dbo.HoaDon WHERE MaKhachHang=?)")) {
            p.setInt(1, k.getMaKhachHang());
            p.setInt(2, k.getMaKhachHang());
            if (p.executeUpdate() != 1)
                throw new SQLException("Khách hàng đã có hóa đơn hoặc không còn tồn tại.");
        }
    }

    public ArrayList<Object[]> lichSu(int ma) throws SQLException {
        String sql =
                "SELECT d.NgayGiaoDich,h.MaHoaDon,d.SoDiem,d.GhiChu FROM dbo.LichSuDiem d JOIN"
                    + " dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon WHERE h.MaKhachHang=? AND"
                    + " h.TrangThai=N'Đã thanh toán' ORDER BY d.NgayGiaoDich DESC,d.MaLichSu DESC";
        ArrayList<Object[]> ds = new ArrayList<>();
        try (Connection c = util.PhanQuyen.ketNoi(false);
                PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, ma);
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    ds.add(
                            new Object[] {
                                r.getTimestamp(1), r.getInt(2), r.getInt(3), r.getString(4)
                            });
            }
        }
        return ds;
    }
}
