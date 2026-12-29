package view;

import service.TongQuanService;

import java.awt.*;
import java.awt.geom.*;
import java.time.format.DateTimeFormatter;
import java.util.function.BiConsumer;

import javax.swing.*;

@SuppressWarnings("serial")
public class DashboardPanel extends JPanel {
    Graphics2D g;
    static final String D = "193c34",
            M = "607671",
            G = "087857",
            W = "ffffff",
            BG = "f0f5f3",
            LINE = "dfe9e4",
            PALE = "e5f5ed",
            BLUE = "2866a5",
            RED = "b04443",
            GOLD = "b07624";

    static Color c(String s) {
        return Color.decode("#" + s);
    }

    void box(int x, int y, int w, int h, int r, String col) {
        g.setColor(c(col));
        g.fillRoundRect(x, y, w, h, r, r);
    }

    void stroke(int x, int y, int w, int h, int r, String col) {
        g.setColor(c(col));
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(x, y, w, h, r, r);
    }

    void t(String s, int x, int y, int z, String col, boolean b) {
        g.setFont(new Font("Dialog", b ? 1 : 0, z));
        g.setColor(c(col));
        g.drawString(s, x, y);
    }

    void right(String s, int x, int y, int z, String col, boolean b) {
        g.setFont(new Font("Dialog", b ? 1 : 0, z));
        t(s, x - g.getFontMetrics().stringWidth(s), y, z, col, b);
    }

    void center(String s, int x, int y, int z, String col, boolean b) {
        g.setFont(new Font("Dialog", b ? 1 : 0, z));
        t(s, x - g.getFontMetrics().stringWidth(s) / 2, y, z, col, b);
    }

    void line(int x, int y, int a, int b, String col) {
        g.setColor(c(col));
        g.setStroke(new BasicStroke(1));
        g.drawLine(x, y, a, b);
    }

    void button(String s, int x, int y, int w, int h, String bg, String fg) {
        box(x, y, w, h, 12, bg);
        if (bg.equals(W)) stroke(x, y, w, h, 12, "cdded5");
        center(s, x + w / 2, y + h / 2 + 5, 14, fg, true);
    }

    void layout(Container c) {
        c.doLayout();
        for (Component x : c.getComponents()) if (x instanceof Container a) layout(a);
    }

    void icon(int id, int x, int y, String col) {
        g.setColor(c(col));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (id == 0) {
            g.drawRoundRect(x + 1, y + 4, 24, 17, 4, 4);
            g.drawOval(x + 10, y + 8, 7, 7);
            g.drawLine(x + 5, y + 12, x + 7, y + 12);
            g.drawLine(x + 19, y + 12, x + 21, y + 12);
        }
        if (id == 1) {
            g.drawLine(x + 1, y + 22, x + 1, y + 3);
            g.drawLine(x + 1, y + 22, x + 25, y + 22);
            g.drawPolyline(
                    new int[] {4 + x, 10 + x, 16 + x, 25 + x},
                    new int[] {16 + y, 10 + y, 14 + y, 3 + y},
                    4);
            g.drawLine(x + 19, y + 3, x + 25, y + 3);
            g.drawLine(x + 25, y + 3, x + 25, y + 9);
        }
        if (id == 2) {
            g.drawRoundRect(x + 4, y + 2, 19, 23, 3, 3);
            for (int i = 0; i < 3; i++) g.drawLine(x + 9, y + 8 + i * 5, x + 18, y + 8 + i * 5);
        }
        if (id == 3) {
            g.drawLine(x + 2, y + 6, x + 25, y + 6);
            g.drawLine(x + 8, y + 3, x + 19, y + 3);
            g.drawRoundRect(x + 5, y + 7, 17, 18, 3, 3);
            g.drawLine(x + 11, y + 11, x + 11, y + 21);
            g.drawLine(x + 16, y + 11, x + 16, y + 21);
        }
    }

