package view;


import model.BanHang.Nguoi;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Chỉ lựa chọn mức đổi. DAO kiểm tra lại số dư khi lưu hóa đơn. */
@SuppressWarnings("serial")
public final class DiemThanhVienDialog extends JDialog {
    private static final Color GREEN = new Color(0x087857),
            DARK = new Color(0x075943),
            INK = new Color(0x193c34),
            MINT = new Color(0xeff8f4),
            WHITE = Color.WHITE,
            BROWN = new Color(0x88510b);
    private int ketQua = -1;

    public static int chon(
            Component parent, Nguoi kh, long du, BigDecimal gia, int goiY, model.CaiDat cauHinh) {
        DiemThanhVienDialog dialog = new DiemThanhVienDialog(parent, kh, du, gia, goiY, cauHinh);
        dialog.setVisible(true);
        return dialog.ketQua;
    }

    private DiemThanhVienDialog(
            Component parent, Nguoi kh, long du, BigDecimal gia, int goiY, model.CaiDat cauHinh) {
        super(
                SwingUtilities.getWindowAncestor(parent),
                "Điểm thành viên",
                ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        NoiDung ui = new NoiDung(kh, du, gia, goiY, cauHinh);
        ui.back.addActionListener(e -> dispose());
        ui.close.addActionListener(e -> dispose());
        ui.ok.addActionListener(
                e -> {
                    ketQua = ui.doi;
                    dispose();
                });
        getRootPane()
                .registerKeyboardAction(
                        e -> dispose(),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(ui.ok);
        JScrollPane sc = new JScrollPane(ui);
        sc.setBorder(BorderFactory.createLineBorder(new Color(0xb8cec4)));
        sc.getVerticalScrollBar().setUnitIncrement(18);
        setContentPane(sc);
        pack();
        Rectangle r = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(getWidth() + 4, r.width - 12), Math.min(getHeight() + 4, r.height - 12));
        setLocationRelativeTo(parent);
    }

    static int toiDa(long du, BigDecimal gia) {
        return service.CaiDatService.hienTai().toiDa(du, gia);
    }

    private static String so(long n) {
        return String.format(Locale.forLanguageTag("vi-VN"), "%,d", n);
    }

    private static String tien(BigDecimal n) {
        var f = java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        f.setMaximumFractionDigits(2);
        return f.format(n) + " đ";
    }

    private static JLabel text(String s, int size, Color c, boolean bold) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(c);
        return l;
    }

    private static JButton nut(String s, Color bg, Color fg) {
        JButton b = new JButton(s);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("Segoe UI", Font.BOLD, 16));
        b.setFocusPainted(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("FlatLaf.style", "arc: 16; borderWidth: 0; focusWidth: 1");
        return b;
    }

    private static JPanel row(Component left, Component right) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.add(left);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    static final class NoiDung extends JPanel {
        final JButton back = nut("Quay lại", new Color(0xedf2f0), INK),
                ok = nut("Tiếp tục thanh toán  →", GREEN, WHITE),
                close = nut("×", DARK, WHITE),
                minus = nut("−", MINT, GREEN),
                plus = nut("+", MINT, GREEN),
                maxButton = nut("Tối đa", MINT, GREEN),
                zero = nut("Không đổi", MINT, INK);
        final JLabel value = text("", 18, INK, true),
                discount = text("", 16, GREEN, true),
                due = text("", 17, INK, true);
        final BigDecimal gia;
        final int max;
        final model.CaiDat cauHinh;
        final int buoc;
        int doi;

        private void line(JComponent c, int h, int gap) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            c.setPreferredSize(new Dimension(620, h));
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
            c.setMinimumSize(new Dimension(0, h));
            add(c);
            if (gap > 0) add(Box.createVerticalStrut(gap));
        }

        private void inset(JComponent c, int h, int gap) {
            JPanel p = new JPanel(new BorderLayout());
            p.setBorder(new EmptyBorder(0, 28, 0, 28));
            p.setOpaque(false);
            p.add(c);
            line(p, h, gap);
        }

        NoiDung(Nguoi kh, long du, BigDecimal gia, int goiY) {
            this(kh, du, gia, goiY, service.CaiDatService.hienTai());
        }

