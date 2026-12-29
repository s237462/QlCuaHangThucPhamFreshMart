package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Dữ liệu tổng hợp, không chứa thông tin khách hàng hoặc tài khoản. */
public final class DuBaoAI {
    private DuBaoAI() {}
    public record SanPham(int id, String ten, String dv, BigDecimal tonBan,
                         BigDecimal tonMin, boolean dangBan, LocalDate batDau,
                         Map<LocalDate, Double> ban) {}
    public record Lo(int id, int sp, LocalDate hetHan, BigDecimal ton,
                     BigDecimal giam) {}
    public record KinhDoanh(long hoaDon, BigDecimal doanhThu, BigDecimal laiGop) {}
    public record DuLieu(LocalDate ngay, List<SanPham> sp, List<Lo> lo, KinhDoanh kinhDoanh) {}
    public record DuBao(int id, String ten, String dv, int soNgay, int ngayCoBan,
                        String moHinh, Double mae, Double nhuCau, BigDecimal ton,
                        Double nhap, List<Double> tungNgay) {
        public boolean duDuLieu() { return nhuCau != null; }
    }
    public record RuiRo(int id, int sp, String ten, String dv, LocalDate hetHan,
                         long conNgay, BigDecimal ton, Double tonDuKien, String muc,
                         String deXuat) {}
    public record KetQua(LocalDate ngay, int ky, KinhDoanh kinhDoanh,
                         List<DuBao> duBao, List<RuiRo> ruiRo) {}
}
