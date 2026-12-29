package model;

import java.math.BigDecimal;
import java.util.List;

/** Chỉ chứa số liệu nghiệp vụ tổng hợp, không chứa thông tin cá nhân. */
public final class PhanTichAI {
    private PhanTichAI() {}

    public record NhaCungCap(int id, String ten, long soPhieu, BigDecimal giaTri) {}

    /** Dùng chung cho hàng hủy và dòng hàng được giảm giá.
     *  soChungTu là số chứng từ khác nhau, không cộng được giữa các sản phẩm. */
    public record MatHang(int id, String ten, String dv, BigDecimal sl,
                          long soChungTu, long soDong, BigDecimal giaTri) {}
    public record TongHop(long soChungTu, long soDong, BigDecimal giaTri, List<MatHang> hang) {
        public TongHop { hang = List.copyOf(hang); }
    }

    /** Số tiền theo sản phẩm ước tính từ việc phân bổ số liệu thực của từng hóa đơn. */
    public record LoiNhuan(int id, String ten, BigDecimal thu, BigDecimal von) {
        public BigDecimal lai() { return thu.subtract(von); }
    }
}
