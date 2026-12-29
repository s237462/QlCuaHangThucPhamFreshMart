package dao;


import model.PhieuNhap;
import model.PhieuNhap.*;
import java.sql.*;
import java.util.*;

public class NhapHangDAO {
    private List<Muc> doc(Connection c, String sql) throws SQLException {
        List<Muc> ds = new ArrayList<>();
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            while (r.next()) ds.add(new Muc(r.getInt(1), r.getString(2)));
        }
        return ds;
    }

    public DuLieu tai() throws SQLException {
        String sql = "SELECT p.MaPhieuNhap,p.NgayNhap,n.MaNhaCungCap,n.TenNhaCungCap,"
            + "v.MaNhanVien,v.HoTen,p.GhiChu,t.SoLo,t.Tong FROM dbo.PhieuNhap p "
            + "JOIN dbo.NhaCungCap n ON p.MaNhaCungCap=n.MaNhaCungCap "
            + "JOIN dbo.NhanVien v ON p.MaNhanVien=v.MaNhanVien "
            + "LEFT JOIN (SELECT MaPhieuNhap, COUNT(MaLoHang) SoLo, SUM(ThanhTien) Tong "
            + "FROM dbo.V_ChiTietPhieuNhap GROUP BY MaPhieuNhap) t ON p.MaPhieuNhap=t.MaPhieuNhap "
            + "ORDER BY p.NgayNhap DESC,p.MaPhieuNhap DESC";
        List<PhieuNhap> ds=new ArrayList<>();
        try (Connection c=util.PhanQuyen.ketNoi(true)) {
            try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
                while(r.next()) ds.add(new PhieuNhap(r.getInt(1),r.getTimestamp(2).toLocalDateTime(),
                    new Muc(r.getInt(3),r.getString(4)),new Muc(r.getInt(5),r.getString(6)),
                    Objects.toString(r.getString(7),""),r.getInt(8),
                    Objects.requireNonNullElse(r.getBigDecimal(9),java.math.BigDecimal.ZERO)));
            }
            return new DuLieu(ds,
                doc(c,"SELECT MaNhaCungCap,TenNhaCungCap FROM dbo.NhaCungCap WHERE TrangThai=1 ORDER BY 2"),
                doc(c,"SELECT MaNhanVien,HoTen FROM dbo.NhanVien WHERE TrangThai=1 ORDER BY 2"),
                doc(c,"SELECT p.MaSanPham,CONCAT(p.TenSanPham,' / ',u.TenDonViTinh) FROM dbo.SanPham p "
                    +"JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh WHERE p.TrangThai=1 ORDER BY 2"));
        }
    }

    public List<Lo> chiTiet(int id) throws SQLException {
        String sql="SELECT p.MaSanPham,CONCAT(p.TenSanPham,' / ',u.TenDonViTinh),d.SoLuong,d.GiaNhap,"
            +"l.MaLoNhaSanXuat,l.NgaySanXuat,l.HanSuDung FROM dbo.ChiTietPhieuNhap d "
            +"JOIN dbo.SanPham p ON d.MaSanPham=p.MaSanPham JOIN dbo.DonViTinh u ON p.MaDonViTinh=u.MaDonViTinh "
            +"LEFT JOIN dbo.LoHang l ON d.MaChiTietNhap=l.MaChiTietNhap WHERE d.MaPhieuNhap=? ORDER BY d.MaChiTietNhap";
        List<Lo> ds=new ArrayList<>();
        try(Connection c=util.PhanQuyen.ketNoi(true); PreparedStatement s=c.prepareStatement(sql)){
            s.setInt(1,id);
            try(ResultSet r=s.executeQuery()){
                while(r.next()) ds.add(new Lo(new Muc(r.getInt(1),r.getString(2)),r.getBigDecimal(3),
                    r.getBigDecimal(4),r.getString(5),r.getDate(6)==null?null:r.getDate(6).toLocalDate(),r.getDate(7)==null?null:r.getDate(7).toLocalDate()));
            }
        }
        return ds;
    }

    private int layMa(PreparedStatement s) throws SQLException {
        if(s.executeUpdate()!=1) throw new SQLException("Dữ liệu đã thay đổi hoặc ngừng hoạt động. Hãy tải lại.");
        try(ResultSet r=s.getGeneratedKeys()){
            if(r.next()) return r.getInt(1);
            throw new SQLException("Không lấy được mã vừa tạo.");
        }
    }

    // Lưu cả phiếu trong một giao dịch. View tồn kho tự tổng hợp từ các lô.
    public int luu(Muc ncc,Muc nv,String note,List<Lo> ds) throws SQLException {
        String phieu="INSERT INTO dbo.PhieuNhap(MaNhanVien,MaNhaCungCap,GhiChu) "
            +"SELECT v.MaNhanVien,n.MaNhaCungCap,? FROM dbo.NhanVien v CROSS JOIN dbo.NhaCungCap n "
            +"WHERE v.MaNhanVien=? AND n.MaNhaCungCap=? AND v.TrangThai=1 AND n.TrangThai=1";
        String dong="INSERT INTO dbo.ChiTietPhieuNhap(MaPhieuNhap,MaSanPham,SoLuong,GiaNhap) "
            +"SELECT ?,MaSanPham,?,? FROM dbo.SanPham WHERE MaSanPham=? AND TrangThai=1";
        String lo="INSERT INTO dbo.LoHang(MaChiTietNhap,MaLoNhaSanXuat,NgaySanXuat,HanSuDung) VALUES(?,?,?,?)";
        try(Connection c=util.PhanQuyen.ketNoi(true)){
            c.setAutoCommit(false);
            try(PreparedStatement p=c.prepareStatement(phieu,Statement.RETURN_GENERATED_KEYS);
                PreparedStatement d=c.prepareStatement(dong,Statement.RETURN_GENERATED_KEYS);
                PreparedStatement l=c.prepareStatement(lo)){
                p.setNString(1,note);
                p.setInt(2,nv.ma());
                p.setInt(3,ncc.ma());
                int id=layMa(p);
                for(Lo x:ds){
                    d.setInt(1,id);
                    d.setBigDecimal(2,x.soLuong());
                    d.setBigDecimal(3,x.gia());
                    d.setInt(4,x.sanPham().ma());
                    l.setInt(1,layMa(d));
                    l.setNString(2,x.maLo().isBlank()?null:x.maLo());
                    l.setDate(3,x.sanXuat()==null?null:java.sql.Date.valueOf(x.sanXuat()));
                    l.setDate(4,java.sql.Date.valueOf(x.han()));
                    if(l.executeUpdate()!=1) throw new SQLException("Không lưu được lô.");
                }
                c.commit();
                return id;
            } catch(SQLException | RuntimeException e){
                c.rollback();
                throw e;
            }
        }
    }
}
