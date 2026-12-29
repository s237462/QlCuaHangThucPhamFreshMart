package model;

import java.time.LocalDate;

public record NhanVien(
        int id,
        String ten,
        String gioiTinh,
        LocalDate sinh,
        LocalDate vaoLam,
        String sdt,
        String email,
        String diaChi,
        ChucVu chucVu,
        boolean dangLam,
        Boolean taiKhoan) {
    public String ma() {
        return String.format("NV%03d", id);
    }

    public String tinhTrangTK() {
        return taiKhoan == null ? "Chưa có tài khoản" : taiKhoan ? "Đang hoạt động" : "Đã khóa";
    }

    public NhanVien doiTrangThai() {
        return new NhanVien(
                id, ten, gioiTinh, sinh, vaoLam, sdt, email, diaChi, chucVu, !dangLam, taiKhoan);
    }
}
