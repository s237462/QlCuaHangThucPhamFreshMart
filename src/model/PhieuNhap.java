package model;

import java.math.*;
import java.time.*;
import java.util.List;

public record PhieuNhap(int ma, LocalDateTime ngay, Muc nhaCungCap, Muc nhanVien,
                        String ghiChu, int soLo, BigDecimal tong) {
    public String maPhieu() { return String.format("PN%03d", ma); }

    public record Muc(int ma, String ten) {
        public String toString() { return ten + "  (#" + ma + ")"; }
    }

    public record Lo(Muc sanPham, BigDecimal soLuong, BigDecimal gia,
                     String maLo, LocalDate sanXuat, LocalDate han) {
        public BigDecimal thanhTien() {
            return soLuong.multiply(gia).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public record DuLieu(List<PhieuNhap> phieu, List<Muc> nhaCungCap,
                        List<Muc> nhanVien, List<Muc> sanPham) {}
}
