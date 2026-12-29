package model;

import java.awt.image.BufferedImage;
import java.math.*;
import java.time.*;
import java.util.*;

public class BanHang {
    public record Nguoi(int id, String ten) {
        public String toString() {
            return ten;
        }
    }

    public record Lo(int id, LocalDate han, BigDecimal ton, BigDecimal giam) {}

    public record SP(
            int id,
            String ten,
            String nhom,
            String dv,
            String vach,
            BigDecimal gia,
            String tep,
            List<Lo> ds) {
        public String ma() {
            return String.format("SP%03d", id);
        }

        public BigDecimal ton() {
            BigDecimal t = BigDecimal.ZERO;
            for (Lo l : ds) t = t.add(l.ton());
            return t;
        }

        public BigDecimal giam() {
            return ds.isEmpty() ? BigDecimal.ZERO : ds.get(0).giam();
        }

        public boolean canLe() {
            return Set.of(
                            "kg",
                            "g",
                            "gam",
                            "gram",
                            "l",
                            "lít",
                            "lit",
                            "ml",
                            "ký",
                            "kilogram",
                            "kí",
                            "tạ",
                            "yến")
                    .contains(dv.strip().toLowerCase(Locale.ROOT));
        }
    }

    public record DuLieu(
            Map<Integer, SP> sp, List<Nguoi> nv, List<Nguoi> kh, Map<Integer, BufferedImage> anh) {}

    public record Dong(
            int sp,
            String ten,
            String dv,
            int lo,
            LocalDate han,
            BigDecimal sl,
            BigDecimal gia,
            BigDecimal giam) {
        public BigDecimal goc() {
            return gia.multiply(sl).setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal tien() {
            return tinh(gia.multiply(sl), giam);
        }
    }

    public static BigDecimal tinh(BigDecimal gia, BigDecimal giam) {
        return gia.multiply(BigDecimal.valueOf(100).subtract(giam))
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal tong(List<Dong> ds, boolean goc) {
        BigDecimal t = BigDecimal.ZERO;
        for (Dong d : ds) t = t.add(goc ? d.goc() : d.tien());
        return t;
    }

    public record HoaDon(
            int id,
            LocalDateTime ngay,
            BigDecimal giamDiem,
            int diemNhan,
            int diemDoi,
            CaiDat cauHinh) {
        public HoaDon(int id, LocalDateTime ngay) {
            this(id, ngay, null, 0, 0, null);
        }
    }
}
