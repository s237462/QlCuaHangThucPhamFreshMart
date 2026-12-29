package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoHang(int id, String maNSX, int phieu, String nhaCungCap,
                     LocalDate ngayNhap, LocalDate ngaySX, LocalDate han,
                     int soNgay, String trangThai, BigDecimal nhap,
                     BigDecimal ton, BigDecimal giaNhap) {
    public String ma() { return String.format("LH%03d", id); }
    public BigDecimal giaTri() { return ton.multiply(giaNhap); }
}
