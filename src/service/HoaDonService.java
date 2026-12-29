package service;

import dao.HoaDonDAO;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import model.BanHang;
import model.DonDaBan;

public class HoaDonService {
  public static void kiemTra(LocalDate tu, LocalDate den) {
    if (tu == null || den == null)
      throw new IllegalArgumentException("Nhập đầy đủ ngày bắt đầu và ngày kết thúc.");
    if (tu.isAfter(den))
      throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
    if (tu.getYear() < 1 || den.isAfter(LocalDate.of(9999, 12, 30)))
      throw new IllegalArgumentException("Ngày nằm ngoài phạm vi hỗ trợ.");
  }

  public List<DonDaBan> tai(LocalDate tu, LocalDate den) throws SQLException {
    kiemTra(tu, den);
    return new HoaDonDAO().doc(tu, den);
  }

  // Một dòng cho mỗi hóa đơn; không tính đơn hủy vào số tiền thực thu.
  public void xuat(File file, List<DonDaBan> ds) throws IOException, SQLException {
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được xuất Excel.");
    if (file == null || ds == null || ds.isEmpty())
      throw new IllegalArgumentException("Không có hóa đơn để xuất.");
    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    List<Object[]> rows = new ArrayList<>();
    for (DonDaBan d : ds) {
      BigDecimal goc = BanHang.tong(d.ds(), true), net = BanHang.tong(d.ds(), false);
      rows.add(
          new Object[] {
            d.ma(),
            fmt.format(d.hd().ngay()),
            d.kh().ten(),
            d.nv().ten(),
            d.pt(),
            goc,
            goc.subtract(net),
            d.giam(),
            d.tong(),
            d.trangThai(),
            d.daThu() ? d.tong() : BigDecimal.ZERO
          });
    }
    new KhoHangService()
        .xuat(
            file,
            "Hóa đơn",
            new String[] {
              "Mã hóa đơn",
              "Ngày lập",
              "Khách hàng",
              "Thu ngân",
              "Phương thức",
              "Tạm tính",
              "Giảm sản phẩm",
              "Giảm hóa đơn",
              "Tổng tiền",
              "Trạng thái",
              "Thực thu"
            },
            rows);
  }
}
