package model;

public class NhaCungCap {
    private int maNhaCungCap;
    private String tenNhaCungCap;
    private String diaChi;
    private boolean trangThai;
    private int soPhieuNhap;

    public int getMaNhaCungCap() {
        return maNhaCungCap;
    }

    public void setMaNhaCungCap(int maNhaCungCap) {
        this.maNhaCungCap = maNhaCungCap;
    }

    public String getMaHienThi() {
        return String.format(java.util.Locale.ROOT, "NCC%03d", maNhaCungCap);
    }

    public String getTenNhaCungCap() {
        return tenNhaCungCap;
    }

    public void setTenNhaCungCap(String tenNhaCungCap) {
        this.tenNhaCungCap = tenNhaCungCap;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    // Số phiếu nhập được đếm từ bảng PhieuNhap, không lưu vào bảng NhaCungCap.
    public int getSoPhieuNhap() {
        return soPhieuNhap;
    }

    public void setSoPhieuNhap(int soPhieuNhap) {
        this.soPhieuNhap = soPhieuNhap;
    }

    private String maSoThue = "";
    public String getMaSoThue() {
        return maSoThue;
    }
    public void setMaSoThue(String value) {
        maSoThue = value == null ? "" : value.strip();
    }

    private String soDienThoai = "";
    public String getSoDienThoai() {
        return soDienThoai;
    }
    public void setSoDienThoai(String value) {
        soDienThoai = value == null ? "" : value.strip();
    }

    private String email = "";
    public String getEmail() {
        return email;
    }
    public void setEmail(String value) {
        email = value == null ? "" : value.strip();
    }
}
