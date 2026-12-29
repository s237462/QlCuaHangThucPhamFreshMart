package dao;

import model.*;

import java.sql.*;
import java.util.ArrayList;

public class KhoHangDAO {
    public ArrayList<TonKho> layDanhSach() throws SQLException {
        var cauHinh = service.CaiDatService.capNhat();
        // Một dòng cho mỗi lô. LEFT JOIN giữ cả thực phẩm chưa từng nhập.
        String sql =
                "SELECT k.*,s.MaVach,s.TrangThai AS DangBan,v.MaLoHang,v.SoNgayConLai,v.TrangThai"
                    + " AS TinhTrangLo,v.SoLuongTon,l.MaLoNhaSanXuat,l.NgaySanXuat,l.HanSuDung,"
                        + (util.PhanQuyen.quanLy()
                                ? "c.GiaNhap,"
                                : "CAST(0 AS decimal(18,2)) AS GiaNhap,")
                        + "c.SoLuong,p.MaPhieuNhap,p.NgayNhap,n.TenNhaCungCap "
                        + "FROM dbo.V_TonKho k JOIN dbo.SanPham s ON s.MaSanPham=k.MaSanPham "
                        + "LEFT JOIN dbo.V_CanhBaoHanSuDung v ON v.MaSanPham=k.MaSanPham "
                        + "LEFT JOIN dbo.LoHang l ON l.MaLoHang=v.MaLoHang "
                        + "LEFT JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap "
                        + "LEFT JOIN dbo.PhieuNhap p ON p.MaPhieuNhap=c.MaPhieuNhap "
                        + "LEFT JOIN dbo.NhaCungCap n ON n.MaNhaCungCap=p.MaNhaCungCap "
                        + "ORDER BY k.MaSanPham,l.HanSuDung,l.MaLoHang";
        ArrayList<TonKho> ds = new ArrayList<>();
        try (Connection cn = util.PhanQuyen.ketNoi(false);
                PreparedStatement ps = cn.prepareStatement(sql);
                ResultSet r = ps.executeQuery()) {
            TonKho sp = null;
            while (r.next()) {
                int id = r.getInt("MaSanPham");
                if (sp == null || sp.id() != id) {
                    sp =
                            new TonKho(
                                    id,
                                    r.getString("TenSanPham"),
                                    r.getString("TenDanhMuc"),
                                    r.getString("DonViTinh"),
                                    r.getString("MaVach"),
                                    r.getBigDecimal("TongTonKho"),
                                    r.getBigDecimal("TonCoTheBan"),
                                    r.getBigDecimal("MucTonToiThieu"),
                                    r.getBoolean("DangBan"),
                                    new ArrayList<>());
                    ds.add(sp);
                }
                int ma = r.getInt("MaLoHang");
                if (r.wasNull()) continue;
                Date sx = r.getDate("NgaySanXuat");
                sp.cacLo()
                        .add(
                                new LoHang(
                                        ma,
                                        r.getString("MaLoNhaSanXuat"),
                                        r.getInt("MaPhieuNhap"),
                                        r.getString("TenNhaCungCap"),
                                        r.getDate("NgayNhap").toLocalDate(),
                                        sx == null ? null : sx.toLocalDate(),
                                        r.getDate("HanSuDung").toLocalDate(),
                                        r.getInt("SoNgayConLai"),
                                        cauHinh.han(r.getInt("SoNgayConLai"), false),
                                        r.getBigDecimal("SoLuong"),
                                        r.getBigDecimal("SoLuongTon"),
                                        r.getBigDecimal("GiaNhap")));
            }
        }
        return ds;
    }
}
