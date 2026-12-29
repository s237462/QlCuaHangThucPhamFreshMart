package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Dữ liệu tổng hợp của trợ lý AI; không chứa thông tin cá nhân. */
public final class HoiDapKinhDoanh {
    private HoiDapKinhDoanh() {}

    public record Ky(LocalDate tu, LocalDate den, String ten) {
        public Ky {
            if (tu == null || den == null || tu.isAfter(den) ||
                    ChronoUnit.DAYS.between(tu, den) > 365)
                throw new IllegalArgumentException("Khoảng thời gian hợp lệ tối đa 366 ngày.");
        }
    }

    public record Tong(long daThanhToan, long daHuy, BigDecimal doanhThu,
                       BigDecimal giaVon, BigDecimal loiNhuanGop) {}

    public record MatHang(int id, String ten, String donVi, BigDecimal soLuong,
                          BigDecimal doanhSoDong) {}

    public record BaoCao(Ky ky, Tong tong, List<MatHang> matHang) {}
}
