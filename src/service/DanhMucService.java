package service;

import dao.DanhMucDAO;
import model.DanhMuc;
import java.sql.SQLException;
import java.util.ArrayList;

public class DanhMucService {
    private final DanhMucDAO dao = new DanhMucDAO();

    public ArrayList<DanhMuc> layDanhSach() throws SQLException {
        return dao.layDanhSach();
    }

    // Mã bằng 0 là danh mục mới. SQL Server tự sinh mã khi thêm.
    public void luu(DanhMuc dm) throws SQLException {
        String ten = dm.getTenDanhMuc();
        if (ten == null || ten.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên danh mục.");
        }
        ten = ten.strip();
        if (ten.length() > 100) {
            throw new IllegalArgumentException("Tên danh mục tối đa 100 ký tự.");
        }
        String moTa = dm.getMoTa();
        if (moTa != null && moTa.length() > 255) {
            throw new IllegalArgumentException("Mô tả tối đa 255 ký tự.");
        }
        if (dao.trungTen(ten, dm.getMaDanhMuc())) {
            throw new IllegalArgumentException("Tên danh mục đã tồn tại.");
        }
        dm.setTenDanhMuc(ten);
        if (dm.getMaDanhMuc() == 0) {
            dm.setTrangThai(true);
            dao.them(dm);
        } else {
            dao.capNhat(dm);
        }
    }

    public void doiTrangThai(DanhMuc dm) throws SQLException {
        dao.doiTrangThai(dm.getMaDanhMuc(), !dm.isTrangThai());
    }

    public void xoa(DanhMuc muc) throws SQLException {
        if (muc == null || muc.getMaDanhMuc() <= 0) {
            throw new IllegalArgumentException("Hãy chọn danh mục cần xóa.");
        }
        if (muc.getSoSanPham() > 0) {
            throw new IllegalArgumentException("Đang có " + muc.getSoSanPham()
                    + " sản phẩm sử dụng danh mục này. Bạn có thể chọn Ngừng hoạt động.");
        }
        dao.xoa(muc);
    }
}
