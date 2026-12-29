package view;

import static view.ThongKePanel.*;

import model.ThongKe;

import java.awt.*;
import java.time.format.DateTimeFormatter;

import javax.swing.*;

@SuppressWarnings("serial")
class BieuDoThongKe extends JPanel {
    ThongKe data;

    BieuDoThongKe() {
        setPreferredSize(new Dimension(1000, 270));
        setOpaque(false);
    }

    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (data == null) return;
        var g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), split = w * 61 / 100, x = split + 31;
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, split, 270, 18, 18);
        g.fillRoundRect(split + 12, 0, w - split - 12, 270, 18, 18);
        g.setFont(getFont().deriveFont(1, 16f));
        g.setColor(INK);
        g.drawString("Doanh thu & lợi nhuận theo ngày", 18, 30);
        g.drawString("Top 5 theo doanh số", x, 30);
        g.setFont(getFont().deriveFont(12f));
        g.setColor(GREEN);
        g.fillRect(19, 45, 11, 11);
        g.drawString("Doanh thu", 36, 55);
        g.setColor(new Color(0x82bf9e));
        g.fillRect(121, 45, 11, 11);
        g.setColor(INK);
        g.drawString("Lợi nhuận gộp", 138, 55);
        g.drawString("Trước giảm giá hóa đơn", x, 55);
        var ds = data.ngay();
        double hi = 0, lo = 0;
        for (var d : ds) {
            hi = Math.max(hi, Math.max(d.thu().doubleValue(), d.lai().doubleValue()));
            lo = Math.min(lo, Math.min(d.lai().doubleValue(), d.thu().doubleValue()));
        }
        double unit = Math.max(hi, -lo) >= 1000000 ? 1000000 : 1000;
        g.drawString(unit == 1000 ? "Nghìn đồng" : "Triệu đồng", split - 100, 55);
        if (hi == lo) g.drawString("Chưa có doanh thu", 80, 155);
        else {
            double scale = 150 / (hi - lo), step = (split - 90.0) / ds.size();
            int zero = 78 + (int) Math.round(hi * scale);
            for (int i = 0; i <= 3; i++) {
                int y = 78 + 50 * i;
                g.setColor(new Color(0xe1ece6));
                g.drawLine(70, y, split - 20, y);
                g.setColor(INK);
                String s = num((hi - (hi - lo) * i / 3) / unit);
                g.drawString(s, 64 - g.getFontMetrics().stringWidth(s), y + 4);
            }
            g.drawLine(70, zero, split - 20, zero);
            for (int i = 0; i < ds.size(); i++) {
                var d = ds.get(i);
                int cx = 70 + (int) ((i + .5) * step),
                        bw = Math.max(1, Math.min(30, (int) (step * .35)));
                for (int j = 0; j < 2; j++) {
                    double v = (j == 0 ? d.thu() : d.lai()).doubleValue();
                    int height = (int) Math.round(v * scale);
                    g.setColor(v < 0 ? RED : j == 0 ? GREEN : new Color(0x89c8ab));
                    g.fillRect(
                            cx + (j == 0 ? -bw : 0),
                            zero - Math.max(0, height),
                            bw,
                            Math.abs(height));
                }
                if (i % Math.max(1, (int) Math.ceil(63 / step)) == 0) {
                    g.setColor(INK);
                    g.drawString(
                            d.date().format(DateTimeFormatter.ofPattern("dd/MM")),
                            Math.min(cx - 18, split - 45),
                            251);
                }
            }
        }
        if (data.hang().isEmpty()) g.drawString("Chưa có sản phẩm bán ra", x, 155);
        for (int i = 0; i < Math.min(5, data.hang().size()); i++) {
            var p = data.hang().get(i);
            int y = 83 + 38 * i;
            String s = num(p.tien()) + " đ";
            int end = w - 19 - g.getFontMetrics().stringWidth(s);
            g.setColor(INK);
            g.drawString(s, end, y);
            var clip = g.getClip();
            g.clipRect(x, y - 17, Math.max(0, end - x - 8), 20);
            g.drawString(p.ten(), x, y);
            g.setClip(clip);
            g.setColor(new Color(0xe4f2eb));
            g.fillRoundRect(x, y + 8, w - x - 19, 8, 8, 8);
            g.setColor(GREEN);
            g.fillRoundRect(
                    x,
                    y + 8,
                    (int)
                            ((w - x - 19)
                                    * p.tien().doubleValue()
                                    / Math.max(.01, data.hang().get(0).tien().doubleValue())),
                    8,
                    8,
                    8);
        }
        g.dispose();
    }
}
