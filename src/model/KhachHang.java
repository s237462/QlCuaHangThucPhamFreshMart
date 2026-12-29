package model;

import java.time.LocalDateTime;
import java.util.Locale;

public class KhachHang {
    private int maKhachHang;
    private String hoTen = "";
    private String soDienThoai = "";
    private String email = "";
    private String diaChi = "";
    private LocalDateTime ngayDangKy;

    // Đọc từ V_DiemKhachHang, không ghi trực tiếp vào bảng KhachHang.
    private long diemTichLuy;

    public String getMaHienThi() {
        return String.format(Locale.ROOT, "KH%03d", maKhachHang);
    }

    public int getMaKhachHang() {
        return maKhachHang;
    }

    public void setMaKhachHang(int maKhachHang) {
        this.maKhachHang = maKhachHang;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen == null ? "" : hoTen.strip();
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai == null ? "" : soDienThoai.strip();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.strip();
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi == null ? "" : diaChi.strip();
    }

    public LocalDateTime getNgayDangKy() {
        return ngayDangKy;
    }

    public void setNgayDangKy(LocalDateTime ngayDangKy) {
        this.ngayDangKy = ngayDangKy;
    }

    public long getDiemTichLuy() {
        return diemTichLuy;
    }

    public void setDiemTichLuy(long diemTichLuy) {
        this.diemTichLuy = diemTichLuy;
    }
}