    final util.Session session = util.Session.get();
    final BiConsumer<String, String> navigate;
    final Board board = new Board();
    TongQuanService.Data data;
    boolean busy;
    String status = "Đang tải…";

    public DashboardPanel(BiConsumer<String, String> navigate) {
        super(new BorderLayout());
        this.navigate = navigate;
        if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được mở Tổng quan.");
        var sc = new JScrollPane(board);
        sc.setBorder(null);
        sc.getVerticalScrollBar().setUnitIncrement(24);
        add(sc);
        addHierarchyListener(
                e -> {
                    if (isShowing()
                            && (e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED)
                                    != 0) load();
                });
    }

    void load() {
        if (busy || !util.Session.active(session)) return;
        busy = true;
        status = "Đang tải…";
        board.repaint();
        new SwingWorker<TongQuanService.Data, Void>() {
            protected TongQuanService.Data doInBackground() throws Exception {
                return new TongQuanService().tai();
            }

            protected void done() {
                busy = false;
                if (!util.Session.active(session)) return;
                try {
                    data = get();
                    status = "";
                } catch (Exception ex) {
                    data = null;
                    status = "Không tải được dữ liệu. Hãy nhấn Làm mới.";
                    ThongBaoDialog.showMessageDialog(
                            board,
                            ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage());
                }
                board.repaint();
            }
        }.execute();
    }

    class Board extends JPanel implements Scrollable {
        Board() {
            setBackground(c(BG));
            setLayout(null);
            link("Làm mới", 1066, 116, 128, 44, () -> load());
            link("Nhập hàng", 1206, 116, 136, 44, () -> navigate.accept("Nhập hàng", ""));
            link("Bán hàng", 1354, 116, 156, 44, () -> navigate.accept("Bán hàng", ""));
            link("Thống kê", 875, 320, 165, 45, () -> navigate.accept("Thống kê", ""));
            link("Hóa đơn", 885, 660, 155, 50, () -> navigate.accept("Hóa đơn", ""));
            for (int i = 0; i < 4; i++) {
                int j = i;
                String name =
                        new String[] {
                                    "Đã hết hạn",
                                    "Trong ngưỡng cảnh báo",
                                    "Sắp hết hàng",
                                    "Hết hàng"
                                }
                                [i];
                link(
                        name,
                        1082,
                        370 + i * 63,
                        413,
                        60,
                        () -> navigate.accept(j < 2 ? "Hạn sử dụng" : "Kho hàng", name));
            }
        }

        void link(String name, int x, int y, int w, int h, Runnable job) {
            var b = new JButton();
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setToolTipText(name);
            b.getAccessibleContext().setAccessibleName(name);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.putClientProperty("bounds", new Rectangle(x - 282, y - 85, w, h));
            b.addActionListener(
                    e -> {
                        if (data != null || name.equals("Làm mới")) job.run();
                    });
            add(b);
        }

        double scale() {
            return Math.max(.82, getWidth() / 1254.0);
        }

        public void doLayout() {
            double z = scale();
            for (var x : getComponents()) {
                var r = (Rectangle) ((JButton) x).getClientProperty("bounds");
                x.setBounds(
                        (int) (z * r.x),
                        (int) (z * r.y),
                        (int) (z * r.width),
                        (int) (z * r.height));
            }
        }

        public Dimension getPreferredSize() {
            return new Dimension(1029, (int) Math.ceil(955 * scale()));
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 20;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 240;
        }

        public boolean getScrollableTracksViewportWidth() {
            return getParent().getWidth() >= 1029;
        }

        public boolean getScrollableTracksViewportHeight() {
            return false;
        }

        protected void paintComponent(Graphics gr) {
            super.paintComponent(gr);
            g = (Graphics2D) gr.create();
            g.scale(scale(), scale());
            g.translate(-282, -85);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            try {
                draw();
            } finally {
                g.dispose();
            }
        }
    }

