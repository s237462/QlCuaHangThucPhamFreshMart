package service;

import dao.KhuyenMaiDAO;

import model.KhuyenMai;

import java.math.BigDecimal;
import java.sql.SQLException;

public class KhuyenMaiService {
    private final KhuyenMaiDAO dao = new KhuyenMaiDAO();

    public KhuyenMaiDAO.Data tai() throws SQLException {
        return dao.tai();
    }

    public static void kiemTra(KhuyenMai k) {
        if (k.ten().isBlank() || k.ten().strip().length() > 150)
            throw new IllegalArgumentException("Tên chương trình cần từ 1 đến 150 ký tự.");
        if (k.giam().signum() < 0
                || k.giam().compareTo(BigDecimal.valueOf(100)) > 0
                || k.giam().scale() > 2)
            throw new IllegalArgumentException(
                    "Mức giảm từ 0 đến 100%, tối đa 2 chữ số thập phân.");
        if (k.den().isBefore(k.tu()))
            throw new IllegalArgumentException("Ngày kết thúc phải từ ngày bắt đầu trở đi.");
        if (k.sp().isEmpty()) throw new IllegalArgumentException("Chọn ít nhất một sản phẩm.");
    }

    public int luu(KhuyenMai k) throws SQLException {
        kiemTra(k);
        return dao.ghi(k, false);
    }

    public int xoa(KhuyenMai k) throws SQLException {
        return dao.ghi(k, true);
    }
}
