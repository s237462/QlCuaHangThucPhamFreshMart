package dao;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import model.HanSuDung;

public class HanSuDungDAO {
  public List<HanSuDung> tai() throws SQLException {
    service.CaiDatService.capNhat();
    String sql =
        "SELECT v.*,s.GiaBan,s.TrangThai AS"
            + " DangBan,u.TenDonViTinh,l.MaLoNhaSanXuat,n.TenNhaCungCap,m.TenDanhMuc FROM"
            + " dbo.V_CanhBaoHanSuDung v JOIN dbo.SanPham s ON s.MaSanPham=v.MaSanPham JOIN"
            + " dbo.DanhMuc m ON m.MaDanhMuc=s.MaDanhMuc JOIN dbo.DonViTinh u ON"
            + " u.MaDonViTinh=s.MaDonViTinh JOIN dbo.LoHang l ON l.MaLoHang=v.MaLoHang JOIN"
            + " dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap JOIN dbo.PhieuNhap p ON"
            + " p.MaPhieuNhap=c.MaPhieuNhap JOIN dbo.NhaCungCap n ON n.MaNhaCungCap=p.MaNhaCungCap"
            + " WHERE v.SoLuongTon>0 ORDER BY v.HanSuDung,v.MaLoHang";
    List<HanSuDung> ds = new ArrayList<>();
    try (Connection cn = util.PhanQuyen.ketNoi(false);
        PreparedStatement ps = cn.prepareStatement(sql);
        ResultSet r = ps.executeQuery()) {
      while (r.next()) {
        ds.add(
            new HanSuDung(
                r.getInt("MaLoHang"),
                r.getInt("MaSanPham"),
                r.getString("TenSanPham"),
                r.getString("TenDonViTinh"),
                r.getString("MaLoNhaSanXuat"),
                r.getString("TenNhaCungCap"),
                r.getDate("HanSuDung").toLocalDate(),
                r.getInt("SoNgayConLai"),
                r.getBigDecimal("SoLuongTon"),
                r.getBigDecimal("GiaBan"),
                r.getBigDecimal("PhanTramGiamGia"),
                r.getBoolean("DangBan"),
                r.getString("TenDanhMuc")));
      }
    }
    return ds;
  }

  // Kiểm tra lại lô ngay lúc ghi, tránh ghi đè mức giảm người khác vừa sửa.
  public void doiGiamGia(HanSuDung lo, BigDecimal muc) throws SQLException {
    if (!util.PhanQuyen.quanLy())
      throw new SecurityException("Chỉ quản lý được thay đổi mức giảm.");
    if (lo == null
        || lo.id() <= 0
        || lo.giam() == null
        || muc == null
        || muc.signum() < 0
        || muc.compareTo(BigDecimal.valueOf(100)) > 0
        || muc.stripTrailingZeros().scale() > 2)
      throw new IllegalArgumentException("Mức giảm phải từ 0 đến 100%, tối đa 2 chữ số thập phân.");

    String sql =
        "UPDATE dbo.LoHang SET PhanTramGiamGia=? WHERE MaLoHang=? AND PhanTramGiamGia=? AND"
            + " EXISTS (SELECT 1 FROM dbo.V_CanhBaoHanSuDung v JOIN dbo.SanPham s ON"
            + " s.MaSanPham=v.MaSanPham WHERE v.MaLoHang=? AND v.SoLuongTon>0 ";
    if (muc.signum() > 0)
      sql +=
          "AND v.SoNgayConLai BETWEEN 0 AND (SELECT CanhBao FROM dbo.FreshMartCaiDat"
              + " WHERE Id=1) AND s.TrangThai=1 AND s.GiaBan=? ";
    sql += ")";
    try (Connection cn = util.PhanQuyen.ketNoi(true);
        PreparedStatement ps = cn.prepareStatement(sql)) {
      ps.setBigDecimal(1, muc);
      ps.setInt(2, lo.id());
      ps.setBigDecimal(3, lo.giam());
      ps.setInt(4, lo.id());
      if (muc.signum() > 0) ps.setBigDecimal(5, lo.gia());
      if (ps.executeUpdate() != 1)
        throw new SQLException("Lô đã thay đổi hoặc không còn đủ điều kiện. Hãy làm mới.");
    }
  }
}
