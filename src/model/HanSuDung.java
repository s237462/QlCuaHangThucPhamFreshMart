package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public record HanSuDung(
    int id,
    int maSP,
    String ten,
    String donVi,
    String maNSX,
    String nhaCungCap,
    LocalDate han,
    int ngay,
    BigDecimal ton,
    BigDecimal gia,
    BigDecimal giam,
    boolean dangBan,
    String danhMuc) {
  // Tương thích với các nơi sử dụng constructor cũ.
  public HanSuDung(
      int id,
      int maSP,
      String ten,
      String donVi,
      String maNSX,
      String nhaCungCap,
      LocalDate han,
      int ngay,
      BigDecimal ton,
      BigDecimal gia,
      BigDecimal giam,
      boolean dangBan) {
    this(id, maSP, ten, donVi, maNSX, nhaCungCap, han, ngay, ton, gia, giam, dangBan, "");
  }

  public String maLo() {
    return String.format("LH%03d", id);
  }

  public String maSanPham() {
    return String.format("SP%03d", maSP);
  }

  public String trangThai() {
    return service.CaiDatService.hienTai().han(ngay, true);
  }

  public boolean choGiam() {
    return dangBan
        && ngay >= 0
        && ngay <= service.CaiDatService.hienTai().canhBao()
        && ton.signum() > 0;
  }

  public BigDecimal giaSauGiam(BigDecimal muc) {
    return gia.multiply(BigDecimal.valueOf(100).subtract(muc))
        .movePointLeft(2)
        .setScale(2, RoundingMode.HALF_UP);
  }
}
