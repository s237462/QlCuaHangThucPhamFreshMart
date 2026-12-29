package service;

import dao.SanPhamDAO;

import model.*;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;

public class SanPhamService {
    // Đánh dấu người dùng chủ động bỏ ảnh, không áp dụng ảnh dự phòng theo tên.
    public static final String NO_IMAGE = "__none__";
    private final SanPhamDAO dao = new SanPhamDAO();
    private final Path thuMuc = Paths.get(System.getProperty("user.home"), "FreshMart", "anh");

    public ArrayList<SanPham> layDanhSach() throws SQLException {
        CaiDatService.capNhat();
        ArrayList<SanPham> ds = dao.layDanhSach();
        for (SanPham sp : ds) sp.setAnh(docAnh(sp.getTenSanPham(), sp.getHinhAnh()));
        return ds;
    }

    public ArrayList<DanhMuc> danhMuc() throws SQLException {
        return new DanhMucService().layDanhSach();
    }

    public ArrayList<DonViTinh> donVi() throws SQLException {
        return new DonViTinhService().layDanhSach();
    }

    public void luu(SanPham sp, SanPham cu) throws SQLException, IOException {
        if (!util.PhanQuyen.quanLy())
            throw new SecurityException("Chỉ quản lý được thực hiện thao tác này.");
        if (sp.getTenSanPham() == null
                || sp.getTenSanPham().isBlank()
                || sp.getTenSanPham().length() > 150)
            throw new IllegalArgumentException("Tên sản phẩm phải có từ 1 đến 150 ký tự.");
        if (sp.getGiaBan() == null
                || sp.getGiaBan().signum() <= 0
                || sp.getGiaBan().stripTrailingZeros().scale() > 2
                || sp.getGiaBan().compareTo(new java.math.BigDecimal("10000000000000000")) >= 0)
            throw new IllegalArgumentException(
                    "Giá bán phải dương, tối đa 16 chữ số nguyên và 2 số lẻ.");
        if (sp.getMucTonToiThieu() == null
                || sp.getMucTonToiThieu().signum() < 0
                || sp.getMucTonToiThieu().stripTrailingZeros().scale() > 3
                || sp.getMucTonToiThieu().compareTo(new java.math.BigDecimal("1000000000")) >= 0)
            throw new IllegalArgumentException("Mức tồn tối thiểu không hợp lệ.");
        if (sp.getMaVach() == null || sp.getMaVach().length() > 50)
            throw new IllegalArgumentException("Mã vạch tối đa 50 ký tự.");
        if (!sp.getMaVach().matches("[ -~]*"))
            throw new IllegalArgumentException("Mã vạch chỉ nhận ký tự ASCII.");
        if (sp.getMoTa() == null || sp.getMoTa().length() > 500)
            throw new IllegalArgumentException("Mô tả tối đa 500 ký tự.");
        if (cu != null
                && cu.getMaDonViTinh() != sp.getMaDonViTinh()
                && dao.daNhap(sp.getMaSanPham()))
            throw new IllegalArgumentException(
                    "Không thể đổi đơn vị khi sản phẩm đã có lịch sử nhập.");
        boolean nhomHopLe = cu != null && sp.getMaDanhMuc() == cu.getMaDanhMuc();
        boolean donViHopLe = cu != null && sp.getMaDonViTinh() == cu.getMaDonViTinh();
        for (DanhMuc d : danhMuc()) {
            if (d.getMaDanhMuc() == sp.getMaDanhMuc() && d.isTrangThai()) nhomHopLe = true;
        }
        for (DonViTinh d : donVi()) {
            if (d.getMaDonViTinh() == sp.getMaDonViTinh() && d.isTrangThai()) donViHopLe = true;
        }
        if (!nhomHopLe || !donViHopLe)
            throw new IllegalArgumentException(
                    "Danh mục hoặc đơn vị đã ngừng hoạt động. Hãy tải lại.");
        boolean renamedFallback =
                cu != null
                        && !sp.getTenSanPham().equals(cu.getTenSanPham())
                        && !hasLocalPhoto(sp.getHinhAnh());
        if (sp.getAnh() != null && (cu == null || sp.getAnh() != cu.getAnh() || renamedFallback)) {
            Files.createDirectories(thuMuc);
            String ten = UUID.randomUUID() + ".png";
            if (!ImageIO.write(sp.getAnh(), "png", thuMuc.resolve(ten).toFile()))
                throw new IOException("Không lưu được ảnh.");
            sp.setHinhAnh(ten);
        }
        dao.luu(sp);
    }

    private boolean hasLocalPhoto(String file) {
        return file != null
                && file.matches("(?i)[a-z0-9_-]+[.](png|jpg|jpeg)")
                && Files.isRegularFile(thuMuc.resolve(file));
    }

    public void doiTrangThai(SanPham sp) throws SQLException {
        dao.doiTrangThai(sp.getMaSanPham(), !sp.getTrangThai());
    }

    public void xoa(SanPham sp) throws SQLException {
        dao.xoa(sp);
    }

    private static BufferedImage taiAnh(String name) {
        if (name == null || !name.matches("(?i)[a-z0-9_-]+[.](png|jpg|jpeg)")) return null;
        try (var in = SanPhamService.class.getResourceAsStream("/view/" + name)) {
            if (in != null) {
                var pic = ImageIO.read(in);
                if (pic != null) return pic;
            }
        } catch (IOException ignored) {
        }
        // Dự phòng khi Eclipse chưa sao chép tài nguyên vào bin.
        for (var dir : List.of(Path.of("src", "view"), Path.of("bin", "view"))) {
            var f = dir.resolve(name);
            if (Files.isRegularFile(f))
                try {
                    var pic = ImageIO.read(f.toFile());
                    if (pic != null) return pic;
                } catch (IOException ignored) {
                }
        }
        return null;
    }

    static BufferedImage docAnh(String ten, String file) {
        if (NO_IMAGE.equals(file)) return null;
        if (file != null && file.matches("(?i)[a-z0-9_-]+[.](png|jpg|jpeg)")) {
            try {
                var pic =
                        ImageIO.read(
                                Path.of(System.getProperty("user.home"), "FreshMart", "anh", file)
                                        .toFile());
                if (pic != null) return pic;
            } catch (IOException ignored) {
            }
            if (!file.equalsIgnoreCase("freshmart-pos.png")) {
                var pic = taiAnh(file);
                if (pic != null) return pic;
            }
        }
        String key =
                java.text.Normalizer.normalize(
                                ten.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                        .replaceAll("\\p{M}+", "")
                        .replace('đ', 'd')
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "");
        key =
                switch (key) {
                    case "chuoi-vang" -> "chuoi";
                    case "sup-lo-xanh" -> "bong-cai-xanh";
                    case "cam-vang" -> "cam";
                    case "trung" -> "trung-ga";
                    default -> key;
                };
        if (key.isEmpty()) return null;
        for (String ext : List.of(".png", ".jpg", ".jpeg")) {
            var pic = taiAnh(key + ext);
            if (pic != null) return pic;
        }
        int i =
                List.of("ca-rot", "thit-heo", "sua-vinamilk", "coca-cola", "sting", "tao-do")
                        .indexOf(key);
        if (i < 0) return null;
        var img = taiAnh("freshmart-pos.png");
        if (img == null) return null;
        int w = img.getWidth() / 3, h = img.getHeight() / 2;
        return img.getSubimage(i % 3 * w, i / 3 * h, w, h);
    }
}
