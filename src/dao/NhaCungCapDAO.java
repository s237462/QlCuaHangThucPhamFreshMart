package dao;


import model.NhaCungCap;
import java.sql.*;
import java.util.ArrayList;

public class NhaCungCapDAO {
    public ArrayList<NhaCungCap> layDanhSach() throws SQLException {
        ArrayList<NhaCungCap> danhSach = new ArrayList<>();
        // LEFT JOIN giữ lại nhà cung cấp chưa có phiếu nhập.
        String sql = "SELECT d.MaNhaCungCap, d.TenNhaCungCap, d.DiaChi, d.MaSoThue, d.SoDienThoai, d.Email, d.TrangThai, "
                + "COUNT(s.MaPhieuNhap) AS SoPhieuNhap "
                + "FROM dbo.NhaCungCap d LEFT JOIN dbo.PhieuNhap s ON d.MaNhaCungCap = s.MaNhaCungCap "
                + "GROUP BY d.MaNhaCungCap, d.TenNhaCungCap, d.DiaChi, d.MaSoThue, d.SoDienThoai, d.Email, d.TrangThai "
                + "ORDER BY d.MaNhaCungCap";

        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                NhaCungCap dm = new NhaCungCap();
                dm.setMaNhaCungCap(rs.getInt("MaNhaCungCap"));
                dm.setTenNhaCungCap(rs.getString("TenNhaCungCap"));
                dm.setMaSoThue(rs.getString("MaSoThue"));
                dm.setSoDienThoai(rs.getString("SoDienThoai"));
                dm.setEmail(rs.getString("Email"));
                dm.setDiaChi(rs.getString("DiaChi"));
                dm.setTrangThai(rs.getBoolean("TrangThai"));
                dm.setSoPhieuNhap(rs.getInt("SoPhieuNhap"));
                danhSach.add(dm);
            }
        }
        return danhSach;
    }

    // Chuỗi trống lưu thành NULL để nhiều nhà cung cấp có thể chưa có mã số thuế.
    private void ghiThongTin(PreparedStatement ps, NhaCungCap dm) throws SQLException {
        ps.setNString(1, dm.getTenNhaCungCap());
        ps.setNString(2, dm.getDiaChi());
        ps.setString(3, dm.getMaSoThue().isEmpty() ? null : dm.getMaSoThue());
        ps.setString(4, dm.getSoDienThoai().isEmpty() ? null : dm.getSoDienThoai());
        ps.setString(5, dm.getEmail().isEmpty() ? null : dm.getEmail());
    }

    public void them(NhaCungCap dm) throws SQLException {
        String sql = "INSERT INTO dbo.NhaCungCap (TenNhaCungCap, DiaChi, MaSoThue, SoDienThoai, Email, TrangThai) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ghiThongTin(ps, dm);
            ps.setBoolean(6, dm.isTrangThai());
            ps.executeUpdate();
        }
    }

    public void capNhat(NhaCungCap dm) throws SQLException {
        String sql = "UPDATE dbo.NhaCungCap SET TenNhaCungCap = ?, DiaChi = ?, MaSoThue = ?, SoDienThoai = ?, Email = ? WHERE MaNhaCungCap = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ghiThongTin(ps, dm);
            ps.setInt(6, dm.getMaNhaCungCap());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Nhà cung cấp không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    public void doiTrangThai(int ma, boolean trangThai) throws SQLException {
        String sql = "UPDATE dbo.NhaCungCap SET TrangThai = ? WHERE MaNhaCungCap = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThai);
            ps.setInt(2, ma);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Nhà cung cấp không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    // Kiểm tra lại ở SQL khi xóa, kể cả khi giao diện đang hiển thị dữ liệu cũ.
    public void xoa(NhaCungCap muc) throws SQLException {
        String sql = "DELETE FROM dbo.NhaCungCap WHERE MaNhaCungCap = ? AND TenNhaCungCap = ? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.PhieuNhap WHERE MaNhaCungCap = ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, muc.getMaNhaCungCap());
            ps.setNString(2, muc.getTenNhaCungCap());
            ps.setInt(3, muc.getMaNhaCungCap());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không thể xóa. Dữ liệu đã thay đổi hoặc đang được sử dụng. Hãy tải lại.");
            }
        }
    }
}
