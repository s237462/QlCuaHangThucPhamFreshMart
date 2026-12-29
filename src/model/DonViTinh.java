package model;

public class DonViTinh {
    private int maDonViTinh;
    private String tenDonViTinh;

    private boolean trangThai;
    private int soSanPham;

    public int getMaDonViTinh() {
        return maDonViTinh;
    }

    public void setMaDonViTinh(int maDonViTinh) {
        this.maDonViTinh = maDonViTinh;
    }

    public String getMaHienThi() {
        return String.format(java.util.Locale.ROOT, "DVT%03d", maDonViTinh);
    }

    public String getTenDonViTinh() {
        return tenDonViTinh;
    }

    public void setTenDonViTinh(String tenDonViTinh) {
        this.tenDonViTinh = tenDonViTinh;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    // Số sản phẩm được đếm từ bảng SanPham, không lưu vào bảng DonViTinh.
    public int getSoSanPham() {
        return soSanPham;
    }

    public void setSoSanPham(int soSanPham) {
        this.soSanPham = soSanPham;
    }
}

