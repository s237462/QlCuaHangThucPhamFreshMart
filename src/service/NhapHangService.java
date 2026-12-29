package service;

import dao.NhapHangDAO;

import model.PhieuNhap.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class NhapHangService {
    private final NhapHangDAO dao = new NhapHangDAO();

    public DuLieu tai() throws SQLException {
        return dao.tai();
    }

    public List<Lo> chiTiet(int id) throws SQLException {
        return dao.chiTiet(id);
    }

    public void kiemTra(Lo x) {
        if (x == null || x.sanPham() == null || x.sanPham().ma() <= 0)
            throw new IllegalArgumentException("Chọn sản phẩm.");
        if (x.soLuong() == null
                || x.soLuong().signum() <= 0
                || x.soLuong().scale() > 3
                || x.soLuong().precision() - x.soLuong().scale() > 9)
            throw new IllegalArgumentException(
                    "Số lượng phải dương, tối đa 9 số nguyên và 3 số lẻ.");
        if (x.gia() == null
                || x.gia().signum() < 0
                || x.gia().scale() > 2
                || x.gia().precision() - x.gia().scale() > 16
                || x.thanhTien().precision() > 18)
            throw new IllegalArgumentException(
                    "Kiểm tra giá nhập và thành tiền. Giá tối đa 2 số lẻ.");
        if (x.maLo() == null || x.maLo().length() > 60)
            throw new IllegalArgumentException("Mã lô tối đa 60 ký tự.");
        if (x.han() == null || x.han().getYear() > 9999 || x.han().isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Lô phải còn hạn sử dụng.");
        if (x.sanXuat() != null
                && (x.sanXuat().getYear() < 1
                        || x.sanXuat().isAfter(LocalDate.now())
                        || x.sanXuat().isAfter(x.han())))
            throw new IllegalArgumentException("Ngày sản xuất không được ở tương lai.");
    }

    public int luu(Muc ncc, Muc nv, String note, List<Lo> ds) throws SQLException {
        if (!util.PhanQuyen.quanLy())
            throw new SecurityException("Chỉ quản lý được thực hiện thao tác này.");
        if (ncc == null
                || ncc.ma() <= 0
                || nv == null
                || nv.ma() <= 0
                || ds == null
                || ds.isEmpty())
            throw new IllegalArgumentException(
                    "Chọn nhà cung cấp, nhân viên và thêm ít nhất một lô.");
        if (note == null || note.length() > 255)
            throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        for (Lo x : ds) kiemTra(x);
        return dao.luu(ncc, nv, note, ds);
    }
}
