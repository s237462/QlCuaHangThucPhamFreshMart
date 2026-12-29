package dao;

import model.HoiDapKhachHang.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import util.PhanQuyen;

/** Chỉ SELECT, có kiểm tra phiên và quyền riêng ở DAO; không đọc thông tin liên lạc khách hàng. */
public final class HoiDapKhachHangDAO {
    private static final int TIMEOUT=15;

    public LocalDate ngayHienTai()throws SQLException{
        try(var c=PhanQuyen.ketNoi(false);var p=c.prepareStatement("SELECT CAST(GETDATE() AS date)")){
            p.setQueryTimeout(TIMEOUT);
            try(var r=p.executeQuery()){
                if(!r.next())throw new SQLException("Không đọc được ngày hệ thống.");
                return r.getDate(1).toLocalDate();
            }
        }
    }
    private static QuyTac quyTac(Connection c)throws SQLException{
        try(var p=c.prepareStatement("""
            SELECT BatDiem,TienTich,DiemTich,DiemDoi,TienDoi
            FROM dbo.FreshMartCaiDat WHERE Id=1
            """)){
            p.setQueryTimeout(TIMEOUT);
            try(var r=p.executeQuery()){
                if(!r.next())throw new SQLException("Chưa có cấu hình điểm thành viên.");
                return new QuyTac(r.getBoolean(1),r.getInt(2),r.getInt(3),r.getInt(4),r.getInt(5));
            }
        }
    }
    public QuyTac quyTac()throws SQLException{
        try(var c=PhanQuyen.ketNoi(false)){return quyTac(c);}
    }

    /** Nhân viên được xem số dư đúng một mã KH, không truy xuất hàng loạt. */
    public Optional<SoDu> soDu(int id)throws SQLException{
        if(id<=0)throw new IllegalArgumentException("Mã KH không hợp lệ.");
        try(var c=PhanQuyen.ketNoi(false);var p=c.prepareStatement("""
            SELECT MaKhachHang,DiemTichLuy FROM dbo.V_DiemKhachHang WHERE MaKhachHang=?
            """)){
            p.setQueryTimeout(TIMEOUT);p.setInt(1,id);
            QuyTac qt=quyTac(c);
            try(var r=p.executeQuery()){
                return r.next()?Optional.of(new SoDu(r.getInt(1),r.getLong(2),qt)):Optional.empty();
            }
        }
    }
    private static void ky(PreparedStatement p,LocalDate tu,LocalDate den)throws SQLException{
        if(tu==null||den==null||tu.isAfter(den)||java.time.temporal.ChronoUnit.DAYS.between(tu,den)>365)
            throw new IllegalArgumentException("Khoảng thời gian tối đa 366 ngày.");
        p.setQueryTimeout(TIMEOUT);
        p.setTimestamp(1,Timestamp.valueOf(tu.atStartOfDay()));
        p.setTimestamp(2,Timestamp.valueOf(den.plusDays(1).atStartOfDay()));
    }

    public Tong tong(LocalDate tu,LocalDate den)throws SQLException{
        try(var c=PhanQuyen.ketNoi(true);var p=c.prepareStatement("""
            SELECT COUNT(*) AS Tong,COUNT(CASE WHEN NgayDangKy>=? AND NgayDangKy<? THEN 1 END) AS Moi
            FROM dbo.KhachHang
            """)){
            ky(p,tu,den);try(var r=p.executeQuery()){
                if(!r.next())throw new SQLException("Không đọc được số lượng khách hàng.");
                return new Tong(r.getLong(1),r.getLong(2));
            }
        }
    }

    /** Chỉ tính hóa đơn đã thanh toán, số tiền sau giảm giá cấp hóa đơn. */
    public List<Hang> xepHang(LocalDate tu,LocalDate den,boolean theoLuot)throws SQLException{
        String sql="""
            SELECT TOP (10) h.MaKhachHang,COUNT(*) AS Luot,COALESCE(SUM(v.ThanhToan),0) AS ChiTieu
            FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon
            JOIN dbo.KhachHang k ON k.MaKhachHang=h.MaKhachHang
            WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
            GROUP BY h.MaKhachHang
            """+(theoLuot?" ORDER BY Luot DESC,ChiTieu DESC,h.MaKhachHang":" ORDER BY ChiTieu DESC,Luot DESC,h.MaKhachHang");
        try(var c=PhanQuyen.ketNoi(true);var p=c.prepareStatement(sql)){
            ky(p,tu,den);try(var r=p.executeQuery()){
                List<Hang> ds=new ArrayList<>();
                while(r.next())ds.add(new Hang(r.getInt(1),r.getLong(2),r.getBigDecimal(3)));
                return List.copyOf(ds);
            }
        }
    }

