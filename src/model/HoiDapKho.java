package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu được phép xem trong nghiệp vụ bán hàng; tuyệt đối không có giá nhập, giá vốn hay PII. */
public final class HoiDapKho {
    private HoiDapKho() {}
    public record SanPham(int id,String ten,String danhMuc,String dv,String maVach,
                          BigDecimal giaBan,BigDecimal ton,BigDecimal banDuoc,
                          BigDecimal toiThieu,boolean dangBan) {}
    public record Lo(int id,int sp,LocalDate han,BigDecimal ton,BigDecimal giam) {}
    public record KhuyenMai(int id,String ten,int sp,BigDecimal giam,LocalDate tu,LocalDate den) {}
    public record DuLieu(LocalDate ngay,List<SanPham> sp,List<Lo> lo,List<KhuyenMai> km) {}
}
