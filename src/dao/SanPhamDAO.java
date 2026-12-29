package dao;


import model.SanPham;
import java.sql.*;
import java.util.ArrayList;

public class SanPhamDAO {
    public ArrayList<SanPham> layDanhSach() throws SQLException {
        String sql = "SELECT p.*, d.TenDanhMuc, u.TenDonViTinh, COALESCE(t.TongTonKho,0) AS Ton "
                + "FROM dbo.SanPham p JOIN dbo.DanhMuc d ON p.MaDanhMuc=d.MaDanhMuc "
                + "JOIN dbo.DonViTinh u ON p.MaDonViTinh=u.MaDonViTinh "
                + "LEFT JOIN dbo.V_TonKho t ON p.MaSanPham=t.MaSanPham ORDER BY p.MaSanPham";
        ArrayList<SanPham> ds = new ArrayList<>();
        try (Connection cn = util.PhanQuyen.ketNoi(false);
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet r = ps.executeQuery()) {
            while (r.next()) {
                SanPham sp = new SanPham();
                sp.setMaSanPham(r.getInt("MaSanPham"));
                sp.setTenSanPham(r.getString("TenSanPham"));
                sp.setMaDanhMuc(r.getInt("MaDanhMuc"));
                sp.setTenDanhMuc(r.getString("TenDanhMuc"));
                sp.setMaDonViTinh(r.getInt("MaDonViTinh"));
                sp.setTenDonViTinh(r.getString("TenDonViTinh"));
                sp.setGiaBan(r.getBigDecimal("GiaBan"));
                sp.setTonKho(r.getBigDecimal("Ton"));
                sp.setMucTonToiThieu(r.getBigDecimal("MucTonToiThieu"));
                sp.setTrangThai(r.getBoolean("TrangThai"));
                sp.setMaVach(chuoi(r.getString("MaVach")));
                sp.setMoTa(chuoi(r.getString("MoTa")));
                sp.setHinhAnh(chuoi(r.getString("HinhAnh")));
                ds.add(sp);
            }
        }
        return ds;
    }

    private String chuoi(String s) {
        return s == null ? "" : s;
    }

    public boolean daNhap(int ma) throws SQLException {
        String sql = "SELECT 1 FROM dbo.ChiTietPhieuNhap WHERE MaSanPham=?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, ma);
            try (ResultSet r = ps.executeQuery()) {
                return r.next();
            }
        }
    }

    public void luu(SanPham sp) throws SQLException {
        boolean them = sp.getMaSanPham() == 0;
        String sql = "INSERT INTO dbo.SanPham (TenSanPham,MaDanhMuc,MaDonViTinh,MaVach,"
                + "GiaBan,MucTonToiThieu,TrangThai,MoTa,HinhAnh) VALUES (?,?,?,?,?,?,?,?,?)";
        if (!them) {
            // Giữ đơn vị của những sản phẩm đã có lịch sử nhập hàng.
            sql = "UPDATE dbo.SanPham SET TenSanPham=?,MaDanhMuc=?,MaDonViTinh=?,MaVach=?,"
                + "GiaBan=?,MucTonToiThieu=?,TrangThai=?,MoTa=?,HinhAnh=? WHERE MaSanPham=? "
                + "AND (MaDonViTinh=? OR NOT EXISTS (SELECT 1 FROM dbo.ChiTietPhieuNhap WHERE MaSanPham=?))";
        }
        int kieu = them ? Statement.RETURN_GENERATED_KEYS : Statement.NO_GENERATED_KEYS;
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql, kieu)) {
            ps.setNString(1, sp.getTenSanPham());
            ps.setInt(2, sp.getMaDanhMuc());
            ps.setInt(3, sp.getMaDonViTinh());
            if (sp.getMaVach().isBlank()) ps.setNull(4, Types.VARCHAR);
            else ps.setString(4, sp.getMaVach());
            ps.setBigDecimal(5, sp.getGiaBan());
            ps.setBigDecimal(6, sp.getMucTonToiThieu());
            ps.setBoolean(7, sp.getTrangThai());
            ps.setNString(8, sp.getMoTa());
            ps.setNString(9, sp.getHinhAnh());
            if (!them) {
                ps.setInt(10, sp.getMaSanPham());
                ps.setInt(11, sp.getMaDonViTinh());
                ps.setInt(12, sp.getMaSanPham());
            }
            if (ps.executeUpdate() != 1) throw new SQLException("Sản phẩm đã bị xóa hoặc đơn vị đã có lịch sử nhập. Hãy tải lại.");
            if (them) {
                try (ResultSet r = ps.getGeneratedKeys()) {
                    if (r.next()) sp.setMaSanPham(r.getInt(1));
                }
            }
        }
    }

    public void doiTrangThai(int ma, boolean bat) throws SQLException {
        String sql = "UPDATE dbo.SanPham SET TrangThai=? WHERE MaSanPham=?";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, bat);
            ps.setInt(2, ma);
            if (ps.executeUpdate() != 1) throw new SQLException("Không tìm thấy sản phẩm.");
        }
    }

    public void xoa(SanPham sp) throws SQLException {
        String sql = "DELETE FROM dbo.SanPham WHERE MaSanPham=? AND TenSanPham=? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietPhieuNhap WHERE MaSanPham=?) "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietKhuyenMai WHERE MaSanPham=?)";
        try (Connection cn = util.PhanQuyen.ketNoi(true);
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, sp.getMaSanPham());
            ps.setNString(2, sp.getTenSanPham());
            ps.setInt(3, sp.getMaSanPham());
            ps.setInt(4, sp.getMaSanPham());
            if (ps.executeUpdate() != 1) throw new SQLException(
                "Sản phẩm đã thay đổi, có lịch sử nhập hoặc liên kết khuyến mãi. Hãy tải lại hoặc chọn Ngừng bán.");
        }
    }
}