        NoiDung(Nguoi kh, long du, BigDecimal gia, int goiY, model.CaiDat cauHinh) {
            this.gia = gia;
            this.cauHinh = cauHinh;
            buoc = cauHinh.diemDoi();
            max = cauHinh.toiDa(du, gia);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(WHITE);
            JPanel bar = row(text("Điểm thành viên", 25, WHITE, true), close);
            bar.setOpaque(true);
            bar.setBackground(DARK);
            bar.setBorder(new EmptyBorder(12, 28, 12, 16));
            close.setToolTipText("Đóng (Esc)");
            close.setFont(new Font("Dialog", Font.PLAIN, 26));
            line(bar, 76, 18);
            String[] parts = kh.ten().split("•", -1);
            String name = parts[0].strip();
            String phone = parts.length >= 3 ? parts[parts.length - 1].strip() : "";
            if (phone.matches("[0-9]{10}"))
                phone =
                        phone.substring(0, 4)
                                + " "
                                + phone.substring(4, 7)
                                + " "
                                + phone.substring(7);
            String[] words = name.split("\\s+");
            String initials =
                    name.isEmpty()
                            ? "?"
                            : words[0].substring(0, 1)
                                    + (words.length > 1
                                            ? words[words.length - 1].substring(0, 1)
                                            : "");
            JLabel avatar = text(initials.toUpperCase(Locale.ROOT), 17, GREEN, true);
            avatar.setHorizontalAlignment(SwingConstants.CENTER);
            JPanel circle =
                    new JPanel(new GridBagLayout()) {
                        protected void paintComponent(Graphics g) {
                            Graphics2D d = (Graphics2D) g.create();
                            d.setRenderingHint(
                                    RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                            d.setColor(new Color(0xdcf5e9));
                            d.fillOval(0, 2, 50, 50);
                            d.dispose();
                        }
                    };
            circle.setOpaque(false);
            circle.setPreferredSize(new Dimension(52, 54));
            circle.add(avatar);
            JPanel who = new JPanel(new BorderLayout(12, 0));
            who.setOpaque(false);
            who.add(circle, BorderLayout.WEST);
            JPanel labels = new JPanel(new GridLayout(2, 1));
            labels.setOpaque(false);
            JLabel title = text(name, 19, INK, true);
            title.setToolTipText(name);
            labels.add(title);
            labels.add(
                    text(
                            String.format(Locale.ROOT, "KH%03d", kh.id())
                                    + (phone.isEmpty() ? "" : "   •   " + phone),
                            15,
                            INK,
                            false));
            who.add(labels);
            inset(who, 54, 18);
            JPanel card = new JPanel(new BorderLayout(0, 8));
            card.setBackground(MINT);
            card.putClientProperty("FlatLaf.style", "arc: 22");
            card.setBorder(new EmptyBorder(15, 20, 15, 20));
            card.add(text("Điểm hiện có", 16, INK, true), BorderLayout.NORTH);
            JLabel balance =
                    text(
                            so(du) + (du < buoc ? " / " + so(buoc) + " điểm" : " điểm"),
                            26,
                            GREEN,
                            true);
            String hint =
                    du < buoc
                            ? "Còn thiếu " + so(buoc - du) + " điểm"
                            : max == 0
                                    ? "Đơn dưới " + tien(BigDecimal.valueOf(cauHinh.tienDoi()))
                                    : "Có thể đổi " + so(max) + " điểm";
            card.add(row(balance, text(hint, 16, du < buoc || max == 0 ? BROWN : GREEN, true)));
            JProgressBar progress = new JProgressBar(0, buoc);
            progress.setValue((int) Math.min(buoc, Math.max(0, du)));
            progress.setPreferredSize(new Dimension(200, 10));
            progress.setBackground(new Color(0xd4e7df));
            progress.setForeground(GREEN);
            JPanel note = new JPanel(new BorderLayout(0, 8));
            note.setOpaque(false);
            if (du < buoc) note.add(progress, BorderLayout.NORTH);
            note.add(
                    text(
                            "Mỗi "
                                    + so(buoc)
                                    + " điểm được giảm "
                                    + tien(BigDecimal.valueOf(cauHinh.tienDoi()))
                                    + ".",
                            15,
                            INK,
                            false));
            card.add(note, BorderLayout.SOUTH);
            inset(card, du < buoc ? 145 : 125, 16);
            if (max > 0) {
                value.setHorizontalAlignment(SwingConstants.CENTER);
                JPanel options = new JPanel(new GridLayout(1, 2, 8, 0));
                options.setOpaque(false);
                options.add(zero);
                options.add(maxButton);
                JPanel step = new JPanel(new BorderLayout(5, 0));
                step.setOpaque(false);
                step.add(minus, BorderLayout.WEST);
                step.add(value);
                step.add(plus, BorderLayout.EAST);
                inset(row(step, options), 46, 12);
                inset(row(discount, due), 32, 10);
                minus.addActionListener(e -> set(doi - buoc));
                plus.addActionListener(e -> set((int) Math.min(max, doi + (long) buoc)));
                zero.addActionListener(e -> set(0));
                maxButton.addActionListener(e -> set(max));
                set(goiY >= 0 && goiY <= max && goiY % buoc == 0 ? goiY : 0);
            }
            inset(
                    text(
                            "Mỗi "
                                    + tien(BigDecimal.valueOf(cauHinh.tienTich()))
                                    + " thực trả được cộng "
                                    + so(cauHinh.diemTich())
                                    + " điểm.",
                            16,
                            INK,
                            false),
                    30,
                    19);
            back.setPreferredSize(new Dimension(152, 52));
            JPanel actions = new JPanel(new BorderLayout(14, 0));
            actions.setOpaque(false);
            actions.add(back, BorderLayout.WEST);
            actions.add(ok);
            inset(actions, 54, 24);
        }

        private void set(int n) {
            doi = Math.min(max, Math.max(0, n));
            BigDecimal giam = cauHinh.giam(doi);
            value.setText(so(doi) + " điểm");
            minus.setEnabled(doi > 0);
            plus.setEnabled(doi < max);
            zero.setEnabled(doi > 0);
            maxButton.setEnabled(doi < max);
            discount.setText("Giảm " + tien(giam));
            due.setText("Cần trả " + tien(gia.subtract(giam)));
        }
    }
}