    String fit(String value, int width, int size) {
        g.setFont(new Font("Dialog", 1, size));
        var fm = g.getFontMetrics();
        if (fm.stringWidth(value) <= width) return value;
        while (value.length() > 0 && fm.stringWidth(value + "…") > width)
            value = value.substring(0, value.length() - 1);
        return value + "…";
    }

    String money(Number n) {
        return ThongKePanel.num(n) + " đ";
    }

    void draw() {
        button(busy ? "Đang tải…" : "↻  Làm mới", 1066, 116, 128, 44, W, D);
        if (data == null) {
            t(status, 308, 140, 18, D, true);
            return;
        }
        var date = data.date();
        var days = data.stats().ngay();
        var day = days.getLast();
        var fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        var shortDate = DateTimeFormatter.ofPattern("dd/MM");
        t(fit("Xin chào, " + util.Session.user().hoTen() + "!", 720, 25), 308, 134, 25, D, true);
        t("Hoạt động hôm nay  ·  " + date.format(fmt), 309, 161, 14, M, false);
        button("Nhập hàng", 1206, 116, 136, 44, W, G);
        button("+  Bán hàng", 1354, 116, 156, 44, G, W);
        String[]
                names =
                        {
                            "Doanh thu thuần",
                            "Lợi nhuận gộp",
                            "Hóa đơn đã thanh toán",
                            "Khách hàng mới"
                        },
                vals = {money(day.thu()), money(day.lai()), "" + day.so(), "" + data.moi()},
                colors = {G, G, BLUE, "895caa"};
        for (int i = 0; i < 4; i++) {
            int x = 306 + 305 * i;
            box(x, 184, 289, 112, 20, i == 0 ? "08614e" : W);
            t(names[i], x + 18, 218, 14, i == 0 ? "dcf6ea" : M, true);
            t(vals[i], x + 18, 267, vals[i].length() > 12 ? 18 : 26, i == 0 ? W : D, true);
            box(x + 227, 238, 42, 42, 14, new String[] {"33816d", PALE, "e9f2ff", "f2ebfa"}[i]);
            if (i < 3) icon(i, x + 235, 246, i == 0 ? W : colors[i]);
            else new MenuIcon("Khách hàng", c(colors[i])).paintIcon(board, g, x + 237, 248);
        }
        box(306, 312, 746, 326, 20, W);
        box(1068, 312, 442, 326, 20, W);
        t("Doanh thu 7 ngày qua", 329, 350, 19, D, true);
        t(
                date.minusDays(6).format(shortDate)
                        + " – "
                        + date.format(fmt)
                        + "   ·   Nghìn đồng",
                329,
                376,
                13,
                M,
                false);
        right("Xem thống kê  ›", 1028, 350, 14, G, true);

        double[] a = days.stream().mapToDouble(d -> d.thu().doubleValue() / 1000).toArray();
        double hi = Math.max(5, Math.ceil(java.util.Arrays.stream(a).max().orElse(0) / 5) * 5);
        Path2D path = new Path2D.Double();
        for (int j = 0; j < 6; j++) {
            int y = 587 - 36 * j;
            right(ThongKePanel.num(hi * j / 5), 371, y + 5, 11, M, false);
            line(378, y, 1026, y, "e5eeea");
        }
        for (int i = 0; i < 7; i++) {
            int x = 392 + 102 * i, y = 587 - (int) (a[i] * 180 / hi);
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
            center(days.get(i).date().format(shortDate), x, 613, 13, i == 6 ? G : M, i == 6);
        }
        var fill = (Path2D) path.clone();
        fill.lineTo(1004, 587);
        fill.lineTo(392, 587);
        fill.closePath();
        g.setPaint(new GradientPaint(0, 416, c("a5e6c8"), 0, 587, c("f7fcfa")));
        g.fill(fill);
        g.setColor(c(G));
        g.setStroke(new BasicStroke(3.4f, 1, 1));
        g.draw(path);
        for (int i = 0; i < 7; i++) {
            int x = 392 + 102 * i, y = 587 - (int) (a[i] * 180 / hi);
            box(x - 6, y - 6, 12, 12, 12, G);
            box(x - 3, y - 3, 6, 6, 6, W);
            center(ThongKePanel.num(a[i]), x, y - 16, 13, G, true);
        }
        t("Cần xử lý", 1092, 350, 19, D, true);

        String[] warn = {"Đã hết hạn", "Sắp hết hạn", "Sắp hết hàng", "Hết hàng"},
                counts = new String[4];
        for (int j = 0; j < 4; j++) counts[j] = data.counts()[j] + (j < 2 ? " lô" : " sản phẩm");
        for (int i = 0; i < 4; i++) {
            int y = 370 + i * 63;
            String co = i == 0 || i == 3 ? RED : "a46614";
            box(1090, y + 8, 40, 40, 12, i == 0 || i == 3 ? "fcecea" : "fff2d9");
            new MenuIcon(i < 2 ? "Hạn sử dụng" : "Kho hàng", c(co))
                    .paintIcon(board, g, 1099, y + 17);
            t(warn[i], 1144, y + 34, 15, D, true);
            right(counts[i], 1454, y + 34, 14, co, true);
            t("›", 1474, y + 35, 21, M, false);
            if (i < 3) line(1090, y + 59, 1487, y + 59, LINE);
        }
        box(306, 654, 746, 361, 20, W);
        box(1068, 654, 442, 361, 20, W);
        t("Hóa đơn gần đây", 328, 695, 19, D, true);
        right("Xem tất cả  ›", 1028, 695, 14, G, true);
        box(324, 716, 710, 40, 8, "eaf4ef");
        int[] xs = {338, 451, 551, 750};
        for (int i = 0; i < 4; i++)
            t(
                    new String[] {"Mã đơn", "Ngày, giờ", "Khách hàng", "Thanh toán"}[i],
                    xs[i],
                    741,
                    13,
                    M,
                    true);
        right("Thực thu", 1020, 741, 13, M, true);

        if (data.dons().isEmpty()) t("Chưa có hóa đơn thanh toán", 338, 792, 15, M, false);
        int i = 0;
        for (var d : data.dons()) {
            int y = 787 + i * 49;
            t(String.format("HD%03d", d.id()), 338, y, 14, G, true);
            t(d.ngay().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")), 439, y, 13, M, false);
            t(fit(d.ten(), 187, 14), 551, y, 14, D, false);
            t(fit(d.pt(), 134, 14), 750, y, 14, D, false);
            right(money(d.thu()), 1020, y, 14, D, true);
            if (i++ < 4) line(327, y + 18, 1029, y + 18, LINE);
        }
        t("Top 5 sản phẩm bán chạy", 1090, 695, 19, D, true);
        t("Theo doanh số trong 7 ngày qua", 1090, 721, 13, M, false);
        var list = data.stats().hang();
        if (list.isEmpty()) t("Chưa có sản phẩm bán ra", 1090, 780, 14, M, false);
        i = 0;
        for (var p : list.stream().limit(5).toList()) {
            int y = 742 + i++ * 52;
            var img = data.photos().get(p.id());
            if (img != null) g.drawImage(img, 1091, y, 45, 43, null);
            else new MenuIcon("Quản lý thực phẩm", c(G)).paintIcon(board, g, 1100, y + 8);
            t(fit(p.ten(), 188, 14), 1146, y + 19, 14, D, true);
            right(money(p.tien()), 1485, y + 19, 14, D, true);
            box(1146, y + 30, 339, 6, 6, "e8f2ed");
            box(
                    1146,
                    y + 30,
                    (int)
                            (339
                                    * p.tien().doubleValue()
                                    / Math.max(.01, list.getFirst().tien().doubleValue())),
                    6,
                    6,
                    G);
        }
    }
}
