package dao;

import java.math.RoundingMode;
import java.sql.*;
import java.util.*;
import model.PhieuHuy;
import model.PhieuHuy.*;

public class PhieuHuyDAO {
  public List<Nguoi> nhanVien() throws SQLException {
    List<Nguoi> ds = new ArrayList<>();
    String sql = "SELECT MaNhanVien,HoTen FROM dbo.NhanVien WHERE TrangThai=1 ORDER BY HoTen";
    try (Connection c = util.PhanQuyen.ketNoi(true);
        Statement s = c.createStatement();
        ResultSet r = s.executeQuery(sql)) {
      while (r.next()) ds.add(new Nguoi(r.getInt(1), r.getString(2)));
    }
    return ds;
  }

  public List<PhieuHuy> lichSu() throws SQLException {
    String sql =
        "SELECT p.MaPhieuHuy,p.NgayHuy,n.HoTen,p.LyDo,d.MaLoHang,s.TenSanPham,"
            + "u.TenDonViTinh,d.SoLuong,c.GiaNhap FROM dbo.PhieuHuy p "
            + "JOIN dbo.NhanVien n ON p.MaNhanVien=n.MaNhanVien "
            + "JOIN dbo.ChiTietPhieuHuy d ON p.MaPhieuHuy=d.MaPhieuHuy "
            + "JOIN dbo.LoHang l ON d.MaLoHang=l.MaLoHang "
            + "JOIN dbo.ChiTietPhieuNhap c ON l.MaChiTietNhap=c.MaChiTietNhap "
            + "JOIN dbo.SanPham s ON c.MaSanPham=s.MaSanPham "
            + "JOIN dbo.DonViTinh u ON s.MaDonViTinh=u.MaDonViTinh "
            + "ORDER BY p.MaPhieuHuy DESC,d.MaLoHang";
    List<PhieuHuy> ds = new ArrayList<>();
    try (Connection c = util.PhanQuyen.ketNoi(true);
        Statement s = c.createStatement();
        ResultSet r = s.executeQuery(sql)) {
      PhieuHuy p = null;
      while (r.next()) {
        if (p == null || p.id() != r.getInt(1)) {
          p =
              new PhieuHuy(
                  r.getInt(1),
                  r.getTimestamp(2).toLocalDateTime(),
                  r.getString(3),
                  r.getString(4),
                  new ArrayList<>());
          ds.add(p);
        }
        p.ds()
            .add(
                new Dong(
                    r.getInt(5),
                    r.getString(6),
                    r.getString(7),
                    r.getBigDecimal(8),
                    r.getBigDecimal(9)));
      }
    }
    return ds;
  }

  // Khóa lô trước, sau đó đọc lại tồn trong cùng giao dịch.
  private void kiemTra(Connection c, Dong d) throws SQLException {
    String sql = "SELECT MaLoHang FROM dbo.LoHang WITH (UPDLOCK,HOLDLOCK) WHERE MaLoHang=?";
    if (!c.getMetaData().getDatabaseProductName().equals("Microsoft SQL Server"))
      sql = "SELECT MaLoHang FROM dbo.LoHang WHERE MaLoHang=? FOR UPDATE";
    try (PreparedStatement s = c.prepareStatement(sql)) {
      s.setInt(1, d.id());
      try (ResultSet r = s.executeQuery()) {
        if (!r.next()) throw new SQLException("Không tìm thấy " + d.ma());
      }
    }
    String ton =
        "SELECT v.SoLuongTon,c.GiaNhap FROM dbo.V_CanhBaoHanSuDung v "
            + "JOIN dbo.LoHang l ON v.MaLoHang=l.MaLoHang "
            + "JOIN dbo.ChiTietPhieuNhap c ON l.MaChiTietNhap=c.MaChiTietNhap WHERE v.MaLoHang=?";
    try (PreparedStatement s = c.prepareStatement(ton)) {
      s.setInt(1, d.id());
      try (ResultSet r = s.executeQuery()) {
        if (!r.next()
            || r.getBigDecimal(1).compareTo(d.sl()) < 0
            || r.getBigDecimal(2).compareTo(d.gia()) != 0)
          throw new SQLException(d.ma() + " không đủ tồn hoặc giá nhập đã đổi. Hãy làm mới.");
      }
    }
  }

  public static void kiemTraDong(Dong d) {
    if (d == null
        || d.id() <= 0
        || d.sl() == null
        || d.sl().signum() <= 0
        || d.sl().scale() > 3
        || d.sl().precision() - d.sl().scale() > 9
        || d.gia() == null
        || d.gia().signum() < 0
        || d.tien().setScale(2, RoundingMode.HALF_UP).precision() > 18)
      throw new IllegalArgumentException("Số lượng hoặc giá trị thiệt hại của lô không hợp lệ.");
  }

  public int luu(Nguoi nv, String lyDo, List<Dong> ds) throws SQLException {
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được lập phiếu hủy.");
    if (nv == null
        || nv.id() <= 0
        || lyDo == null
        || lyDo.isBlank()
        || lyDo.strip().length() > 255
        || ds == null
        || ds.isEmpty())
      throw new IllegalArgumentException(
          "Chọn người lập, thêm lô và nhập lý do từ 1 đến 255 ký tự.");
    List<Dong> sorted = new ArrayList<>(ds);
    Set<Integer> ids = new HashSet<>();
    for (Dong d : sorted) {
      kiemTraDong(d);
      if (!ids.add(d.id())) throw new IllegalArgumentException("Trùng mã lô.");
    }
    sorted.sort(Comparator.comparingInt(Dong::id));
    lyDo = lyDo.strip();
    String sql =
        "INSERT INTO dbo.PhieuHuy(MaNhanVien,LyDo) SELECT MaNhanVien,? FROM dbo.NhanVien "
            + "WHERE MaNhanVien=? AND TrangThai=1";
    String ct = "INSERT INTO dbo.ChiTietPhieuHuy(MaPhieuHuy,MaLoHang,SoLuong) VALUES(?,?,?)";
    try (Connection c = util.PhanQuyen.ketNoi(true)) {
      c.setAutoCommit(false);
      try {
        for (Dong d : sorted) kiemTra(c, d);
        int id;
        try (PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
          s.setNString(1, lyDo);
          s.setInt(2, nv.id());
          if (s.executeUpdate() != 1) throw new SQLException("Nhân viên không còn hoạt động.");
          try (ResultSet r = s.getGeneratedKeys()) {
            if (!r.next()) throw new SQLException("Thiếu mã phiếu hủy.");
            id = r.getInt(1);
          }
        }
        try (PreparedStatement s = c.prepareStatement(ct)) {
          for (Dong d : sorted) {
            s.setInt(1, id);
            s.setInt(2, d.id());
            s.setBigDecimal(3, d.sl());
            if (s.executeUpdate() != 1) throw new SQLException("Không lưu được " + d.ma());
          }
        }
        c.commit();
        return id;
      } catch (SQLException | RuntimeException e) {
        c.rollback();
        throw e;
      }
    }
  }
}
