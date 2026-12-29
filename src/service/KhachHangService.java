package service;

import dao.KhachHangDAO;

import model.KhachHang;

import java.sql.SQLException;
import java.util.ArrayList;

public class KhachHangService {
    private final KhachHangDAO dao = new KhachHangDAO();

    public ArrayList<KhachHang> layDanhSach() throws SQLException {
        return dao.layDanhSach();
    }

    // Mã bằng 0 là khách hàng mới. SQL Server tự sinh mã khi thêm.
    public void kiemTra(KhachHang dm) {
        String ten = dm.getHoTen();
        if (ten == null || ten.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên khách hàng.");
        }
        ten = ten.strip();
        if (ten.length() > 100) {
            throw new IllegalArgumentException("Tên khách hàng tối đa 100 ký tự.");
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
        if (!email.isEmpty()
                && (email.length() > 120
                        || !email.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}")))
            throw new IllegalArgumentException("Email không hợp lệ hoặc quá 120 ký tự.");
        dm.setHoTen(ten);
    }

    public void luu(KhachHang dm) throws SQLException {
        kiemTra(dm);
        if (dm.getMaKhachHang() == 0) {
            dao.them(dm);
        } else {
            dao.capNhat(dm);
        }
    }

    public ArrayList<Object[]> lichSu(int ma) throws SQLException {
        return dao.lichSu(ma);
    }

    public void xoa(KhachHang muc) throws SQLException {
        if (muc == null || muc.getMaKhachHang() <= 0) {
            throw new IllegalArgumentException("Hãy chọn khách hàng cần xóa.");
        }
        dao.xoa(muc);
    }
}
