package dao;

import model.HoiDapKinhDoanh.Ky;
import model.PhanTichAI.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Truy vấn chỉ đọc trên schema hiện có. Không thực thi SQL sinh từ câu hỏi/LLM. */
public class PhanTichAIDAO {
    private static PreparedStatement query(Connection c, String sql) throws SQLException {
        PreparedStatement p=c.prepareStatement(sql);
        try {p.setQueryTimeout(25);return p;}
        catch(SQLException e){p.close();throw e;}
    }

    private static void ky(PreparedStatement p, Ky k) throws SQLException {
        p.setTimestamp(1,Timestamp.valueOf(k.tu().atStartOfDay()));
        p.setTimestamp(2,Timestamp.valueOf(k.den().plusDays(1).atStartOfDay()));
    }

    public LocalDate ngayHienTai() throws SQLException {
        try(var c=util.PhanQuyen.ketNoi(true);
            var p=query(c,"SELECT CAST(GETDATE() AS date)");var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Không đọc được ngày hiện tại trên SQL Server.");
            return r.getDate(1).toLocalDate();
        }
    }

    public List<NhaCungCap> nhaCungCap(Ky k,Integer id,boolean theoSoPhieu) throws SQLException {
        // Tổng một phiếu trước khi nhóm NCC, tránh đếm lặp phiếu nhiều lô.
        String sql="""
            WITH Phieu AS (
                SELECT p.MaPhieuNhap,p.MaNhaCungCap
                FROM dbo.PhieuNhap p WHERE p.NgayNhap>=? AND p.NgayNhap<?
            ), TienPhieu AS (
                SELECT d.MaPhieuNhap,SUM(d.ThanhTien) Tien
                FROM dbo.V_ChiTietPhieuNhap d JOIN Phieu p ON p.MaPhieuNhap=d.MaPhieuNhap
                GROUP BY d.MaPhieuNhap
            ), Nhap AS (
                SELECT p.MaNhaCungCap,COUNT_BIG(*) SoPhieu,COALESCE(SUM(t.Tien),0) Tien
                FROM Phieu p LEFT JOIN TienPhieu t ON t.MaPhieuNhap=p.MaPhieuNhap
                GROUP BY p.MaNhaCungCap
            )
            SELECT TOP (10) n.MaNhaCungCap,n.TenNhaCungCap,
                   COALESCE(a.SoPhieu,0),COALESCE(a.Tien,0)
            FROM dbo.NhaCungCap n LEFT JOIN Nhap a ON n.MaNhaCungCap=a.MaNhaCungCap
            """+(id==null?" WHERE a.MaNhaCungCap IS NOT NULL ":" WHERE n.MaNhaCungCap=? ")
                +(theoSoPhieu?" ORDER BY 3 DESC,4 DESC,1":" ORDER BY 4 DESC,3 DESC,1");
        var ds=new ArrayList<NhaCungCap>();
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)){
            ky(p,k);if(id!=null)p.setInt(3,id);
            try(var r=p.executeQuery()){
                while(r.next())ds.add(new NhaCungCap(r.getInt(1),r.getString(2),r.getLong(3),r.getBigDecimal(4)));
            }
        }
        return List.copyOf(ds);
    }

    // Một kết quả tổng và tối đa 10 sản phẩm. Lấy tổng DISTINCT trên toàn bộ chứng từ,
    // không cộng số phiếu ở từng SP vì một phiếu có thể chứa nhiều SP.
    private static TongHop tongHop(Connection c, Ky k, String sql) throws SQLException {
        var ds=new ArrayList<MatHang>();
        long chungTu=-1,soDong=0; BigDecimal giaTri=BigDecimal.ZERO;
        try(var p=query(c,sql)){
            ky(p,k);
            try(var r=p.executeQuery()){
                while(r.next()){
                    if(r.getInt(1)==1){
                        chungTu=r.getLong(6);soDong=r.getLong(7);giaTri=r.getBigDecimal(8);
                    } else ds.add(new MatHang(r.getInt(2),r.getString(3),r.getString(4),
                        r.getBigDecimal(5),r.getLong(6),r.getLong(7),r.getBigDecimal(8)));
                }
            }
        }
        if(chungTu<0)throw new SQLException("Không đọc được dòng tổng hợp.");
        return new TongHop(chungTu,soDong,giaTri,ds);
    }

    public TongHop hangHuy(Ky k) throws SQLException {
        String sql="""
            SELECT TOP (11) GROUPING(h.MaSanPham),h.MaSanPham,p.TenSanPham,u.TenDonViTinh,
                   CASE WHEN GROUPING(h.MaSanPham)=1 THEN NULL ELSE SUM(h.SoLuong) END,
                   COUNT_BIG(DISTINCT h.MaPhieuHuy),COUNT_BIG(*),COALESCE(SUM(h.ThietHai),0)
            FROM dbo.V_ThongKeHuyHang h
            JOIN dbo.SanPham p ON p.MaSanPham=h.MaSanPham
            JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
            WHERE h.NgayHuy>=? AND h.NgayHuy<?
            GROUP BY GROUPING SETS ((),(h.MaSanPham,p.TenSanPham,u.TenDonViTinh))
            ORDER BY 1 DESC,8 DESC,2
            """;
        try(var c=util.PhanQuyen.ketNoi(true)){return tongHop(c,k,sql);}
    }

    public TongHop giamGia(Ky k,boolean theoSoHoaDon) throws SQLException {
        // Chi tiết bán chỉ lưu % giảm. Không gán ngược cho MaKhuyenMai vì
        // cùng một mức giảm có thể do hạn sử dụng hoặc nhiều chương trình chồng nhau.
        String sql="""
            WITH Dong AS (
                SELECT h.MaHoaDon,p.MaSanPham,p.TenSanPham,u.TenDonViTinh,d.SoLuong,
                    CAST(ROUND(d.SoLuong*d.DonGia,2) AS decimal(28,2)) -
                    CAST(ROUND(d.SoLuong*d.DonGia*(100-d.PhanTramGiamGia)/100.0,2) AS decimal(28,2)) Tien
                FROM dbo.HoaDon h JOIN dbo.ChiTietHoaDon d ON h.MaHoaDon=d.MaHoaDon
                JOIN dbo.LoHang l ON l.MaLoHang=d.MaLoHang
                JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
                JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
                JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
                WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
                  AND d.PhanTramGiamGia>0
            )
            SELECT TOP (11) GROUPING(MaSanPham),MaSanPham,TenSanPham,TenDonViTinh,
                   CASE WHEN GROUPING(MaSanPham)=1 THEN NULL ELSE SUM(SoLuong) END,
                   COUNT_BIG(DISTINCT MaHoaDon),COUNT_BIG(*),COALESCE(SUM(Tien),0)
            FROM Dong
            GROUP BY GROUPING SETS ((),(MaSanPham,TenSanPham,TenDonViTinh))
            """+(theoSoHoaDon?" ORDER BY 1 DESC,6 DESC,8 DESC,2":" ORDER BY 1 DESC,8 DESC,2");
        try(var c=util.PhanQuyen.ketNoi(true)){return tongHop(c,k,sql);}
    }

    // Gom trọng số theo SP trong MỖI hóa đơn trước khi phân bổ tiền thực từ V_LoiNhuan.
    // Đọc theo mã HD, chỉ giữ một hóa đơn tại một thời điểm; giữ kết quả theo mã SP.
    public List<LoiNhuan> loiNhuan(Ky k) throws SQLException {
        String sql="""
            SELECT h.MaHoaDon,p.MaSanPham,p.TenSanPham,v.ThanhToan,v.GiaVon,
                   SUM(CAST(ROUND(d.SoLuong*d.DonGia*(100-d.PhanTramGiamGia)/100.0,2) AS decimal(28,2))),
                   SUM(CAST(d.SoLuong*c.GiaNhap AS decimal(28,6)))
            FROM dbo.HoaDon h JOIN dbo.V_LoiNhuan v ON v.MaHoaDon=h.MaHoaDon
            JOIN dbo.ChiTietHoaDon d ON d.MaHoaDon=h.MaHoaDon
            JOIN dbo.LoHang l ON l.MaLoHang=d.MaLoHang
            JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
            JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
            WHERE h.TrangThai=N'Đã thanh toán' AND h.NgayLap>=? AND h.NgayLap<?
            GROUP BY h.MaHoaDon,p.MaSanPham,p.TenSanPham,v.ThanhToan,v.GiaVon
            ORDER BY h.MaHoaDon,p.MaSanPham
            """;
        Map<Integer,LoiNhuan> tong=new HashMap<>();
        List<TrongSo> hoaDon=new ArrayList<>();
        Integer hd=null; BigDecimal thu=null,von=null;
        try(var c=util.PhanQuyen.ketNoi(true);var p=query(c,sql)){
            ky(p,k);
            try(var r=p.executeQuery()){
                while(r.next()){
                    int ma=r.getInt(1);
                    if(hd==null||hd!=ma){
                        if(hd!=null){phanBoHoaDon(hoaDon,thu,von,tong);hoaDon.clear();}
                        hd=ma;thu=r.getBigDecimal(4);von=r.getBigDecimal(5);
                    }
                    hoaDon.add(new TrongSo(r.getInt(2),r.getString(3),r.getBigDecimal(6),r.getBigDecimal(7)));
                }
            }
        }
        if(hd!=null)phanBoHoaDon(hoaDon,thu,von,tong);
        return tong.values().stream().sorted(Comparator.comparing(LoiNhuan::lai).reversed().thenComparingInt(LoiNhuan::id)).toList();
    }

    // Package-private để kiểm thử độc lập, không dùng SQL Server.
    record TrongSo(int id,String ten,BigDecimal thu,BigDecimal von) {}

    static void phanBoHoaDon(List<TrongSo> ds,BigDecimal thu,BigDecimal von,Map<Integer,LoiNhuan> tong)throws SQLException{
        var a=phanBo(thu,ds.stream().map(TrongSo::thu).toList());
        var b=phanBo(von,ds.stream().map(TrongSo::von).toList());
        for(int i=0;i<ds.size();i++){
            var x=ds.get(i);
            var z=new LoiNhuan(x.id(),x.ten(),a.get(i),b.get(i));
            tong.merge(x.id(),z,(old,n)->new LoiNhuan(n.id(),n.ten(),old.thu().add(n.thu()),old.von().add(n.von())));
        }
    }

    /** Phân bổ tỷ lệ theo trọng số không âm.
     *  Làm tròn lũy kế đảm bảo tổng các SP bằng tổng hóa đơn (2 chữ số thập phân).
     *  Khi không đủ trọng số, báo lỗi dữ liệu thay vì chia tùy ý. */
    static List<BigDecimal> phanBo(BigDecimal tong,List<BigDecimal> trongSo)throws SQLException{
        if(tong==null||tong.signum()<0||trongSo.isEmpty()||trongSo.stream().anyMatch(x->x==null||x.signum()<0))
            throw new SQLException("Dữ liệu hóa đơn không hợp lệ để phân bổ lợi nhuận.");
        BigDecimal sum=trongSo.stream().reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal total=tong.setScale(2,RoundingMode.HALF_UP);
        if(sum.signum()==0){
            if(total.signum()!=0)throw new SQLException("Thiếu trọng số để phân bổ số tiền hóa đơn.");
            return Collections.nCopies(trongSo.size(),BigDecimal.ZERO.setScale(2));
        }
        BigDecimal cumulative=BigDecimal.ZERO,last=BigDecimal.ZERO;
        var ds=new ArrayList<BigDecimal>();
        for(var w:trongSo){
            cumulative=cumulative.add(w);
            BigDecimal next=total.multiply(cumulative).divide(sum,2,RoundingMode.HALF_UP);
            ds.add(next.subtract(last));last=next;
        }
        return ds;
    }
}
