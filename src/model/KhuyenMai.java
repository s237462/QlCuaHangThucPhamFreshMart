package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record KhuyenMai(
        int id,
        String ten,
        BigDecimal giam,
        LocalDate tu,
        LocalDate den,
        boolean bat,
        Set<Integer> sp
) {

    public KhuyenMai {
        sp = Set.copyOf(sp);
    }

    public String ma() {
        return String.format("KM%03d", id);
    }

    public String trangThai(LocalDate ngay) {

        if (!bat) {
            return "Tạm dừng";
        }

        if (ngay.isBefore(tu)) {
            return "Sắp diễn ra";
        }

        if (ngay.isAfter(den)) {
            return "Đã kết thúc";
        }

        return "Đang áp dụng";
    }

    public KhuyenMai daoTrangThai() {
        return new KhuyenMai(
                id,
                ten,
                giam,
                tu,
                den,
                !bat,
                sp
        );
    }
}