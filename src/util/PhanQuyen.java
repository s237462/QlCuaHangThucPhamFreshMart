package util;

import config.DBConnection;

import dao.TaiKhoanDAO;

import java.sql.*;
import java.util.*;

public final class PhanQuyen {
    public static final List<String> TRANG =
            List.of(
                    "Tổng quan",
                    "Bán hàng",
                    "Quản lý thực phẩm",
                    "Danh mục",
                    "Đơn vị tính",
                    "Nhập hàng",
                    "Kho hàng",
                    "Hạn sử dụng",
                    "Hủy thực phẩm",
                    "Hóa đơn",
                    "Khách hàng",
                    "Nhà cung cấp",
                    "Khuyến mãi",
                    "Nhân viên",
                    "Tài khoản",
                    "Thống kê",
                    "Trợ lý AI",
                    "Cài đặt");

    public static String quyenNV(String key) {
        return switch (key) {
            case "Bán hàng" -> "Lập hóa đơn cho chính mình";
            case "Khách hàng" -> "Xem, thêm, sửa, tích và đổi điểm";
            case "Hóa đơn" -> "Xem và in";
            case "Trợ lý AI" -> "Hỏi đáp nghiệp vụ (không xem tài chính)";
            case "Quản lý thực phẩm", "Kho hàng", "Hạn sử dụng", "Khuyến mãi" -> "Chỉ xem";
            default -> "Không truy cập";
        };
    }

    public static boolean quanLy() {
        return Session.user().quanLy();
    }

    public static boolean mo(String key) {
        return TRANG.contains(key) && (quanLy() || !quyenNV(key).equals("Không truy cập"));
    }

    public static Connection ketNoi(boolean admin) throws SQLException {
        Session s = Session.get();
        if (admin && !quanLy())
            throw new SecurityException("Chỉ quản lý được thực hiện thao tác này.");
        Connection c = DBConnection.getConnection();
        try {
            TaiKhoanDAO.check(c, s, admin);
            return c;
        } catch (SQLException | RuntimeException e) {
            c.close();
            throw e;
        }
    }
}
