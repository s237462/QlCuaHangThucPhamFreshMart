package model;

import java.math.BigDecimal;
import java.util.List;

public record TonKho(int id, String ten, String nhom, String donVi, String maVach,
                     BigDecimal ton, BigDecimal ban, BigDecimal toiThieu, boolean dangBan,
                     List<LoHang> cacLo) {
    public String ma() { return String.format("SP%03d", id); }

    public String trangThai() {
        if (ton.signum()<0 || ban.signum()<0) return "Kiểm tra tồn";
        if (ton.signum()==0) return "Hết hàng";
        if (!dangBan) return "Ngừng bán";
        if (ban.signum()==0) return "Không thể bán";
        if (ban.compareTo(toiThieu)<=0) return "Sắp hết hàng";
        return "Còn hàng";
    }

    public BigDecimal giaTri() {
        BigDecimal tong=BigDecimal.ZERO;
        for (LoHang lo:cacLo) tong=tong.add(lo.giaTri());
        return tong;
    }
}
