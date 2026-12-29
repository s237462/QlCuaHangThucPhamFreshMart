package view;

import static javax.swing.JOptionPane.*;

import java.awt.*;
import java.awt.event.*;
import java.util.Objects;
import java.util.function.IntConsumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class ThongBaoDialog {
    private ThongBaoDialog() {}

    private static final Color GREEN = new Color(0x087857),
            RED = new Color(0xc33939),
            AMBER = new Color(0xb36509),
            BLUE = new Color(0x2466ae),
            INK = new Color(0x173c32);

    static int safe(Object[] opts) {
        for (int i = 0; i < opts.length; i++)
            if (java.util.List.of("Hủy", "Đóng", "Quay lại", "Không").contains(opts[i])) return i;
        return 0;
    }

    static boolean danger(String s) {
        return s.startsWith("Xóa")
                || s.startsWith("Bỏ ")
                || s.startsWith("Ghi đè")
                || s.startsWith("Cho nghỉ")
                || s.startsWith("Khóa")
                || s.startsWith("Lưu và trừ");
    }

    static Icon symbol(Color tone, boolean trash) {
        return new Icon() {
            public int getIconWidth() {
                return 54;
            }

            public int getIconHeight() {
                return 54;
            }

            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 27));
                g.fillOval(0, 0, 54, 54);
                g.setColor(tone);
                g.setStroke(new BasicStroke(2.6f, 1, 1));
                if (trash) {
                    g.drawRoundRect(17, 21, 20, 20, 4, 4);
                    g.drawLine(14, 18, 40, 18);
                    g.drawLine(23, 14, 31, 14);
                    g.drawLine(24, 26, 24, 35);
                    g.drawLine(30, 26, 30, 35);
                } else if (tone == GREEN)
                    g.drawPolyline(new int[] {15, 24, 39}, new int[] {27, 36, 19}, 3);
                else if (tone == AMBER) {
                    g.drawPolygon(new int[] {27, 12, 42}, new int[] {12, 39, 39}, 3);
                    g.drawLine(27, 22, 27, 28);
                    g.fillOval(25, 32, 4, 4);
                } else {
                    g.drawOval(14, 14, 26, 26);
                    if (tone == RED) {
                        g.drawLine(22, 22, 32, 32);
                        g.drawLine(32, 22, 22, 32);
                    } else {
                        g.fillOval(25, 19, 4, 4);
                        g.drawLine(27, 26, 27, 34);
                    }
                }
                g.dispose();
            }
        };
    }

    static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 15f));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setMargin(new Insets(11, 22, 11, 22));
        b.putClientProperty("FlatLaf.style", "arc: 14; borderWidth: 0; focusWidth: 1");
        return b;
    }

    static JTextArea text(String value, int size, boolean bold, int width) {
        var a = new JTextArea(value);
        a.setEditable(false);
        a.setFocusable(!bold);
        a.setOpaque(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(null);
        a.setFont(new Font("Dialog", bold ? 1 : 0, size));
        a.setForeground(bold ? INK : new Color(0x455e56));
        a.setSize(width, Short.MAX_VALUE);
        a.setPreferredSize(new Dimension(width, a.getPreferredSize().height + 4));
        a.setCaretPosition(0);
        return a;
    }

    static void append(JPanel panel, Object obj, int width) {
        if (obj instanceof Object[] parts) {
            for (Object part : parts) append(panel, part, width);
            return;
        }
        Component comp =
                obj instanceof Component c
                        ? c
                        : text(
                                Objects.toString(obj, "Không có thông tin chi tiết."),
                                16,
                                false,
                                width);
        if (comp instanceof JTextField f) {
            f.setPreferredSize(new Dimension(width, 41));
        }
        var row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(comp);
        panel.add(row);
        panel.add(Box.createVerticalStrut(6));
    }

    static JPanel panel(
            Object message, String title, int type, Icon icon, Object[] opts, IntConsumer result) {
        String s = message instanceof String v ? v : "";
        boolean deleting = s.startsWith("Xóa ") || title.equals("Xác nhận xóa");
        boolean success =
                opts.length == 1
                        && s.startsWith("Đã ")
                        && !s.contains("Không ")
                        && !s.contains("chưa")
                        && type != ERROR_MESSAGE;
        Color tone =
                deleting
                                || type == ERROR_MESSAGE
                                || title.equals("Kiểm tra dữ liệu")
                                || title.equals("Chưa lưu được")
                                || s.startsWith("Không thể")
                                || s.startsWith("Không lưu")
                                || s.contains("Không in được")
                        ? RED
                        : success ? GREEN : type == WARNING_MESSAGE ? AMBER : BLUE;
        if (deleting && title.equals("Xác nhận xóa") && !s.contains("hoàn tác"))
            message = s + "\nThao tác này không thể hoàn tác.";
        if (title.isBlank())
            title =
                    success
                            ? "Thành công"
                            : tone == RED
                                    ? "Không thể thực hiện"
                                    : tone == AMBER ? "Cần kiểm tra" : "Thông báo";
        var outer = new RoundedPanel(24);
        outer.setBackground(Color.WHITE);
        outer.setLayout(new BorderLayout(0, 19));
        outer.setBorder(new EmptyBorder(26, 27, 22, 27));
        var content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        var status = new JLabel(icon == null ? symbol(tone, deleting) : icon);
        status.setVerticalAlignment(SwingConstants.TOP);
        content.add(status, BorderLayout.WEST);
        var center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        var head = new JPanel(new BorderLayout(6, 0));
        head.setOpaque(false);
        head.add(text(title, 20, true, 360));
        JButton close = button("×", Color.WHITE, new Color(0x536f67));
        close.setFont(new Font("Dialog", 0, 24));
        close.setMargin(new Insets(0, 6, 0, 6));
        close.setToolTipText("Đóng");
        close.addActionListener(e -> result.accept(CLOSED_OPTION));
        head.add(close, BorderLayout.EAST);
        center.add(head, BorderLayout.NORTH);
        var stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        append(stack, message, 400);
        var scroll = new JScrollPane(stack);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        var pref = stack.getPreferredSize();
        int maxW =
                GraphicsEnvironment.isHeadless()
                        ? 960
                        : Math.max(
                                400,
                                GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                .getMaximumWindowBounds()
                                                .width
                                        - 195);
        int maxH =
                GraphicsEnvironment.isHeadless()
                        ? 520
                        : Math.max(
                                110,
                                GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                .getMaximumWindowBounds()
                                                .height
                                        - 245);
        scroll.setPreferredSize(
                new Dimension(
                        Math.min(maxW, Math.max(410, pref.width + 15)),
                        Math.min(maxH, Math.max(64, pref.height + 12))));
        center.add(scroll);
        content.add(center);
        outer.add(content);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.setOpaque(false);
        actions.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xe4ede9)),
                        new EmptyBorder(18, 0, 0, 0)));
        int safe = safe(opts);
        for (int k = 0; k < opts.length; k++) {
            int index = opts.length == 2 && safe == 1 ? 1 - k : k;
            String name = opts[index].toString();
            boolean secondary = opts.length > 1 && index == safe;
            var b =
                    button(
                            name,
                            secondary ? new Color(0xeef4f1) : danger(name) ? RED : GREEN,
                            secondary ? INK : Color.WHITE);
            b.addActionListener(e -> result.accept(index));
            if (index == safe) outer.putClientProperty("default", b);
            actions.add(b);
        }
        outer.add(actions, BorderLayout.SOUTH);
        return outer;
    }

    private static int open(
            Component parent, Object msg, String title, int type, Icon icon, Object[] opts) {
        Window owner =
                parent instanceof Window w
                        ? w
                        : parent == null
                                ? KeyboardFocusManager.getCurrentKeyboardFocusManager()
                                        .getActiveWindow()
                                : SwingUtilities.getWindowAncestor(parent);
        var dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        int[] value = {CLOSED_OPTION};
        var body =
                panel(
                        msg,
                        title,
                        type,
                        icon,
                        opts,
                        i -> {
                            value[0] = i;
                            dialog.dispose();
                        });
        dialog.setContentPane(body);
        var root = dialog.getRootPane();
        var btn = (JButton) body.getClientProperty("default");
        root.setDefaultButton(btn);
        root.registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        var field = findField(body);
        if (field != null
                && msg instanceof Object[] parts
                && parts.length == 2
                && parts[1] == field)
            field.addActionListener(
                    e -> {
                        value[0] = 0;
                        dialog.dispose();
                    });
        dialog.addWindowListener(
                new WindowAdapter() {
                    public void windowOpened(WindowEvent e) {
                        if (field != null) {
                            field.requestFocusInWindow();
                            field.selectAll();
                        } else btn.requestFocusInWindow();
                    }
                });
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        try {
            if (dialog.getGraphicsConfiguration()
                    .getDevice()
                    .isWindowTranslucencySupported(
                            GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT))
                dialog.setShape(
                        new java.awt.geom.RoundRectangle2D.Double(
                                0, 0, dialog.getWidth(), dialog.getHeight(), 24, 24));
        } catch (UnsupportedOperationException ignored) {
        }
        RootPaneContainer host = owner instanceof RootPaneContainer r ? r : null;
        Component old = host == null ? null : host.getGlassPane();
        boolean visible = old != null && old.isVisible();
        var shade =
                new JPanel() {
                    protected void paintComponent(Graphics g) {
                        g.setColor(new Color(5, 34, 28, 95));
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                };
        shade.setOpaque(false);
        try {
            if (host != null) {
                host.setGlassPane(shade);
                shade.setVisible(true);
            }
            dialog.setVisible(true);
        } finally {
            if (host != null && host.getGlassPane() == shade) {
                host.setGlassPane(old);
                old.setVisible(visible);
            }
            dialog.dispose();
        }
        return value[0];
    }

    private static JTextField findField(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JTextField t && t.isEnabled() && t.isEditable()) return t;
            if (x instanceof Container child) {
                var f = findField(child);
                if (f != null) return f;
            }
        }
        return null;
    }

    public static void showMessageDialog(Component c, Object m) {
        showMessageDialog(c, m, "", WARNING_MESSAGE, null);
    }

    public static void showMessageDialog(Component c, Object m, String t, int k) {
        showMessageDialog(c, m, t, k, null);
    }

    public static void showMessageDialog(Component c, Object m, String t, int k, Icon icon) {
        open(c, m, t, k, icon, new String[] {"Đóng"});
    }

    public static int showConfirmDialog(Component c, Object m, String t, int mode) {
        return showConfirmDialog(c, m, t, mode, QUESTION_MESSAGE);
    }

    public static int showConfirmDialog(Component c, Object m, String t, int mode, int k) {
        String s = Objects.toString(m, "");
        String yes =
                s.startsWith("Xóa ")
                        ? "Xóa"
                        : s.startsWith("Bỏ tất cả")
                                ? "Bỏ tất cả"
                                : s.startsWith("Bỏ ")
                                        ? "Bỏ phiếu"
                                        : s.startsWith("Ghi đè")
                                                ? "Ghi đè"
                                                : s.startsWith("Cho nghỉ")
                                                        ? "Cho nghỉ việc"
                                                        : s.startsWith("Khóa ")
                                                                ? "Khóa tài khoản"
                                                                : t.contains("đăng xuất")
                                                                        ? "Đăng xuất"
                                                                        : "Xác nhận";
        int v = open(c, m, t, k, null, new String[] {yes, "Hủy"});
        return mode == OK_CANCEL_OPTION && v == 1 ? CANCEL_OPTION : v;
    }

    public static int showOptionDialog(
            Component c,
            Object m,
            String t,
            int mode,
            int k,
            Icon icon,
            Object[] opts,
            Object initial) {
        return open(c, m, t, k, icon, opts);
    }

    public static String showInputDialog(Component c, Object m) {
        return showInputDialog(c, m, "");
    }

    public static String showInputDialog(Component c, Object m, String initial) {
        var f = new JTextField(initial);
        return open(
                                c,
                                new Object[] {m, f},
                                "Nhập thông tin",
                                QUESTION_MESSAGE,
                                null,
                                new String[] {"Xác nhận", "Hủy"})
                        == 0
                ? f.getText()
                : null;
    }
}
