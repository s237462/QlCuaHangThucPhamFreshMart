package model;

import java.time.LocalDateTime;

public record TaiKhoan(
        int id,
        int nv,
        String hoTen,
        String ten,
        String vaiTro,
        boolean lam,
        boolean bat,
        LocalDateTime ngay) {
    public boolean quanLy() {
        return "Quản lý".equals(vaiTro);
    }

    public boolean hopLe() {
        return bat && lam && (quanLy() || "Nhân viên".equals(vaiTro));
    }

    public String ma() {
        return String.format("NV%03d", nv);
    }

    public String chuCai() {
        String[] w = hoTen.strip().split("\\s+");
        return hoTen.isBlank()
                ? "?"
                : (w[0].substring(0, 1) + (w.length > 1 ? w[w.length - 1].substring(0, 1) : ""))
                        .toUpperCase(java.util.Locale.ROOT);
    }

    public String toString() {
        return ma() + " • " + hoTen;
    }
}
