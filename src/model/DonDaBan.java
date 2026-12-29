package model;

import java.math.BigDecimal;
import java.util.List;
import model.BanHang.*;

public record DonDaBan(HoaDon hd, Nguoi nv, Nguoi kh, String pt, String trangThai,
                       BigDecimal giam, List<Dong> ds) {
    public String ma(){return String.format("HD%03d",hd.id());}
    public boolean daThu(){return "Đã thanh toán".equals(trangThai);}
    public BigDecimal tong(){return BanHang.tong(ds,false).subtract(giam);}
}
