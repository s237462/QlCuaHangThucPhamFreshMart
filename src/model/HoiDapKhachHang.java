package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dữ liệu tối thiểu cho hỏi đáp nội bộ: mã KH và thống kê; không chứa tên, điện thoại, email, địa chỉ. */
public final class HoiDapKhachHang {
    private HoiDapKhachHang() {}
    public record QuyTac(boolean bat,int tienTich,int diemTich,int diemDoi,int tienDoi) {
        public QuyTac {
            if(tienTich<=0||diemTich<=0||diemDoi<=0||tienDoi<=0)
                throw new IllegalArgumentException("Cấu hình điểm không hợp lệ.");
        }
    }
    public record SoDu(int id,long diem,QuyTac quyTac) {}
    public record Tong(long tatCa,long moi) {}
    public record Hang(int id,long hoaDon,BigDecimal chiTieu) {}
    public record KhuyenMai(int id,String ten,BigDecimal muc,LocalDate den) {}
    public record GoiY(int id,String ten,String dv,BigDecimal ton,LocalDate han) {}
}
