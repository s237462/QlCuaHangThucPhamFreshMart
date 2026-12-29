package service;

import dao.HanSuDungDAO;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import model.HanSuDung;

public class HanSuDungService {
  private final HanSuDungDAO dao = new HanSuDungDAO();

  public List<HanSuDung> tai() throws SQLException {
    return dao.tai();
  }

  private String key(String s) {
    return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "")
        .replace('đ', 'd');
  }

  public boolean khop(HanSuDung lo, String tu) {
    String s =
        lo.maLo()
            + " "
            + lo.maSanPham()
            + " "
            + lo.ten()
            + " "
            + Objects.toString(lo.maNSX(), "")
            + " "
            + lo.nhaCungCap();
    return key(s).contains(key(tu.trim()));
  }

  public BigDecimal docMuc(String s) {
    if (s == null) throw new IllegalArgumentException("Nhập mức giảm.");
    s = s.strip().replace(',', '.');
    if (!s.matches("[0-9]{1,3}([.][0-9]{1,2})?"))
      throw new IllegalArgumentException("Nhập phần trăm, ví dụ 15 hoặc 12,5.");
    BigDecimal muc = new BigDecimal(s);
    if (muc.signum() <= 0 || muc.compareTo(BigDecimal.valueOf(100)) > 0)
      throw new IllegalArgumentException("Mức giảm phải lớn hơn 0 và tối đa 100%.");
    return muc;
  }

  public void luu(HanSuDung lo, BigDecimal muc) throws SQLException {
    if (!util.PhanQuyen.quanLy())
      throw new SecurityException("Chỉ quản lý được thay đổi mức giảm.");
    if (lo == null || muc == null) throw new IllegalArgumentException("Chọn lô và nhập mức giảm.");
    if (muc.signum() != 0) {
      docMuc(muc.toPlainString());
      if (!lo.choGiam())
        throw new IllegalArgumentException(
            "Chỉ giảm giá lô đang bán nằm trong ngưỡng cảnh báo hiện tại.");
    }
    dao.doiGiamGia(lo, muc);
  }
}
