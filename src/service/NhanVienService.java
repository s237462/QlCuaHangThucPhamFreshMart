package service;

import dao.NhanVienDAO;

import model.*;

import java.sql.SQLException;

public class NhanVienService {
    private final NhanVienDAO dao = new NhanVienDAO();

    public NhanVienDAO.DuLieu tai() throws SQLException {
        return dao.tai();
    }

    public static void kiemTra(NhanVien v) {
        if (v.ten().isBlank()
                || v.ten().length() > 100
                || !v.ten().matches("[\\p{L}][\\p{L}\\p{M} .’'-]*"))
            throw new IllegalArgumentException(
                    "Họ tên cần bắt đầu bằng chữ, không chứa số và tối đa 100 ký tự.");
        if (v.chucVu() == null) throw new IllegalArgumentException("Chọn chức vụ.");
        if (v.vaoLam() == null || v.sinh() != null && !v.sinh().isBefore(v.vaoLam()))
            throw new IllegalArgumentException("Ngày sinh phải trước ngày vào làm.");
        if (!v.sdt().isEmpty() && !v.sdt().matches("[0-9]{7,15}"))
            throw new IllegalArgumentException("Điện thoại cần từ 7 đến 15 chữ số.");
        if (!v.email().isEmpty()
                && (v.email().length() > 120
                        || !v.email().matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}")))
            throw new IllegalArgumentException("Kiểm tra email, tối đa 120 ký tự.");
        if (v.diaChi().length() > 255)
            throw new IllegalArgumentException("Địa chỉ tối đa 255 ký tự.");
    }

    public void luu(NhanVien v) throws SQLException {
        kiemTra(v);
        dao.ghi(v, false, false);
    }

    public void doi(NhanVien v) throws SQLException {
        dao.ghi(v.doiTrangThai(), false, true);
    }

    public void xoa(NhanVien v) throws SQLException {
        if (v.taiKhoan() != null)
            throw new IllegalArgumentException(
                    "Nhân viên đã có tài khoản. Hãy dùng chức năng cho nghỉ việc.");
        dao.ghi(v, true, false);
    }
}
