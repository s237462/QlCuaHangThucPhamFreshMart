package model;

import java.math.BigDecimal;

public record ChiTietKhuyenMai(int id, String ten, String dv, BigDecimal gia, boolean bat) {
    public String ma() {
        return String.format("SP%03d", id);
    }

    public BigDecimal sauGiam(BigDecimal pct) {
        return BanHang.tinh(gia, pct);
    }
}
