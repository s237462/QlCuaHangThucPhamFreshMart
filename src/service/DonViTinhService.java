package service;

import dao.DonViTinhDAO;
import model.DonViTinh;
import java.sql.SQLException;
import java.util.ArrayList;

public class DonViTinhService {
    private final DonViTinhDAO dao = new DonViTinhDAO();

    public ArrayList<DonViTinh> layDanhSach() throws SQLException {
        return dao.layDanhSach();
    }

    // Mã bằng 0 là đơn vị tính mới. SQL Server tự sinh mã khi thêm.
    public void luu(DonViTinh dvt) throws SQLException {
        String ten = dvt.getTenDonViTinh();
        if (ten == null || ten.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đơn vị tính.");
        }
        ten = ten.strip();
        if (ten.length() > 30) {
            throw new IllegalArgumentException("Tên đơn vị tính tối đa 30 ký tự.");
        }
        if (dao.trungTen(ten, dvt.getMaDonViTinh())) {
            throw new IllegalArgumentException("Tên đơn vị tính đã tồn tại.");
        }
        dvt.setTenDonViTinh(ten);
        if (dvt.getMaDonViTinh() == 0) {
            dvt.setTrangThai(true);
            dao.them(dvt);
        } else {
            dao.capNhat(dvt);
        }
    }

    public void doiTrangThai(DonViTinh dvt) throws SQLException {
        dao.doiTrangThai(dvt.getMaDonViTinh(), !dvt.isTrangThai());
    }

    public void xoa(DonViTinh muc) throws SQLException {
        if (muc == null || muc.getMaDonViTinh() <= 0) {
            throw new IllegalArgumentException("Hãy chọn đơn vị tính cần xóa.");
        }
        if (muc.getSoSanPham() > 0) {
            throw new IllegalArgumentException("Đang có " + muc.getSoSanPham()
                    + " sản phẩm sử dụng đơn vị tính này. Bạn có thể chọn Ngừng hoạt động.");
        }
        dao.xoa(muc);
    }
}