    /** Chương trình đang áp dụng, kết thúc trong cửa sổ tính từ ngày hiện tại. */
    public List<KhuyenMai> sapKetThuc(LocalDate ngay,int soNgay)throws SQLException{
        if(ngay==null||soNgay<1||soNgay>365)throw new IllegalArgumentException("Chọn từ 1 đến 365 ngày.");
        try(var c=PhanQuyen.ketNoi(false);var p=c.prepareStatement("""
            SELECT TOP (20) MaKhuyenMai,TenKhuyenMai,PhanTramGiam,NgayKetThuc
            FROM dbo.KhuyenMai
            WHERE TrangThai=1 AND NgayBatDau<=? AND NgayKetThuc>=? AND NgayKetThuc<=?
            ORDER BY NgayKetThuc,MaKhuyenMai
            """)){
            p.setQueryTimeout(TIMEOUT);p.setDate(1,java.sql.Date.valueOf(ngay));
            p.setDate(2,java.sql.Date.valueOf(ngay));p.setDate(3,java.sql.Date.valueOf(ngay.plusDays(soNgay)));
            try(var r=p.executeQuery()){
                List<KhuyenMai> ds=new ArrayList<>();
                while(r.next())ds.add(new KhuyenMai(r.getInt(1),r.getString(2),r.getBigDecimal(3),r.getDate(4).toLocalDate()));
                return List.copyOf(ds);
            }
        }
    }

    /** Gợi ý an toàn hơn: chỉ lô còn hạn từ ngày mai trở đi, đang bán, còn tồn, chưa có mức giảm. */
    public List<GoiY> goiY(LocalDate ngay)throws SQLException{
        if(ngay==null)throw new IllegalArgumentException("Ngày không hợp lệ.");
        try(var c=PhanQuyen.ketNoi(true)){
            int canhBao;
            try(var p=c.prepareStatement("SELECT CanhBao FROM dbo.FreshMartCaiDat WHERE Id=1")){
                p.setQueryTimeout(TIMEOUT);
                try(var r=p.executeQuery()){
                    if(!r.next())throw new SQLException("Chưa có cấu hình hạn dùng.");
                    canhBao=r.getInt(1);
                }
            }
            if(canhBao<1||canhBao>365)throw new SQLException("Ngưỡng cảnh báo không hợp lệ.");
            try(var p=c.prepareStatement("""
                SELECT TOP (5) s.MaSanPham,s.TenSanPham,u.TenDonViTinh,SUM(v.SoLuongTon),MIN(v.HanSuDung)
                FROM dbo.V_CanhBaoHanSuDung v JOIN dbo.SanPham s ON s.MaSanPham=v.MaSanPham
                JOIN dbo.DonViTinh u ON u.MaDonViTinh=s.MaDonViTinh
                WHERE s.TrangThai=1 AND v.SoLuongTon>0 AND v.HanSuDung>? AND v.HanSuDung<=?
                     AND v.PhanTramGiamGia=0
                     AND NOT EXISTS(
                         SELECT 1 FROM dbo.ChiTietKhuyenMai d JOIN dbo.KhuyenMai k ON k.MaKhuyenMai=d.MaKhuyenMai
                         WHERE d.MaSanPham=s.MaSanPham AND k.TrangThai=1 AND ? BETWEEN k.NgayBatDau AND k.NgayKetThuc)
                GROUP BY s.MaSanPham,s.TenSanPham,u.TenDonViTinh
                ORDER BY MIN(v.HanSuDung),s.MaSanPham
                """)){
                p.setQueryTimeout(TIMEOUT);
                p.setDate(1,java.sql.Date.valueOf(ngay));p.setDate(2,java.sql.Date.valueOf(ngay.plusDays(canhBao)));
                p.setDate(3,java.sql.Date.valueOf(ngay));
                try(var r=p.executeQuery()){
                    List<GoiY> ds=new ArrayList<>();
                    while(r.next())ds.add(new GoiY(r.getInt(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getDate(5).toLocalDate()));
                    return List.copyOf(ds);
                }
            }
        }
    }
}
