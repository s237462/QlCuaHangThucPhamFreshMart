package dao;

import model.HoiDapNghiepVu.*;
import model.HoiDapKinhDoanh.Ky;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** SQL cố định, tham số hóa. Mọi truy vấn đều xác thực quyền quản lý. */
public class HoiDapNghiepVuDAO {
    public static final int GIOI_HAN = 20;

    private static PreparedStatement query(Connection c, String sql) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        try {
            p.setQueryTimeout(15);
            return p;
        } catch (SQLException ex) {
            p.close();
            throw ex;
        }
    }
    private static void ky(PreparedStatement p, Ky k) throws SQLException {
        p.setTimestamp(1, Timestamp.valueOf(k.tu().atStartOfDay()));
        p.setTimestamp(2, Timestamp.valueOf(k.den().plusDays(1).atStartOfDay()));
    }

    public LocalDate ngayHienTai() throws SQLException {
        try (var c = util.PhanQuyen.ketNoi(true);
             var p = query(c, "SELECT CAST(GETDATE() AS date)");
             var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Không đọc được ngày trên SQL Server.");
            return r.getDate(1).toLocalDate();
        }
    }

    public ChungTu hoaDon(int id) throws SQLException {
        // Tổng giảm giá ở cấp hóa đơn được trừ một lần, kể cả khi có nhiều sản phẩm/lô.
        String sql = """
            WITH Hang AS (
                SELECT p.MaSanPham, p.TenSanPham, u.TenDonViTinh,
                       SUM(d.SoLuong) SL,
                       SUM(ROUND(d.SoLuong*d.DonGia*(100-d.PhanTramGiamGia)/100.0,2)) Tien
                FROM dbo.ChiTietHoaDon d
                JOIN dbo.LoHang l ON l.MaLoHang=d.MaLoHang
                JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
                JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
                JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
                WHERE d.MaHoaDon=?
                GROUP BY p.MaSanPham,p.TenSanPham,u.TenDonViTinh
            ), Tong AS (
                SELECT COUNT_BIG(*) SoMatHang, COALESCE(SUM(Tien),0) TongTien FROM Hang
            )
            SELECT TOP (20) h.MaHoaDon,h.NgayLap,h.TrangThai,h.PhuongThucThanhToan,
                   t.TongTien-COALESCE(h.GiamGia,0),t.SoMatHang,
                   a.MaSanPham,a.TenSanPham,a.TenDonViTinh,a.SL,a.Tien
            FROM dbo.HoaDon h CROSS JOIN Tong t LEFT JOIN Hang a ON 1=1
            WHERE h.MaHoaDon=?
            ORDER BY a.MaSanPham
            """;
        try (var c=util.PhanQuyen.ketNoi(true); var p=query(c,sql)) {
            p.setInt(1,id); p.setInt(2,id);
            try(var r=p.executeQuery()) {
                if(!r.next()) return null;
                var ngay=r.getTimestamp(2).toLocalDateTime();
                String tt=r.getString(3), pt=r.getString(4);
                var tong=r.getBigDecimal(5); long so=r.getLong(6);
                List<MatHang> ds=new ArrayList<>();
                do {
                    if(r.getObject(7)!=null) ds.add(new MatHang(r.getInt(7),r.getString(8),
                        r.getString(9),r.getBigDecimal(10),r.getBigDecimal(11)));
                } while(r.next());
                return new ChungTu(id,ngay,tt,pt,null,tong,so,ds);
            }
        }
    }

    public List<ThanhToan> thanhToan(Ky k) throws SQLException {
        String sql = """
            SELECT h.PhuongThucThanhToan,COUNT_BIG(*),SUM(v.ThanhToan)
            FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon
            WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
            GROUP BY h.PhuongThucThanhToan ORDER BY 3 DESC,1
            """;
        List<ThanhToan> ds=new ArrayList<>();
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)) {
            ky(p,k);
            try(var r=p.executeQuery()) {
                while(r.next()) ds.add(new ThanhToan(r.getString(1),r.getLong(2),r.getBigDecimal(3)));
            }
        }
        return List.copyOf(ds);
    }

    public ChungTu phieuNhap(int id) throws SQLException {
        String sql = """
            WITH Hang AS (
                SELECT d.MaSanPham,s.TenSanPham,u.TenDonViTinh,SUM(d.SoLuong) SL,
                       SUM(ROUND(d.SoLuong*d.GiaNhap,2)) Tien
                FROM dbo.ChiTietPhieuNhap d
                JOIN dbo.SanPham s ON s.MaSanPham=d.MaSanPham
                JOIN dbo.DonViTinh u ON u.MaDonViTinh=s.MaDonViTinh
                WHERE d.MaPhieuNhap=?
                GROUP BY d.MaSanPham,s.TenSanPham,u.TenDonViTinh
            ), SoHang AS (SELECT COUNT_BIG(*) AS SoMatHang FROM Hang),
            GiaTri AS (
                SELECT COALESCE(SUM(ThanhTien),0) AS TongTien
                FROM dbo.V_ChiTietPhieuNhap WHERE MaPhieuNhap=?
            )
            SELECT TOP (20) p.NgayNhap,n.TenNhaCungCap,t.TongTien,b.SoMatHang,
                           a.MaSanPham,a.TenSanPham,a.TenDonViTinh,a.SL,a.Tien
            FROM dbo.PhieuNhap p JOIN dbo.NhaCungCap n ON n.MaNhaCungCap=p.MaNhaCungCap
            CROSS JOIN GiaTri t CROSS JOIN SoHang b LEFT JOIN Hang a ON 1=1
            WHERE p.MaPhieuNhap=? ORDER BY a.MaSanPham
            """;
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)) {
            p.setInt(1,id);p.setInt(2,id);p.setInt(3,id);
            try(var r=p.executeQuery()) {
                if(!r.next())return null;
                var ngay=r.getTimestamp(1).toLocalDateTime();String ncc=r.getString(2);
                var tong=r.getBigDecimal(3);long so=r.getLong(4);
                List<MatHang> ds=new ArrayList<>();
                do {
                    if(r.getObject(5)!=null)ds.add(new MatHang(r.getInt(5),r.getString(6),
                        r.getString(7),r.getBigDecimal(8),r.getBigDecimal(9)));
                }while(r.next());
                return new ChungTu(id,ngay,null,null,ncc,tong,so,ds);
            }
        }
    }

    public NhapTong nhapTong(Ky k) throws SQLException {
        // CTE nhóm theo phiếu trước khi cộng tổng, tránh nhân bản số phiếu theo lô.
        String sql = """
            WITH Phieu AS (
                SELECT p.MaPhieuNhap FROM dbo.PhieuNhap p
                WHERE p.NgayNhap>=? AND p.NgayNhap<?
            ), ChiTiet AS (
                SELECT d.MaPhieuNhap,COUNT_BIG(d.MaLoHang) SoLo,SUM(d.ThanhTien) Tien
                FROM dbo.V_ChiTietPhieuNhap d JOIN Phieu p ON p.MaPhieuNhap=d.MaPhieuNhap
                GROUP BY d.MaPhieuNhap
            )
            SELECT COUNT_BIG(*),COALESCE(SUM(d.SoLo),0),COALESCE(SUM(d.Tien),0)
            FROM Phieu p LEFT JOIN ChiTiet d ON d.MaPhieuNhap=p.MaPhieuNhap
            """;
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)) {
            ky(p,k);
            try(var r=p.executeQuery()){
                if(!r.next())throw new SQLException("Không đọc được thống kê nhập hàng.");
                return new NhapTong(r.getLong(1),r.getLong(2),r.getBigDecimal(3));
            }
        }
    }

    public NhanSu nhanSu() throws SQLException {
        String sql="""
            SELECT COUNT_BIG(*),COUNT_BIG(CASE WHEN TrangThai=1 THEN 1 END),
                   COUNT_BIG(CASE WHEN TrangThai=0 THEN 1 END)
            FROM dbo.NhanVien
            """;
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Không đọc được thống kê nhân viên.");
            return new NhanSu(r.getLong(1),r.getLong(2),r.getLong(3));
        }
    }

    public List<XepHang> doanhSoNhanVien(Ky k, Integer id, boolean theoSoHoaDon) throws SQLException {
        // Lấy tổng từ view doanh thu đã dùng ở trang thống kê. Giữ lịch sử nhân viên đã nghỉ.
        String sql="""
            WITH Ban AS (
                SELECT h.MaNhanVien,COUNT_BIG(*) SoPhieu,SUM(v.ThanhToan) Tien
                FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon
                WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
                GROUP BY h.MaNhanVien
            )
            SELECT TOP (20) n.MaNhanVien,n.HoTen,COALESCE(b.SoPhieu,0),COALESCE(b.Tien,0)
            FROM dbo.NhanVien n LEFT JOIN Ban b ON b.MaNhanVien=n.MaNhanVien
            """ + (id==null?" WHERE b.MaNhanVien IS NOT NULL ":" WHERE n.MaNhanVien=? ")
                + (theoSoHoaDon?" ORDER BY 3 DESC,4 DESC,1":" ORDER BY 4 DESC,3 DESC,1");
        List<XepHang> ds=new ArrayList<>();
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)){
            ky(p,k);if(id!=null)p.setInt(3,id);
            try(var r=p.executeQuery()){
                while(r.next())ds.add(new XepHang(r.getInt(1),r.getString(2),r.getLong(3),r.getBigDecimal(4)));
            }
        }
        return List.copyOf(ds);
    }
}
