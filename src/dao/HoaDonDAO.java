package dao;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import model.BanHang.*;
import model.DonDaBan;

public class HoaDonDAO {
  public List<DonDaBan> doc(LocalDate tu, LocalDate den) throws SQLException {
    service.HoaDonService.kiemTra(tu, den);
    var cfg = service.CaiDatService.capNhat();
    String sql =
        """
SELECT h.MaHoaDon,h.NgayLap,h.MaNhanVien,n.HoTen,h.MaKhachHang,k.HoTen,
       h.PhuongThucThanhToan,h.TrangThai,h.GiamGia,
       p.MaSanPham,p.TenSanPham,u.TenDonViTinh,l.MaLoHang,l.HanSuDung,
       d.SoLuong,d.DonGia,d.PhanTramGiamGia,
       COALESCE((SELECT SUM(CASE WHEN x.SoDiem>0 THEN x.SoDiem ELSE 0 END) FROM dbo.LichSuDiem x WHERE x.MaHoaDon=h.MaHoaDon),0),
       COALESCE((SELECT SUM(CASE WHEN x.SoDiem<0 THEN -x.SoDiem ELSE 0 END) FROM dbo.LichSuDiem x WHERE x.MaHoaDon=h.MaHoaDon),0)
FROM dbo.HoaDon h
JOIN dbo.NhanVien n ON n.MaNhanVien=h.MaNhanVien
LEFT JOIN dbo.KhachHang k ON k.MaKhachHang=h.MaKhachHang
LEFT JOIN dbo.ChiTietHoaDon d ON d.MaHoaDon=h.MaHoaDon
LEFT JOIN dbo.LoHang l ON l.MaLoHang=d.MaLoHang
LEFT JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
LEFT JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
LEFT JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
WHERE h.NgayLap>=? AND h.NgayLap<?
ORDER BY h.NgayLap DESC,h.MaHoaDon DESC,d.MaChiTietHoaDon
""";
    List<DonDaBan> list = new ArrayList<>();
    try (Connection c = util.PhanQuyen.ketNoi(false);
        PreparedStatement s = c.prepareStatement(sql)) {
      s.setTimestamp(1, Timestamp.valueOf(tu.atStartOfDay()));
      s.setTimestamp(2, Timestamp.valueOf(den.plusDays(1).atStartOfDay()));
      try (ResultSet r = s.executeQuery()) {
        DonDaBan don = null;
        while (r.next()) {
          if (don == null || don.hd().id() != r.getInt(1)) {
            HoaDon hd =
                new HoaDon(
                    r.getInt(1),
                    r.getTimestamp(2).toLocalDateTime(),
                    r.getBigDecimal(9),
                    r.getInt(18),
                    r.getInt(19),
                    cfg);
            Nguoi nv = new Nguoi(r.getInt(3), r.getString(4));
            Nguoi kh = new Nguoi(r.getInt(5), r.getString(6) == null ? "Khách lẻ" : r.getString(6));
            don =
                new DonDaBan(
                    hd,
                    nv,
                    kh,
                    r.getString(7),
                    r.getString(8),
                    r.getBigDecimal(9),
                    new ArrayList<>());
            list.add(don);
          }
          if (r.getObject(13) != null)
            don.ds()
                .add(
                    new Dong(
                        r.getInt(10),
                        r.getString(11),
                        r.getString(12),
                        r.getInt(13),
                        r.getDate(14).toLocalDate(),
                        r.getBigDecimal(15),
                        r.getBigDecimal(16),
                        r.getBigDecimal(17)));
        }
      }
    }
    return list;
  }
}
