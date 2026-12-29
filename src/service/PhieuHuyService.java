package service;

import dao.PhieuHuyDAO;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;
import model.*;
import model.PhieuHuy.*;

public class PhieuHuyService {
  private final PhieuHuyDAO dao = new PhieuHuyDAO();

  public record DuLieu(List<TonKho> kho, List<Nguoi> nguoi, List<PhieuHuy> phieu) {}

  public DuLieu tai() throws SQLException {
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được xem phiếu hủy.");
    return new DuLieu(new KhoHangService().tai(), dao.nhanVien(), dao.lichSu());
  }

  public Dong taoDong(TonKho sp, LoHang lo, String text) {
    if (sp == null
        || lo == null
        || text == null
        || sp.cacLo().stream().noneMatch(l -> l.id() == lo.id()))
      throw new IllegalArgumentException("Chọn đúng lô thực phẩm.");
    String s = text.trim().replace(',', '.');
    if (!s.matches("[0-9]{1,9}([.][0-9]{1,3})?"))
      throw new IllegalArgumentException("Nhập số lượng, ví dụ 2 hoặc 0,5. Tối đa 3 chữ số lẻ.");
    BigDecimal sl = new BigDecimal(s);
    if (sl.signum() <= 0 || sl.compareTo(lo.ton()) > 0)
      throw new IllegalArgumentException("Số lượng phải lớn hơn 0 và không vượt tồn lô.");
    Dong d = new Dong(lo.id(), sp.ten(), sp.donVi(), sl, lo.giaNhap());
    PhieuHuyDAO.kiemTraDong(d);
    return d;
  }

  public int luu(Nguoi nv, String lyDo, List<Dong> ds) throws SQLException {
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được lập phiếu hủy.");
    return dao.luu(nv, lyDo, ds);
  }
}
