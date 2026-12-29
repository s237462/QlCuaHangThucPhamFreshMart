package service;

import dao.TaiKhoanDAO;

import model.TaiKhoan;

import util.*;

import java.sql.SQLException;
import java.util.*;

public class TaiKhoanService {
    private final TaiKhoanDAO dao = new TaiKhoanDAO();

    public List<TaiKhoan> list() throws SQLException {
        return dao.list();
    }

    public boolean empty() throws SQLException {
        return dao.empty();
    }

    public void login(String name, char[] pass) throws SQLException {
        try {
            if (name.isBlank() || pass.length == 0)
                throw new IllegalArgumentException("Nhập tài khoản và mật khẩu.");
            dao.login(name.strip(), pass);
        } finally {
            Arrays.fill(pass, '\0');
        }
    }

    public void create(int nv, String name, char[] p, char[] again, String code)
            throws SQLException {
        try {
            if (nv <= 0) throw new IllegalArgumentException("Chọn nhân viên.");
            if (!name.matches("[A-Za-z0-9_.@-]{1,50}"))
                throw new IllegalArgumentException(
                        "Tên đăng nhập cần 1–50 ký tự không dấu, dùng chữ, số hoặc _ . @ -");
            if (code == null && !PhanQuyen.quanLy())
                throw new SecurityException("Chỉ quản lý được tạo tài khoản.");
            if (code != null && !code.strip().matches("[a-fA-F0-9]{32}"))
                throw new IllegalArgumentException("Nhập mã khởi tạo 32 ký tự từ SQL Server.");
            dao.create(nv, name, PasswordUtil.bam(p, again), code);
        } finally {
            Arrays.fill(p, '\0');
            Arrays.fill(again, '\0');
        }
    }

    public void status(TaiKhoan a) throws SQLException {
        dao.change(a.id(), !a.bat(), null, null);
    }

    public void password(int id, char[] old, char[] p, char[] again) throws SQLException {
        try {
            if (old != null && Arrays.equals(old, p))
                throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
            dao.change(id, null, PasswordUtil.bam(p, again), old);
        } finally {
            if (old != null) Arrays.fill(old, '\0');
            Arrays.fill(p, '\0');
            Arrays.fill(again, '\0');
        }
    }
}
