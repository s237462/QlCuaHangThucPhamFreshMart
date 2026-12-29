package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Dữ liệu nghiệp vụ chỉ đọc dành cho quản lý; không lấy thông tin cá nhân của khách hàng. */
public final class HoiDapNghiepVu {
    private HoiDapNghiepVu() {}

    public record MatHang(int id, String ten, String donVi, BigDecimal soLuong,
                          BigDecimal thanhTien) {}

    public record ChungTu(int id, LocalDateTime ngay, String trangThai,
                          String phuongThuc, String nhaCungCap, BigDecimal tong,
                          long soMatHang, List<MatHang> matHang) {
        public ChungTu { matHang = List.copyOf(matHang); }
    }

    public record ThanhToan(String phuongThuc, long soHoaDon, BigDecimal tong) {}
    public record NhapTong(long soPhieu, long soLo, BigDecimal tongTien) {}
    public record XepHang(int id, String ten, long soPhieu, BigDecimal tongTien) {}
    public record NhanSu(long tong, long dangLam, long ngungLam) {}
}
