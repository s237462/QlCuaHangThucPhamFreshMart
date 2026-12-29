package view;

import static view.BanHangPanel.*;

import model.BanHang;
import model.BanHang.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.zip.DeflaterOutputStream;

import javax.swing.*;

// Phiếu bán lẻ 80 mm. Dùng chung bố cục cho xem trước, in và PDF.
public class PhieuIn {
    private static final int W = 960, L = 60, R = W - L;
    private static final double PT = 72.0 / 25.4;
    private final String ma, ngay, nv, kh, pt;
    private final model.CaiDat cfg;
    private final int diemNhan, diemDoi;
    private final double scalePaper;
    private final List<Dong> ds;
    private final BigDecimal tong, nhan, thua, goc;
    private final List<Khoi> khoi = new ArrayList<>();
    private final Graphics2D doChu =
            new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY).createGraphics();

    private model.DonDaBan lichSu;

    public PhieuIn(model.DonDaBan don) {
        this(don.hd(), don.ds(), don.nv(), don.kh(), don.pt(), null, don, 0);
    }

    public PhieuIn(HoaDon hd, List<Dong> ds, Nguoi nv, Nguoi kh, String pt, BigDecimal nhan) {
        this(hd, ds, nv, kh, pt, nhan, null, 0);
    }

    public PhieuIn(
            HoaDon hd, List<Dong> ds, Nguoi nv, Nguoi kh, String pt, BigDecimal nhan, int doi) {
        this(hd, ds, nv, kh, pt, nhan, null, doi);
    }

    private PhieuIn(
            HoaDon hd,
            List<Dong> ds,
            Nguoi nv,
            Nguoi kh,
            String pt,
            BigDecimal nhan,
            model.DonDaBan don,
            int doi) {
        lichSu = don;
        cfg = hd.cauHinh() == null ? service.CaiDatService.hienTai() : hd.cauHinh();
        diemNhan = hd.cauHinh() != null ? hd.diemNhan() : 0;
        diemDoi = hd.cauHinh() != null ? hd.diemDoi() : doi;
        scalePaper = cfg.khoGiay() * PT / W;
        this.ds = List.copyOf(ds);
        this.pt = pt;
        this.nhan = nhan;
        this.nv = nv.ten();
        this.kh = kh.ten();
        ma = String.format(Locale.ROOT, "HD%03d", hd.id());
        ngay = hd.ngay().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        tong =
                don == null
                        ? BanHang.tong(ds, false)
                                .subtract(hd.giamDiem() != null ? hd.giamDiem() : cfg.giam(doi))
                        : don.tong();
        goc = BanHang.tong(ds, true);
        thua = don != null ? BigDecimal.ZERO : nhan.subtract(tong);
        doChu.setRenderingHint(
                RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        taoMau();
        doChu.dispose();
    }

    private record Chu(String text, Font font, int x, int y) {}

    private static class Khoi {
        int cao;
        List<Chu> ds = new ArrayList<>();
    }

    private Khoi k;

    private void batDau() {
        k = new Khoi();
        khoi.add(k);
    }

    private Font font(int size, boolean dam) {
        return new Font("SansSerif", dam ? Font.BOLD : Font.PLAIN, size);
    }

    private int rong(String t, Font f) {
        return doChu.getFontMetrics(f).stringWidth(t);
    }

    private void ke() {
        k.cao += 15;
        k.ds.add(new Chu("", null, 0, k.cao));
        k.cao += 15;
    }

    private void dong(String t, String phai, int size, boolean dam, boolean giua) {
        Font f = font(size, dam);
        while (size > 23 && rong(t, f) + rong(phai, f) + (phai.isEmpty() ? 0 : 20) > R - L)
            f = font(--size, dam);
        FontMetrics m = doChu.getFontMetrics(f);
        int y = k.cao + m.getAscent() + 3;
        k.ds.add(new Chu(t, f, giua ? (W - rong(t, f)) / 2 : L, y));
        if (!phai.isEmpty()) k.ds.add(new Chu(phai, f, R - rong(phai, f), y));
        k.cao += m.getHeight() + 6;
    }

    private void capIn(String ten, String v) {
        if (rong(ten + "   " + v, font(34, false)) > R - L) xuong(ten + "   " + v, 34, false);
        else dong(ten, v, 34, false, false);
    }

    private void xuong(String text, int size, boolean dam) {
        String t = text.replaceAll("\\s+", " ").trim();
        Font f = font(size, dam);
        while (!t.isEmpty()) {
            int i = t.length();
            while (i > 1 && rong(t.substring(0, i), f) > R - L) i--;
            if (i < t.length() && t.lastIndexOf(' ', i) > 0) i = t.lastIndexOf(' ', i);
            dong(t.substring(0, i), "", size, dam, false);
            t = t.substring(i).stripLeading();
        }
    }

    private void giua(String s, int size, boolean bold) {
        if (rong(s, font(size, bold)) <= R - L) dong(s, "", size, bold, true);
        else xuong(s, size, bold);
    }

    private void taoMau() {
        batDau();
        veLogo();
        giua(cfg.ten(), 54, true);
        if (!cfg.diaChi().isBlank()) giua(cfg.diaChi(), 31, false);
        if (!cfg.sdt().isBlank()) giua("ĐT: " + cfg.sdt(), 31, false);
        if (!cfg.email().isBlank()) giua(cfg.email(), 29, false);
        ke();
        giua(cfg.tieuDe(), 44, true);
        k.cao += 9;
        if (lichSu != null) dong(lichSu.daThu() ? "BẢN IN LẠI" : "ĐÃ HỦY", "", 34, true, true);
        dong(ma, ngay, 34, true, false);
        capIn("Thu ngân", nv);
        capIn("Khách hàng", kh);
        ke();
        dong("MẶT HÀNG", "THÀNH TIỀN", 32, true, false);
        int i = 0;
        for (Dong d : ds) {
            batDau();
            k.cao += 15;
            xuong(++i + ". " + d.ten(), 38, true);
            dong(
                    so(d.sl()) + " " + d.dv() + " × " + tien(d.gia()),
                    tien(d.tien()),
                    35,
                    true,
                    false);
            if (d.giam().signum() > 0)
                capIn("Giảm " + so(d.giam()) + "%", "−" + tien(d.goc().subtract(d.tien())));
            dong(
                    String.format("LH%03d", d.lo()),
                    "HSD " + d.han().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    30,
                    false,
                    false);
        }
        batDau();
        ke();
        capIn("Tạm tính", tien(goc));
        capIn("Giảm giá", (goc.compareTo(tong) > 0 ? "−" : "") + tien(goc.subtract(tong)));
        ke();
        dong("TỔNG CỘNG", tien(tong), 46, true, false);
        ke();
        capIn("Thanh toán", pt);
        if (lichSu == null) capIn(pt.equals("Tiền mặt") ? "Khách đưa" : "Đã nhận", tien(nhan));
        if (lichSu == null && pt.equals("Tiền mặt")) capIn("Tiền thừa", tien(thua));
        if (cfg.hienDiem() && (lichSu == null || lichSu.daThu()) && (diemNhan > 0 || diemDoi > 0)) {
            ke();
            if (diemNhan > 0) capIn("Điểm tích lũy", "+" + diemNhan);
            if (diemDoi > 0) capIn("Điểm đã đổi", "-" + diemDoi);
        }
        ke();
        if (!cfg.camOn().isBlank()) giua(cfg.camOn(), 34, true);
    }

    // Biểu tượng đen trắng cho máy in nhiệt, dùng cùng đường nét trong PDF.
    private void veLogo() {
        if (cfg.logo() == null) return;
        try {
            var img = javax.imageio.ImageIO.read(new ByteArrayInputStream(cfg.logo()));
            if (img == null) return;
            var thumb = new BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB);
            var gg = thumb.createGraphics();
            gg.setColor(Color.WHITE);
            gg.fillRect(0, 0, 80, 80);
            double s = Math.min(80.0 / img.getWidth(), 80.0 / img.getHeight());
            int w = (int) Math.max(1, img.getWidth() * s),
                    h = (int) Math.max(1, img.getHeight() * s);
            gg.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gg.drawImage(img, (80 - w) / 2, (80 - h) / 2, w, h, null);
            gg.dispose();
            for (int y = 0; y < 80; y++) {
                for (int x = 0; x < 80; ) {
                    int col = thumb.getRGB(x, y);
                    if (((col >> 16 & 255) * 299 + (col >> 8 & 255) * 587 + (col & 255) * 114)
                                    / 1000
                            >= 155) {
                        x++;
                        continue;
                    }
                    int start = x++;
                    while (x < 80) {
                        col = thumb.getRGB(x, y);
                        if (((col >> 16 & 255) * 299 + (col >> 8 & 255) * 587 + (col & 255) * 114)
                                        / 1000
                                >= 155) break;
                        x++;
                    }
                    k.ds.add(
                            new Chu(
                                    Integer.toString((x - start) * 3),
                                    null,
                                    (W - 240) / 2 + start * 3,
                                    k.cao + y * 3));
                }
            }
            k.cao += 252;
        } catch (IOException ex) {
            /* Ảnh lỗi vẫn in được thông tin chữ. */
        }
    }

    // Chỉ ngắt trang giữa các khối, giữ trọn từng dòng hàng.
    private record Trang(int cao, List<Chu> noiDung) {
        void ve(Graphics2D g, double scale) {
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setColor(Color.BLACK);
            for (Chu c : noiDung) {
                if (c.font() == null)
                    g.fillRect(
                            c.text().isEmpty() ? L : c.x(),
                            c.y(),
                            c.text().isEmpty() ? R - L : Integer.parseInt(c.text()),
                            3);
                else {
                    g.setFont(c.font());
                    g.drawString(c.text(), c.x(), c.y());
                }
            }
        }
    }

    private List<Trang> trang(int max) {
        List<Trang> pages = new ArrayList<>();
        int i = 0;
        while (i < khoi.size()) {
            int start = i, top = 42;
            List<Chu> lines = new ArrayList<>();
            if (i > 0) {
                lines.add(
                        new Chu(
                                cfg.ten() + "   •   " + ma + "   /   Trang " + (pages.size() + 1),
                                font(32, true),
                                L,
                                top + 34));
                top += 60;
            }
            while (i < khoi.size() && (i == start || top + 54 + khoi.get(i).cao <= max)) {
                Khoi block = khoi.get(i++);
                for (Chu c : block.ds) lines.add(new Chu(c.text(), c.font(), c.x(), top + c.y()));
                top += block.cao;
            }
            pages.add(new Trang(top + 54, lines));
        }
        return pages;
    }

    void inCaiDat(Component parent) {
        in(parent);
    }

    private void in(Component parent) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(cfg.ten() + " " + ma);
        try {
            if (!job.printDialog()) return;
            PageFormat pf = job.defaultPage();
            Paper paper = pf.getPaper();
            double w = cfg.khoGiay() * PT,
                    h =
                            Math.min(
                                    280 * PT,
                                    trang((int) (270 * PT / scalePaper)).get(0).cao() * scalePaper
                                            + 8 * PT);
            if (khoi.stream().mapToInt(b -> b.cao).sum() + 96 > 270 * PT / scalePaper) h = 280 * PT;
            paper.setSize(w, h);
            paper.setImageableArea(3 * PT, 3 * PT, w - 6 * PT, h - 6 * PT);
            pf.setPaper(paper);
            pf.setOrientation(PageFormat.PORTRAIT);
            pf = job.validatePage(pf);
            double width = Math.min(cfg.khoGiay() * PT, pf.getImageableWidth());
            if (width <= 0 || pf.getImageableHeight() <= 0)
                throw new PrinterException("Khổ giấy không hợp lệ.");
            List<Trang> pages = trang((int) (pf.getImageableHeight() * W / width));
            job.setPrintable(
                    (graphics, page, i) -> {
                        if (i >= pages.size()) return Printable.NO_SUCH_PAGE;
                        Trang img = pages.get(i);
                        Graphics2D g = (Graphics2D) graphics.create();
                        double scale =
                                Math.min(
                                        Math.min(cfg.khoGiay() * PT, page.getImageableWidth()) / W,
                                        page.getImageableHeight() / img.cao());
                        g.translate(
                                page.getImageableX() + (page.getImageableWidth() - W * scale) / 2,
                                page.getImageableY());
                        img.ve(g, scale);
                        g.dispose();
                        return Printable.PAGE_EXISTS;
                    },
                    pf);
            job.print();
        } catch (Exception e) {
            ThongBaoDialog.showMessageDialog(parent, "Đơn đã lưu. Không in được: " + e.getMessage());
        }
    }

    // Chuyển viền chữ sang đường vector PDF, không cần cài font trên máy đọc.
    private static String toaDo(double n) {
        return Double.toString(Math.rint(n * 100) / 100);
    }

    private String vector(Trang page) {
        StringBuilder out =
                new StringBuilder(
                                "q "
                                        + Double.toString(scalePaper)
                                        + " 0 0 -"
                                        + Double.toString(scalePaper)
                                        + " 0 ")
                        .append(toaDo(page.cao() * scalePaper))
                        .append(" cm\n");
        var frc = new java.awt.font.FontRenderContext(null, true, true);
        double[] v = new double[6];
        for (Chu c : page.noiDung()) {
            if (c.font() == null) {
                out.append(
                        (c.text().isEmpty() ? L : c.x())
                                + " "
                                + c.y()
                                + " "
                                + (c.text().isEmpty() ? R - L : Integer.parseInt(c.text()))
                                + " 3 re f\n");
                continue;
            }
            if (c.text().isEmpty()) continue;
            var text = new java.awt.font.TextLayout(c.text(), c.font(), frc);
            var path =
                    text.getOutline(
                                    java.awt.geom.AffineTransform.getTranslateInstance(
                                            c.x(), c.y()))
                            .getPathIterator(null);
            double x = 0, y = 0;
            while (!path.isDone()) {
                int type = path.currentSegment(v);
                if (type == 4) out.append("h\n");
                else {
                    if (type == 2) {
                        out.append(
                                toaDo((x + 2 * v[0]) / 3) + " " + toaDo((y + 2 * v[1]) / 3) + " ");
                        out.append(
                                toaDo((v[2] + 2 * v[0]) / 3)
                                        + " "
                                        + toaDo((v[3] + 2 * v[1]) / 3)
                                        + " ");
                    }
                    if (type == 3)
                        out.append(
                                toaDo(v[0])
                                        + " "
                                        + toaDo(v[1])
                                        + " "
                                        + toaDo(v[2])
                                        + " "
                                        + toaDo(v[3])
                                        + " ");
                    int j = Math.max(0, type * 2 - 2);
                    x = v[j];
                    y = v[j + 1];
                    out.append(
                            toaDo(x)
                                    + " "
                                    + toaDo(y)
                                    + (type == 0 ? " m\n" : type == 1 ? " l\n" : " c\n"));
                }
                path.next();
            }
            out.append("f\n");
        }
        return out.append("Q\n").toString();
    }

    private static void ghi(OutputStream out, String s) throws IOException {
        out.write(s.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    public void luuPDF(File f) throws IOException {
        List<Trang> pages = trang(6000);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> vitri = new ArrayList<>();
        ghi(out, "%PDF-1.4\n");
        vitri.add(out.size());
        ghi(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        vitri.add(out.size());
        ghi(out, "2 0 obj\n<< /Type /Pages /Count " + pages.size() + " /Kids [");
        for (int i = 0; i < pages.size(); i++) ghi(out, (3 + i * 2) + " 0 R ");
        ghi(out, "] >>\nendobj\n");
        for (Trang img : pages) {
            int id = vitri.size() + 1;
            String size =
                    String.format(
                            Locale.ROOT, "%.4f %.4f", cfg.khoGiay() * PT, img.cao() * scalePaper);
            vitri.add(out.size());
            ghi(
                    out,
                    id
                            + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                            + size
                            + "] /Resources << >> /Contents "
                            + (id + 1)
                            + " 0 R >>\nendobj\n");
            ByteArrayOutputStream z = new ByteArrayOutputStream();
            try (DeflaterOutputStream zip = new DeflaterOutputStream(z)) {
                ghi(zip, vector(img));
            }
            vitri.add(out.size());
            ghi(
                    out,
                    (id + 1)
                            + " 0 obj\n<< /Filter /FlateDecode /Length "
                            + z.size()
                            + " >>\nstream\n");
            z.writeTo(out);
            ghi(out, "\nendstream\nendobj\n");
        }
        int start = out.size(), count = vitri.size() + 1;
        ghi(out, "xref\n0 " + count + "\n0000000000 65535 f \n");
        for (int v : vitri) ghi(out, String.format(Locale.ROOT, "%010d 00000 n \n", v));
        ghi(
                out,
                "trailer\n<< /Size "
                        + count
                        + " /Root 1 0 R >>\nstartxref\n"
                        + start
                        + "\n%%EOF\n");
        try (FileOutputStream file = new FileOutputStream(f)) {
            out.writeTo(file);
        }
    }

    private void chonFile(Component parent) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("FreshMart_" + ma + ".pdf"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) f = new File(f + ".pdf");
        if (f.exists()
                && ThongBaoDialog.showConfirmDialog(
                                parent, "Ghi đè tệp đã có?", "Lưu PDF", JOptionPane.YES_NO_OPTION)
                        != 0) return;
        try {
            luuPDF(f);
            ThongBaoDialog.showMessageDialog(parent, "Đã lưu phiếu tại\n" + f.getAbsolutePath());
        } catch (IOException e) {
            ThongBaoDialog.showMessageDialog(parent, "Không lưu được PDF: " + e.getMessage());
        }
    }

    private JPanel dongUI(String label, String val) {
        JLabel l = chu(val, 14, CHU);
        l.setToolTipText(val);
        l.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel p = hop(new BorderLayout(12, 0), 0);
        p.add(chu(label, 13, MO), BorderLayout.WEST);
        p.add(l);
        return p;
    }

    public JPanel manHinh(Runnable dong) {
        JPanel root = hop(new BorderLayout(0, 14), 15);
        root.setBackground(NEN);
        JPanel head = hop(new BorderLayout(14, 0), 16);
        head.setBackground(new Color(0x075642));
        JLabel tick =
                new JLabel(
                        new Icon() {
                            public int getIconWidth() {
                                return 44;
                            }

                            public int getIconHeight() {
                                return 44;
                            }

                            public void paintIcon(Component c, Graphics gr, int x, int y) {
                                Graphics2D g = (Graphics2D) gr.create();
                                g.translate(x, y);
                                g.setRenderingHint(
                                        RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);
                                g.setColor(MINT);
                                g.fillOval(0, 0, 43, 43);
                                g.setColor(XANH);
                                g.setStroke(
                                        new BasicStroke(
                                                4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                                g.drawPolyline(new int[] {12, 19, 32}, new int[] {22, 29, 14}, 3);
                                g.dispose();
                            }
                        });
        head.add(tick, BorderLayout.WEST);
        JPanel status = hop(new BorderLayout(0, 4), 0);
        status.setOpaque(false);
        status.add(
                chu(
                        lichSu == null
                                ? "Thanh toán thành công"
                                : "Hóa đơn • " + lichSu.trangThai(),
                        21,
                        Color.WHITE),
                BorderLayout.NORTH);
        status.add(chu(ma + "    •    " + ngay, 13, MINT));
        head.add(status);
        head.add(chu(tien(tong), 24, Color.WHITE), BorderLayout.EAST);
        root.add(head, BorderLayout.NORTH);
        JPanel body = hop(new BorderLayout(16, 0), 0);
        body.setOpaque(false);
        JPanel preview = new JPanel();
        preview.setBackground(NEN);
        preview.setLayout(new BoxLayout(preview, BoxLayout.Y_AXIS));
        for (Trang page : trang(6000)) {
            JPanel l =
                    new JPanel() {
                        @Override
                        protected void paintComponent(Graphics graphics) {
                            super.paintComponent(graphics);
                            Graphics2D g = (Graphics2D) graphics.create();
                            page.ve(g, getWidth() / (double) W);
                            g.dispose();
                        }
                    };
            l.setBackground(Color.WHITE);
            Dimension size = new Dimension(338, (int) Math.ceil(page.cao() * 338.0 / W));
            l.setPreferredSize(size);
            l.setMaximumSize(size);
            l.setMinimumSize(size);
            l.setAlignmentX(0.5f);
            preview.add(l);
            preview.add(Box.createVerticalStrut(8));
        }
        JScrollPane scroll = cuon(preview);
        scroll.getViewport().setBackground(NEN);
        scroll.setPreferredSize(new Dimension(365, 405));
        body.add(scroll);
        JPanel info = hop(new BorderLayout(0, 12), 16);
        JPanel rows = hop(new GridLayout(0, 1, 0, 9), 0);
        rows.add(chu("Thông tin thanh toán", 17, CHU));
        rows.add(dongUI("Khách hàng", kh));
        rows.add(dongUI("Thu ngân", nv));
        rows.add(dongUI("Phương thức", pt));
        rows.add(dongUI("Tạm tính", tien(goc)));
        rows.add(dongUI("Giảm giá", tien(goc.subtract(tong))));
        if (lichSu == null)
            rows.add(dongUI(pt.equals("Tiền mặt") ? "Khách đưa" : "Đã nhận", tien(nhan)));
        info.add(rows, BorderLayout.NORTH);
        JPanel highlight = hop(new BorderLayout(6, 0), 12);
        highlight.setBackground(MINT);
        boolean cash = lichSu == null && pt.equals("Tiền mặt");
        highlight.add(
                chu(
                        cash
                                ? "Tiền thừa"
                                : lichSu != null && !lichSu.daThu()
                                        ? "Giá trị đơn hủy"
                                        : "Đã thanh toán",
                        15,
                        XANH));
        highlight.add(chu(tien(cash ? thua : tong), 19, XANH), BorderLayout.EAST);
        info.add(highlight);
        JPanel actions = hop(new GridLayout(2, 1, 0, 8), 0);
        JPanel print = hop(new GridLayout(1, 2, 8, 0), 0);
        JButton in = nut("In hóa đơn", NEN, XANH),
                pdf = nut("Lưu PDF • " + cfg.khoGiay() + " mm", NEN, XANH),
                next = nut(lichSu == null ? "Đơn tiếp theo" : "Đóng", XANH, Color.WHITE);
        next.setPreferredSize(new Dimension(200, 43));
        in.addActionListener(e -> in(root));
        pdf.addActionListener(e -> chonFile(root));
        next.addActionListener(e -> dong.run());
        if (lichSu != null && !lichSu.daThu()) {
            in.setEnabled(false);
            pdf.setEnabled(false);
        }
        print.add(in);
        print.add(pdf);
        actions.add(print);
        actions.add(next);
        info.add(actions, BorderLayout.SOUTH);
        info.setPreferredSize(new Dimension(376, Math.max(405, info.getPreferredSize().height)));
        body.add(info, BorderLayout.EAST);
        root.add(body);
        return root;
    }
}
