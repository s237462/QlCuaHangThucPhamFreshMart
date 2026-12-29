package service;

import dao.BanHangDAO;

import model.BanHang;
import model.BanHang.*;

import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;

public class BanHangService {
    private final BanHangDAO dao = new BanHangDAO();

    public DuLieu tai() throws SQLException {
        DuLieu d = dao.tai();
        for (SP sp : d.sp().values()) {
            var pic = SanPhamService.docAnh(sp.ten(), sp.tep());
            if (pic != null) d.anh().put(sp.id(), pic);
        }
        return d;
    }

    public HoaDon luu(
            Map<Integer, BigDecimal> gio,
            List<Dong> ds,
            Nguoi nv,
            Nguoi kh,
            String cach,
            BigDecimal nhan)
            throws SQLException {
        return luu(gio, ds, nv, kh, cach, nhan, 0);
    }

    public HoaDon luu(
            Map<Integer, BigDecimal> gio,
            List<Dong> ds,
            Nguoi nv,
            Nguoi kh,
            String cach,
            BigDecimal nhan,
            int doi)
            throws SQLException {
        return luu(gio, ds, nv, kh, cach, nhan, doi, CaiDatService.capNhat());
    }

    public HoaDon luu(
            Map<Integer, BigDecimal> gio,
            List<Dong> ds,
            Nguoi nv,
            Nguoi kh,
            String cach,
            BigDecimal nhan,
            int doi,
            model.CaiDat cauHinh)
            throws SQLException {
        if (gio.isEmpty() || ds.isEmpty() || nv == null || kh == null)
            throw new IllegalArgumentException("Thiếu thông tin hóa đơn.");
        if (!List.of("Tiền mặt", "Chuyển khoản").contains(cach))
            throw new IllegalArgumentException("Sai phương thức.");
        BigDecimal thu = BanHang.tong(ds, false).subtract(cauHinh.giam(doi));
        if (thu.signum() < 0) throw new IllegalArgumentException("Đổi vượt giá trị đơn.");
        if (nhan.compareTo(thu) < 0) throw new IllegalArgumentException("Số tiền nhận chưa đủ.");
        return dao.ghi(gio, ds, nv, kh, cach, doi, cauHinh);
    }
}
