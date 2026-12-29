package model;

import java.math.BigDecimal;
import java.util.Objects;

/** Một phiên bản cấu hình dùng cho toàn bộ giao dịch bán hàng. */
public record CaiDat(
        long phienBan,
        String ten,
        String diaChi,
        String sdt,
        String email,
        byte[] logo,
        String tieuDe,
        int khoGiay,
        String camOn,
        boolean inSauBan,
        boolean hienDiem,
        boolean batDiem,
        int tienTich,
        int diemTich,
        int diemDoi,
        int tienDoi,
        int canhBao,
        int khanCap,
        BigDecimal tonMacDinh) {
    public CaiDat {
        logo = logo == null ? null : logo.clone();
        Objects.requireNonNull(tonMacDinh);
    }

    @Override
    public byte[] logo() {
        return logo == null ? null : logo.clone();
    }

    public static CaiDat macDinh() {
        return new CaiDat(
                0,
                "FreshMart",
                "",
                "",
                "",
                null,
                "PHIẾU THANH TOÁN",
                80,
                "Cảm ơn quý khách và hẹn gặp lại!",
                false,
                true,
                true,
                10000,
                1,
                100,
                10000,
                7,
                3,
                BigDecimal.valueOf(5));
    }

    public int tich(BigDecimal tien) {
        if (tien.signum() < 0) throw new IllegalArgumentException("Số tiền không hợp lệ.");
        return !batDiem
                ? 0
                : tien.divideToIntegralValue(BigDecimal.valueOf(tienTich))
                        .multiply(BigDecimal.valueOf(diemTich))
                        .intValueExact();
    }

    public BigDecimal giam(int diem) {
        if (diem == 0) return BigDecimal.ZERO;
        if (!batDiem || diem < 0 || diem % diemDoi != 0)
            throw new IllegalArgumentException(
                    "Chương trình điểm đã tắt hoặc số điểm đổi không hợp lệ.");
        return BigDecimal.valueOf(diem / (long) diemDoi).multiply(BigDecimal.valueOf(tienDoi));
    }

    public int toiDa(long du, BigDecimal gia) {
        if (!batDiem) return 0;
        long blocks = Math.max(0, Math.min(du / diemDoi, Integer.MAX_VALUE / diemDoi));
        return gia.max(BigDecimal.ZERO)
                        .divideToIntegralValue(BigDecimal.valueOf(tienDoi))
                        .min(BigDecimal.valueOf(blocks))
                        .intValue()
                * diemDoi;
    }

    public String han(int ngay, boolean homNay) {
        if (ngay < 0) return "Đã hết hạn";
        if (ngay == 0 && homNay) return "Hết hạn hôm nay";
        if (ngay <= khanCap) return "Cần xử lý";
        if (ngay <= canhBao) return "Sắp hết hạn";
        return "Còn hạn";
    }
}
