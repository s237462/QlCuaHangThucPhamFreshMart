package dao;


import model.DonViTinh;
import java.sql.*;
import java.util.ArrayList;

public class DonViTinhDAO {
    public ArrayList<DonViTinh> layDanhSach() throws SQLException {
        ArrayList<DonViTinh> danhSach = new ArrayList<>();
        // LEFT JOIN giữ lại đơn vị tính chưa có sản phẩm.
        String sql = "SELECT d.MaDonViTinh, d.TenDonViTinh, d.TrangThai, "
                + "COUNT(s.MaSanPham) AS SoSanPham "
                + "FROM dbo.DonViTinh d LEFT JOIN dbo.SanPham s ON d.MaDonViTinh = s.MaDonViTinh "
                + "GROUP BY d.MaDonViTinh, d.TenDonViTinh, d.TrangThai "
                + "ORDER BY d.MaDonViTinh";

        try (Connection cn = util.PhanQuyen.ketNoi(false);
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DonViTinh dvt = new DonViTinh();
                dvt.setMaDonViTinh(rs.getInt("MaDonViTinh"));
                dvt.setTenDonViTinh(rs.getString("TenDonViTinh"));
                dvt.setTrangThai(rs.getBoolean("TrangThai"));
                dvt.setSoSanPham(rs.getInt("SoSanPham"));
                danhSach.add(dvt);
            }
        }
        return danhSach;
    }

    public boolean trungTen(String ten, int ma) throws SQLException {
        String sql = "SELECT MaDonViTinh FROM dbo.DonViTinh WHERE TenDonViTinh = ? AND MaDonViTinh <> ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, ten);
            ps.setInt(2, ma);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void them(DonViTinh dvt) throws SQLException {
        String sql = "INSERT INTO dbo.DonViTinh (TenDonViTinh, TrangThai) VALUES (?, ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, dvt.getTenDonViTinh());
            ps.setBoolean(2, dvt.isTrangThai());
            ps.executeUpdate();
        }
    }

    public void capNhat(DonViTinh dvt) throws SQLException {
        String sql = "UPDATE dbo.DonViTinh SET TenDonViTinh = ? WHERE MaDonViTinh = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setNString(1, dvt.getTenDonViTinh());
            ps.setInt(2, dvt.getMaDonViTinh());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Đơn vị tính không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    public void doiTrangThai(int ma, boolean trangThai) throws SQLException {
        String sql = "UPDATE dbo.DonViTinh SET TrangThai = ? WHERE MaDonViTinh = ?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThai);
            ps.setInt(2, ma);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Đơn vị tính không còn tồn tại. Hãy tải lại.");
            }
        }
    }

    // Kiểm tra lại ở SQL khi xóa, kể cả khi giao diện đang hiển thị dữ liệu cũ.
    public void xoa(DonViTinh muc) throws SQLException {
        String sql = "DELETE FROM dbo.DonViTinh WHERE MaDonViTinh = ? AND TenDonViTinh = ? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE MaDonViTinh = ?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, muc.getMaDonViTinh());
            ps.setNString(2, muc.getTenDonViTinh());
            ps.setInt(3, muc.getMaDonViTinh());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không thể xóa. Dữ liệu đã thay đổi hoặc đang được sử dụng. Hãy tải lại.");
            }
        }
    }
}
