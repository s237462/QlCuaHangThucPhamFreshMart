package dao;

import model.BanHang.*;
import model.GioHang;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class BanHangDAO {
    private List<Nguoi> nguoi(Connection c, String sql) throws SQLException {
        List<Nguoi> ds = new ArrayList<>();
        try (Statement s = c.createStatement();
                ResultSet r = s.executeQuery(sql)) {
            while (r.next()) ds.add(new Nguoi(r.getInt(1), r.getString(2)));
        }
        return ds;
    }

    private Map<Integer, SP> sanPham(Connection c, Set<Integer> ids) throws SQLException {
        String sql =
                "SELECT"
                    + " p.MaSanPham,p.TenSanPham,m.TenDanhMuc,u.TenDonViTinh,p.MaVach,p.GiaBan,p.HinhAnh,v.MaLoHang,v.HanSuDung,v.SoLuongTon,CASE"
                    + " WHEN km.Muc>v.PhanTramGiamGia THEN km.Muc ELSE v.PhanTramGiamGia END FROM"
                    + " dbo.SanPham p JOIN dbo.DanhMuc m ON p.MaDanhMuc=m.MaDanhMuc JOIN"
                    + " dbo.DonViTinh u ON p.MaDonViTinh=u.MaDonViTinh LEFT JOIN"
                    + " dbo.V_CanhBaoHanSuDung v ON p.MaSanPham=v.MaSanPham AND v.SoNgayConLai>=0"
                    + " AND v.SoLuongTon>0 LEFT JOIN (SELECT d.MaSanPham,MAX(k.PhanTramGiam) Muc"
                    + " FROM dbo.ChiTietKhuyenMai d JOIN dbo.KhuyenMai k ON"
                    + " k.MaKhuyenMai=d.MaKhuyenMai WHERE k.TrangThai=1 AND CAST(CURRENT_TIMESTAMP"
                    + " AS date) BETWEEN k.NgayBatDau AND k.NgayKetThuc GROUP BY d.MaSanPham) km ON"
                    + " km.MaSanPham=p.MaSanPham WHERE p.TrangThai=1 ";
        if (ids != null)
            sql +=
                    "AND p.MaSanPham IN ("
                            + String.join(",", Collections.nCopies(ids.size(), "?"))
                            + ") ";
        sql += "ORDER BY p.MaSanPham,v.HanSuDung,v.MaLoHang";
        Map<Integer, SP> ds = new LinkedHashMap<>();
        try (PreparedStatement s = c.prepareStatement(sql)) {
            int i = 1;
            if (ids != null) for (int id : ids) s.setInt(i++, id);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    int id = r.getInt(1);
                    if (!ds.containsKey(id))
                        ds.put(
                                id,
                                new SP(
                                        id,
                                        r.getString(2),
                                        r.getString(3),
                                        r.getString(4),
                                        Objects.toString(r.getString(5), ""),
                                        r.getBigDecimal(6),
                                        r.getString(7),
                                        new ArrayList<>()));
                    int lo = r.getInt(8);
                    if (!r.wasNull())
                        ds.get(id)
                                .ds()
                                .add(
                                        new Lo(
                                                lo,
                                                r.getDate(9).toLocalDate(),
                                                r.getBigDecimal(10),
                                                r.getBigDecimal(11)));
                }
            }
        }
        return ds;
    }

    public DuLieu tai() throws SQLException {
        try (Connection c = util.PhanQuyen.ketNoi(false)) {
            var actor = util.Session.user();
            List<Nguoi> nv = List.of(new Nguoi(actor.nv(), actor.hoTen()));
            List<Nguoi> kh =
                    nguoi(
                            c,
                            "SELECT MaKhachHang,CONCAT(HoTen, N' • KH',MaKhachHang, N' •"
                                + " ',SoDienThoai) FROM dbo.KhachHang ORDER BY HoTen");
            kh.add(0, new Nguoi(0, "Khách lẻ"));
            return new DuLieu(sanPham(c, null), nv, kh, new HashMap<>());
        }
    }

    // Cùng thứ tự khóa với phiếu hủy. Đọc lại tồn sau khi lấy đủ khóa.
    private void khoa(Connection c, List<Dong> ds) throws SQLException {
        String sql = "SELECT MaLoHang FROM dbo.LoHang WITH (UPDLOCK,HOLDLOCK) WHERE MaLoHang=?";
        if ("H2".equals(c.getMetaData().getDatabaseProductName()))
            sql = "SELECT MaLoHang FROM dbo.LoHang WHERE MaLoHang=? FOR UPDATE";
        Set<Integer> ids = new TreeSet<>();
        for (Dong d : ds) ids.add(d.lo());
        try (PreparedStatement s = c.prepareStatement(sql)) {
            for (int id : ids) {
                s.setInt(1, id);
                try (ResultSet r = s.executeQuery()) {
                    if (!r.next()) throw new SQLException("Lô hàng đã thay đổi.");
                }
            }
        }
    }

    public HoaDon ghi(
            Map<Integer, BigDecimal> gio,
            List<Dong> daXem,
            Nguoi nv,
            Nguoi kh,
            String cach,
            int doi)
            throws SQLException {
        return ghi(gio, daXem, nv, kh, cach, doi, service.CaiDatService.capNhat());
    }

    public HoaDon ghi(
            Map<Integer, BigDecimal> gio,
            List<Dong> daXem,
            Nguoi nv,
            Nguoi kh,
            String cach,
            int doi,
            model.CaiDat daXemCauHinh)
            throws SQLException {
        BigDecimal giamDaXem = daXemCauHinh.giam(doi);
        if (kh.id() == 0 && doi > 0) throw new SQLException("Khách lẻ không thể đổi điểm.");
        String hd =
                "INSERT INTO"
                    + " dbo.HoaDon(MaNhanVien,MaKhachHang,PhuongThucThanhToan,GiamGia,DiemDuKien)"
                    + " SELECT MaNhanVien,?,?,?,? FROM dbo.NhanVien WHERE MaNhanVien=? AND"
                    + " TrangThai=1";
        String ct =
                "INSERT INTO dbo.ChiTietHoaDon(MaHoaDon,MaLoHang,SoLuong,DonGia,PhanTramGiamGia)"
                    + " VALUES(?,?,?,?,?)";
        try (Connection c = util.PhanQuyen.ketNoi(false)) {
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            c.setAutoCommit(false);
            try {
                var cauHinh = CaiDatDAO.doc(c);
                BigDecimal giam = cauHinh.giam(doi);
                if (cauHinh.phienBan() != daXemCauHinh.phienBan() || giam.compareTo(giamDaXem) != 0)
                    throw new SQLException("Cài đặt đã thay đổi. Hãy kiểm tra lại đơn.");
                if (nv.id() != util.Session.user().nv())
                    throw new SecurityException("Thu ngân không khớp phiên đăng nhập.");
                if (kh.id() != 0) {
                    DiemDAO.khoa(c, kh.id());
                    if (doi > 0 && DiemDAO.soDu(c, kh.id()) < doi)
                        throw new SQLException("Không đủ điểm. Kiểm tra lại số dư.");
                }
                khoa(c, daXem);
                List<Dong> moi = GioHang.tinh(sanPham(c, gio.keySet()), gio);
                if (!moi.equals(daXem))
                    throw new SQLException(
                            "Lô, giá hoặc mức giảm đã thay đổi. Tải lại và kiểm tra trước khi thu"
                                + " tiền.");
                BigDecimal thu = model.BanHang.tong(moi, false).subtract(giam);
                if (thu.signum() < 0) throw new SQLException("Số điểm đổi vượt giá trị đơn.");
                int diemNhan = kh.id() == 0 ? 0 : cauHinh.tich(thu);
                int id;
                try (PreparedStatement s =
                        c.prepareStatement(hd, Statement.RETURN_GENERATED_KEYS)) {
                    if (kh.id() == 0) s.setNull(1, Types.INTEGER);
                    else s.setInt(1, kh.id());
                    s.setNString(2, cach);
                    s.setBigDecimal(3, giam);
                    s.setInt(4, diemNhan);
                    s.setInt(5, nv.id());
                    if (s.executeUpdate() != 1)
                        throw new SQLException("Nhân viên không còn hoạt động.");
                    try (ResultSet r = s.getGeneratedKeys()) {
                        if (!r.next()) throw new SQLException("Thiếu mã hóa đơn.");
                        id = r.getInt(1);
                    }
                }
                try (PreparedStatement s = c.prepareStatement(ct)) {
                    for (Dong d : moi) {
                        s.setInt(1, id);
                        s.setInt(2, d.lo());
                        s.setBigDecimal(3, d.sl());
                        s.setBigDecimal(4, d.gia());
                        s.setBigDecimal(5, d.giam());
                        if (s.executeUpdate() != 1) throw new SQLException("Chưa lưu đủ hóa đơn.");
                    }
                }
                if (kh.id() != 0) {
                    DiemDAO.ghi(c, id, -doi);
                    DiemDAO.ghi(c, id, diemNhan);
                }
                HoaDon kq;
                try (PreparedStatement s =
                        c.prepareStatement("SELECT NgayLap FROM dbo.HoaDon WHERE MaHoaDon=?")) {
                    s.setInt(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) throw new SQLException("Không đọc được ngày lập.");
                        kq =
                                new HoaDon(
                                        id,
                                        r.getTimestamp(1).toLocalDateTime(),
                                        giam,
                                        diemNhan,
                                        doi,
                                        cauHinh);
                    }
                }
                TaiKhoanDAO.log(c, util.Session.user().id(), "Lập hóa đơn", "HD" + id);
                c.commit();
                return kq;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
