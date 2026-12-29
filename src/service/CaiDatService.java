package service;

import dao.CaiDatDAO;

import model.CaiDat;

import util.Session;

import java.io.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;

public final class CaiDatService {
    private record Cache(Session session, CaiDat data) {}

    private static volatile Cache cache;
    private final CaiDatDAO dao = new CaiDatDAO();

    // Bộ nhớ đệm dùng cho nhãn giao diện; DAO luôn đọc lại cấu hình từ DB khi ghi giao dịch.
    public static CaiDat hienTai() {
        Cache c = cache;
        return c != null && Session.active(c.session()) ? c.data() : CaiDat.macDinh();
    }

    public static CaiDat capNhat() throws SQLException {
        var s = Session.get();
        var d = new CaiDatDAO().tai();
        if (Session.active(s)) cache = new Cache(s, d);
        return d;
    }

    public CaiDat luu(CaiDat d) throws SQLException {
        kiemTra(d);
        var s = Session.get();
        var saved = dao.luu(d);
        if (Session.active(s)) cache = new Cache(s, saved);
        return saved;
    }

    public List<CaiDatDAO.Log> nhatKy(LocalDate a, LocalDate b) throws SQLException {
        return dao.nhatKy(a, b);
    }

    public static void kiemTra(CaiDat d) {
        if (d.ten().isBlank()
                || d.ten().length() > 100
                || d.diaChi().length() > 250
                || d.email().length() > 120
                || d.tieuDe().isBlank()
                || d.tieuDe().length() > 100
                || d.camOn().length() > 250)
            throw new IllegalArgumentException(
                    "Tên và tiêu đề cần từ 1–100 ký tự; kiểm tra độ dài địa chỉ, email và lời cảm"
                        + " ơn.");
        if (!d.sdt().isEmpty() && !d.sdt().matches("[0-9]{7,15}"))
            throw new IllegalArgumentException("Số điện thoại cần 7–15 chữ số, không nhập chữ.");
        if (!d.email().isEmpty()
                && !d.email().matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}"))
            throw new IllegalArgumentException("Email không hợp lệ.");
        if (d.khoGiay() != 58 && d.khoGiay() != 80)
            throw new IllegalArgumentException("Chọn khổ 58 hoặc 80 mm.");
        if (d.tienTich() < 1000
                || d.tienTich() > 100000000
                || d.diemTich() < 1
                || d.diemTich() > 1000
                || d.diemDoi() < 1
                || d.diemDoi() > 1000000
                || d.tienDoi() < 1
                || d.tienDoi() > 100000000)
            throw new IllegalArgumentException(
                    "Kiểm tra tỷ lệ điểm: tiền tích 1.000–100 triệu, điểm tích 1–1.000, điểm đổi"
                        + " 1–1 triệu, tiền đổi 1–100 triệu.");
        if (d.khanCap() < 1 || d.canhBao() <= d.khanCap() || d.canhBao() > 365)
            throw new IllegalArgumentException(
                    "Cảnh báo phải lớn hơn mức cần xử lý, tối đa 365 ngày.");
        if (d.tonMacDinh().signum() < 0
                || d.tonMacDinh().compareTo(java.math.BigDecimal.valueOf(999999999)) > 0
                || d.tonMacDinh().stripTrailingZeros().scale() > 3)
            throw new IllegalArgumentException(
                    "Mức tồn từ 0 đến 999.999.999, tối đa 3 chữ số thập phân.");
        if (d.logo() != null) kiemTraAnh(d.logo());
    }

    public static void kiemTraAnh(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > 2 * 1024 * 1024)
            throw new IllegalArgumentException("Ảnh tối đa 2 MB.");
        try (ImageInputStream in =
                ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("Ảnh không hợp lệ");
            var reader = readers.next();
            try {
                var f = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!f.equals("png") && !f.equals("jpeg") && !f.equals("jpg"))
                    throw new IOException("Chỉ PNG/JPG");
                reader.setInput(in);
                if (reader.getWidth(0) > 2000 || reader.getHeight(0) > 2000)
                    throw new IOException("Tối đa 2000 × 2000 px");
                if (reader.read(0) == null) throw new IOException("Không đọc được ảnh");
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException(
                    "Ảnh PNG/JPG hợp lệ, tối đa 2 MB và 2000 × 2000 px.", e);
        }
    }
}
