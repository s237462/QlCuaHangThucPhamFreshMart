package service;

import config.AIConfig;
import util.Session;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Quản lý cấu hình AI riêng cho phiên của quản lý; không lưu khóa vào SQL hay file. */
public final class CauHinhAIService {
    public static final String MODEL_MAC_DINH = "gemini-3.5-flash-lite";
    public static final URI GEMINI_URL = URI.create(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions");

    private CauHinhAIService() {}

    private static void check(Session s) {
        if (s == null || !Session.active(s) || !Session.user().quanLy())
            throw new SecurityException("Chỉ quản lý trong phiên hiện tại được cấu hình AI.");
    }

    public static AIConfig tuMoiTruong(Session s) {
        check(s);
        try {
            return AIConfig.tuMoiTruong();
        } catch (IllegalArgumentException ex) {
            // Không đưa giá trị URL/key hoặc nội dung ngoại lệ thô lên màn hình.
            throw new IllegalArgumentException("Biến môi trường AI chưa hợp lệ.");
        }
    }

    public static AIConfig hienTai(Session s) {
        check(s);
        AIConfig phien = s.cauHinhAI();
        return phien != null ? phien : tuMoiTruong(s);
    }

    public static AIConfig taoGemini(Session s, String model, char[] key) {
        check(s);
        String m = model == null ? "" : model.strip();
        if (!m.matches("[A-Za-z0-9_.-]{1,100}"))
            throw new IllegalArgumentException("Nhập đúng mã mô hình Gemini (không có khoảng trắng).");
        String k = key == null ? "" : new String(key).strip();
        // Ô khóa trống chỉ dùng lại khóa đã lưu trong chính phiên này.
        if (k.isEmpty()) {
            AIConfig old = s.cauHinhAI();
            if (old != null) k = old.key();
        }
        if (k.isBlank() || k.length() > 512 || !k.matches("[!-~]+"))
            throw new IllegalArgumentException("Nhập API key hợp lệ, không có khoảng trắng.");
        return new AIConfig(GEMINI_URL, m, k);
    }

    public static void luuTrongPhien(Session s, AIConfig cfg) {
        check(s);
        if (cfg == null || !GEMINI_URL.equals(cfg.endpoint()))
            throw new IllegalArgumentException("Cấu hình phiên chỉ hỗ trợ Google Gemini.");
        s.datCauHinhAI(cfg);
    }

    public static void dungMoiTruong(Session s) {
        check(s);
        s.datCauHinhAI(null);
    }

    /** Chỉ gửi câu chào kiểm thử; không kết nối SQL hay đưa dữ liệu kinh doanh vào request. */
    public static void kiemTraKetNoi(Session s, AIConfig cfg) throws IOException, InterruptedException {
        check(s);
        if (cfg == null) throw new IllegalArgumentException("Chưa có cấu hình API.");
        String body = "{\"model\":" + TroLyAIService.json(cfg.model())
                + ",\"messages\":[{\"role\":\"user\",\"content\":\"Reply only: FreshMart AI OK\"}]}";
        var request = HttpRequest.newBuilder(cfg.endpoint())
                .timeout(Duration.ofSeconds(35))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (!cfg.key().isBlank()) request.header("Authorization", "Bearer " + cfg.key());
        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        HttpResponse<String> res;
        try {
            res = http.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new IOException("Không kết nối được API. Kiểm tra Internet hoặc thử lại.");
        }
        check(s);
        switch (res.statusCode()) {
            case 400 -> throw new IOException("HTTP 400: Kiểm tra API key, model và cấu hình.");
            case 401, 403 -> throw new IOException("HTTP " + res.statusCode() + ": Khóa hoặc quyền truy cập không hợp lệ.");
            case 404 -> throw new IOException("HTTP 404: Không tìm thấy model hoặc địa chỉ API.");
            case 429 -> throw new IOException("HTTP 429: Vượt hạn mức hoặc tốc độ gọi API. Hãy thử lại sau.");
            default -> {
                if (res.statusCode() / 100 != 2)
                    throw new IOException("API trả HTTP " + res.statusCode() + ". Hãy thử lại sau.");
            }
        }
        if (res.body().length() > 1_000_000) throw new IOException("Phản hồi API quá lớn.");
        // Chỉ xác nhận mô hình đã trả văn bản hợp lệ, không hiện nội dung phản hồi tùy ý.
        TroLyAIService.content(res.body());
    }
}
