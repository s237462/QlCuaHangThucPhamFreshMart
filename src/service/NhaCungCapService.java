package service;

import dao.NhaCungCapDAO;
import model.NhaCungCap;
import java.sql.SQLException;
import java.util.ArrayList;

public class NhaCungCapService {
    private final NhaCungCapDAO dao = new NhaCungCapDAO();

    public ArrayList<NhaCungCap> layDanhSach() throws SQLException {
        return dao.layDanhSach();
    }

    // Mã bằng 0 là nhà cung cấp mới. SQL Server tự sinh mã khi thêm.
    public void luu(NhaCungCap dm) throws SQLException {
        String ten = dm.getTenNhaCungCap();
        if (ten == null || ten.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên nhà cung cấp.");
        }
        ten = ten.strip();
        if (ten.length() > 150) {
            throw new IllegalArgumentException("Tên nhà cung cấp tối đa 150 ký tự.");
        }
        String diaChi = dm.getDiaChi();
        if (diaChi != null && diaChi.length() > 255) {
            throw new IllegalArgumentException("Địa chỉ tối đa 255 ký tự.");
        }
        String sdt = dm.getSoDienThoai().replace(" ", "").replace("-", "");
        if (!sdt.isEmpty() && !sdt.matches("[+]?[0-9]{7,14}"))
            throw new IllegalArgumentException("Số điện thoại cần 7 đến 14 chữ số.");
        dm.setSoDienThoai(sdt);
        String email = dm.getEmail();
        if (!email.isEmpty() && (email.length()>120 || !email.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}")))
            throw new IllegalArgumentException("Email không hợp lệ hoặc quá 120 ký tự.");
        if (!dm.getMaSoThue().matches("[0-9-]{0,20}"))
            throw new IllegalArgumentException("Mã số thuế chỉ gồm số và dấu gạch ngang, tối đa 20 ký tự.");
        dm.setTenNhaCungCap(ten);
        if (dm.getMaNhaCungCap() == 0) {
            dm.setTrangThai(true);
            dao.them(dm);
        } else {
            dao.capNhat(dm);
        }
    }

    public void doiTrangThai(NhaCungCap dm) throws SQLException {
        dao.doiTrangThai(dm.getMaNhaCungCap(), !dm.isTrangThai());
    }

    public void xoa(NhaCungCap muc) throws SQLException {
        if (muc == null || muc.getMaNhaCungCap() <= 0) {
            throw new IllegalArgumentException("Hãy chọn nhà cung cấp cần xóa.");
        }
        if (muc.getSoPhieuNhap() > 0) {
            throw new IllegalArgumentException("Đang có " + muc.getSoPhieuNhap()
                    + " phiếu nhập sử dụng nhà cung cấp này. Bạn có thể chọn Ngừng hoạt động.");
        }
        dao.xoa(muc);
    }
}
