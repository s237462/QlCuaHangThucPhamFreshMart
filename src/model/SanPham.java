package model;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.Locale;

public class SanPham {
    private int maSanPham = 0;
    private String tenSanPham = "";
    private int maDanhMuc = 0;
    private String tenDanhMuc = "";
    private int maDonViTinh = 0;
    private String tenDonViTinh = "";
    private String maVach = "";
    private BigDecimal giaBan = BigDecimal.ZERO;
    private BigDecimal tonKho = BigDecimal.ZERO;
    private BigDecimal mucTonToiThieu = new BigDecimal("5");
    private boolean trangThai = true;
    private String moTa = "";
    private String hinhAnh = "";
    private BufferedImage anh = null;

    public SanPham() {}

    // Sửa trên bản sao để khi bấm Hủy thì bảng cũ không thay đổi.
    public SanPham(SanPham cu) {
        this.maSanPham = cu.maSanPham;
        this.tenSanPham = cu.tenSanPham;
        this.maDanhMuc = cu.maDanhMuc;
        this.tenDanhMuc = cu.tenDanhMuc;
        this.maDonViTinh = cu.maDonViTinh;
        this.tenDonViTinh = cu.tenDonViTinh;
        this.maVach = cu.maVach;
        this.giaBan = cu.giaBan;
        this.tonKho = cu.tonKho;
        this.mucTonToiThieu = cu.mucTonToiThieu;
        this.trangThai = cu.trangThai;
        this.moTa = cu.moTa;
        this.hinhAnh = cu.hinhAnh;
        this.anh = cu.anh;
    }

    public String code() {
        if (maSanPham == 0) return "Tự động khi lưu";
        return String.format(Locale.ROOT, "SP%03d", maSanPham);
    }

    public String state() {
        return trangThai ? "Đang bán" : "Ngừng bán";
    }

    public int getMaSanPham() {
        return maSanPham;
    }

    public void setMaSanPham(int maSanPham) {
        this.maSanPham = maSanPham;
    }

    public String getTenSanPham() {
        return tenSanPham;
    }

    public void setTenSanPham(String tenSanPham) {
        this.tenSanPham = tenSanPham;
    }

    public int getMaDanhMuc() {
        return maDanhMuc;
    }

    public void setMaDanhMuc(int maDanhMuc) {
        this.maDanhMuc = maDanhMuc;
    }

    public String getTenDanhMuc() {
        return tenDanhMuc;
    }

    public void setTenDanhMuc(String tenDanhMuc) {
        this.tenDanhMuc = tenDanhMuc;
    }

    public int getMaDonViTinh() {
        return maDonViTinh;
    }

    public void setMaDonViTinh(int maDonViTinh) {
        this.maDonViTinh = maDonViTinh;
    }

    public String getTenDonViTinh() {
        return tenDonViTinh;
    }

    public void setTenDonViTinh(String tenDonViTinh) {
        this.tenDonViTinh = tenDonViTinh;
    }

    public String getMaVach() {
        return maVach;
    }

    public void setMaVach(String maVach) {
        this.maVach = maVach;
    }

    public BigDecimal getGiaBan() {
        return giaBan;
    }

    public void setGiaBan(BigDecimal giaBan) {
        this.giaBan = giaBan;
    }

    public BigDecimal getTonKho() {
        return tonKho;
    }

    public void setTonKho(BigDecimal tonKho) {
        this.tonKho = tonKho;
    }

    public BigDecimal getMucTonToiThieu() {
        return mucTonToiThieu;
    }

    public void setMucTonToiThieu(BigDecimal mucTonToiThieu) {
        this.mucTonToiThieu = mucTonToiThieu;
    }

    public boolean getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public String getHinhAnh() {
        return hinhAnh;
    }

    public void setHinhAnh(String hinhAnh) {
        this.hinhAnh = hinhAnh;
    }

    public BufferedImage getAnh() {
        return anh;
    }

    public void setAnh(BufferedImage anh) {
        this.anh = anh;
    }
}
