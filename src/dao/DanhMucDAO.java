package dao;


import model.DanhMuc;
import java.sql.*;
import java.util.ArrayList;

public class DanhMucDAO {
    public ArrayList<DanhMuc> layDanhSach() throws SQLException {
        ArrayList<DanhMuc> danhSach = new ArrayList<>();
        // LEFT JOIN giữ lại danh mục chưa có sản phẩm.
        String sql = "SELECT d.MaDanhMuc, d.TenDanhMuc, d.MoTa, d.TrangThai, "
                + "COUNT(s.MaSanPham) AS SoSanPham "
                + "FROM dbo.DanhMuc d LEFT JOIN dbo.SanPham s ON d.MaDanhMuc = s.MaDanhMuc "
                + "GROUP BY d.MaDanhMuc, d.TenDanhMuc, d.MoTa, d.TrangThai "
                + "ORDER BY d.MaDanhMuc";

        try (Connection cn = util.PhanQuyen.ketNoi(false);
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DanhMuc dm = new DanhMuc();
                dm.setMaDanhMuc(rs.getInt("MaDanhMuc"));
                dm.setTenDanhMuc(rs.getString("TenDanhMuc"));
                dm.setMoTa(rs.getString("MoTa"));
                dm.setTrangThai(rs.getBoolean("TrangThai"));
                dm.setSoSanPham(rs.getInt("SoSanPham"));
                danhSach.add(dm);
            }
        }
        return danhSach;
    }

    public boolean trungTen(String ten, int ma) throws SQLException {
        String sql = "SELECT MaDanhMuc FROM dbo.DanhMuc WHERE TenDanhMuc = ? AND MaDanhMuc <> ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, ten);
            ps.setInt(2, ma);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void them(DanhMuc dm) throws SQLException {
        String sql = "INSERT INTO dbo.DanhMuc (TenDanhMuc, MoTa, TrangThai) VALUES (?, ?, ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, dm.getTenDanhMuc());
            ps.setNString(2, dm.getMoTa());
            ps.setBoolean(3, dm.isTrangThai());
            ps.executeUpdate();
        }
    }

    public void capNhat(DanhMuc dm) throws SQLException {
        String sql = "UPDATE dbo.DanhMuc SET TenDanhMuc = ?, MoTa = ? WHERE MaDanhMuc = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, dm.getTenDanhMuc());
            ps.setNString(2, dm.getMoTa());
            ps.setInt(3, dm.getMaDanhMuc());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Danh mục không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    public void doiTrangThai(int ma, boolean trangThai) throws SQLException {
        String sql = "UPDATE dbo.DanhMuc SET TrangThai = ? WHERE MaDanhMuc = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThai);
            ps.setInt(2, ma);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Danh mục không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    // Kiểm tra lại ở SQL khi xóa, kể cả khi giao diện đang hiển thị dữ liệu cũ.
    public void xoa(DanhMuc muc) throws SQLException {
        String sql = "DELETE FROM dbo.DanhMuc WHERE MaDanhMuc = ? AND TenDanhMuc = ? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE MaDanhMuc = ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, muc.getMaDanhMuc());
            ps.setNString(2, muc.getTenDanhMuc());
            ps.setInt(3, muc.getMaDanhMuc());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không thể xóa. Dữ liệu đã thay đổi hoặc đang được sử dụng. Hãy tải lại.");
            }
        }
    }
}
