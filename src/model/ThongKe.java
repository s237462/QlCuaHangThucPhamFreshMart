package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ThongKe(List<Ngay> ngay, List<Hang> hang, List<Huy> huy) {
    public record Ngay(LocalDate date, long so, BigDecimal thu, BigDecimal von) {
        public BigDecimal lai() {
            return thu.subtract(von);
        }
    }

    public record Hang(
            int id, String ten, String nhom, String dv, BigDecimal sl, BigDecimal tien) {}

    public record Huy(
            LocalDate date,
            int phieu,
            int sp,
            String ten,
            String nhom,
            int lo,
            BigDecimal sl,
            String dv,
            String lyDo,
            BigDecimal tien) {}
}
