package dao;

import model.HoiDapKho.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import util.PhanQuyen;

/** SELECT với danh sách cột cố định, không cung cấp trường nhạy cảm cho nhân viên. */
public final class HoiDapKhoDAO {
    public DuLieu tai() throws SQLException {
        if(!PhanQuyen.mo("Trợ lý AI"))throw new SecurityException("Không có quyền tra cứu.");
        try(Connection c=PhanQuyen.ketNoi(false); Statement s=c.createStatement()){
            s.setQueryTimeout(15);
            LocalDate ngay;
            try(ResultSet r=s.executeQuery("SELECT CAST(GETDATE() AS date)")){
                if(!r.next())throw new SQLException("Không đọc được ngày SQL Server.");
                ngay=r.getDate(1).toLocalDate();
            }
            List<SanPham> sp=new ArrayList<>();
            try(ResultSet r=s.executeQuery("""
                SELECT k.MaSanPham,k.TenSanPham,k.TenDanhMuc,k.DonViTinh,p.MaVach,p.GiaBan,
                       k.TongTonKho,k.TonCoTheBan,k.MucTonToiThieu,p.TrangThai
                FROM dbo.V_TonKho k JOIN dbo.SanPham p ON p.MaSanPham=k.MaSanPham
                ORDER BY k.MaSanPham
                """)){
                while(r.next())sp.add(new SanPham(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),
                    r.getString(5),r.getBigDecimal(6),r.getBigDecimal(7),r.getBigDecimal(8),r.getBigDecimal(9),r.getBoolean(10)));
            }
            List<Lo> lo=new ArrayList<>();
            try(ResultSet r=s.executeQuery("""
                SELECT MaLoHang,MaSanPham,HanSuDung,SoLuongTon,PhanTramGiamGia
                FROM dbo.V_CanhBaoHanSuDung WHERE SoLuongTon>0
                ORDER BY HanSuDung,MaLoHang
                """)){
                while(r.next())lo.add(new Lo(r.getInt(1),r.getInt(2),r.getDate(3).toLocalDate(),r.getBigDecimal(4),r.getBigDecimal(5)));
            }
            List<KhuyenMai> km=new ArrayList<>();
            try(PreparedStatement p=c.prepareStatement("""
                SELECT k.MaKhuyenMai,k.TenKhuyenMai,d.MaSanPham,k.PhanTramGiam,k.NgayBatDau,k.NgayKetThuc
                FROM dbo.KhuyenMai k JOIN dbo.ChiTietKhuyenMai d ON d.MaKhuyenMai=k.MaKhuyenMai
                JOIN dbo.SanPham s ON s.MaSanPham=d.MaSanPham
                WHERE k.TrangThai=1 AND s.TrangThai=1 AND ? BETWEEN k.NgayBatDau AND k.NgayKetThuc
                ORDER BY k.MaKhuyenMai,d.MaSanPham
                """)){
                p.setQueryTimeout(15);p.setDate(1,java.sql.Date.valueOf(ngay));
                try(ResultSet r=p.executeQuery()){
                    while(r.next())km.add(new KhuyenMai(r.getInt(1),r.getString(2),r.getInt(3),r.getBigDecimal(4),
                        r.getDate(5).toLocalDate(),r.getDate(6).toLocalDate()));
                }
            }
            return new DuLieu(ngay,List.copyOf(sp),List.copyOf(lo),List.copyOf(km));
        }
    }
    /** Danh sách nhà cung cấp đang hoạt động, chỉ quản lý; không đọc giá nhập/liên hệ. */
    public List<String> nhaCungCap() throws SQLException {
        try(Connection c=PhanQuyen.ketNoi(true);PreparedStatement p=c.prepareStatement(
            "SELECT TenNhaCungCap FROM dbo.NhaCungCap WHERE TrangThai=1 ORDER BY TenNhaCungCap")){
            p.setQueryTimeout(15);
            try(ResultSet r=p.executeQuery()){
                List<String> ds=new ArrayList<>();while(r.next())ds.add(r.getString(1));
                return List.copyOf(ds);
            }
        }
    }
}
