package view;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;

@SuppressWarnings("serial")
public class Sidebar extends JPanel {
    private static final Color LINE = new Color(0x35675c), MINT = new Color(0x94c6b7);
    private final List<MenuButton> menuButtons = new ArrayList<>();
    private final Rail rail = new Rail();
    private final JButton toggle = iconButton("Thu gọn", MINT);
    private final JButton logout = iconButton("Đăng xuất", new Color(0xffbfb1));
    private final JScrollPane scroll = new JScrollPane(rail);
    private final JPanel head = new Band(true), foot = new Band(false);
    private final model.TaiKhoan account=util.Session.user();
    private boolean compact;
    private MenuButton current;

    public Sidebar(Consumer<String> onMenuSelected, Runnable onLogout) {
        setLayout(new BorderLayout());
        setOpaque(false);
        head.add(toggle);
        foot.add(logout);
        add(head, BorderLayout.NORTH);
        add(foot, BorderLayout.SOUTH);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar()
                .putClientProperty("FlatLaf.style", "thumb: #599b87; track: #0a443a; thumbArc: 8");
        add(scroll);
        String[][] sections = {
            {"ĐIỀU HÀNH", "Tổng quan", "Bán hàng"},
            {
                "HÀNG HÓA",
                "Quản lý thực phẩm",
                "Danh mục",
                "Đơn vị tính",
                "Nhập hàng",
                "Kho hàng",
                "Hạn sử dụng",
                "Hủy thực phẩm"
            },
            {"KINH DOANH", "Hóa đơn", "Khách hàng", "Nhà cung cấp", "Khuyến mãi"},
            {"HỆ THỐNG", "Nhân viên", "Tài khoản", "Thống kê", "Trợ lý AI", "Cài đặt"}
        };
        for (String[] section : sections) {
            boolean added=false;
            for (int i = 1; i < section.length; i++) {
                String key = section[i];
                if(!util.PhanQuyen.mo(key))continue;
                if(!added){rail.add(new Group(section[0]));added=true;}
                MenuButton b = new MenuButton(key);
                menuButtons.add(b);
                rail.add(b);
                b.addActionListener(
                        e -> {
                            select(b);
                            onMenuSelected.accept(key);
                        });
            }
        }
        select(menuButtons.get(0));
        toggle.addActionListener(e -> setCollapsed(!compact));
        logout.addActionListener(e -> onLogout.run());
        addComponentListener(
                new ComponentAdapter() {
                    public void componentResized(ComponentEvent e) {
                        reveal();
                    }
                });
    }

    private void select(MenuButton b) {
        current = b;
        for (MenuButton item : menuButtons) item.setSelectedMenu(item == b);
        reveal();
    }

    private void reveal() {
        SwingUtilities.invokeLater(
                () -> {
                    if (current != null) rail.scrollRectToVisible(current.getBounds());
                });
    }

    void moTrang(String key){for(var b:menuButtons)if(b.getText().equals(key)){b.doClick(0);return;}}
    void moBanHang() {
        for(var b:menuButtons)if(b.getText().equals("Bán hàng"))b.doClick(0);
    }

    public void setCollapsed(boolean value) {
        compact = value;
        for (MenuButton b : menuButtons) b.compact(value);
        String name = compact ? "Mở rộng" : "Thu gọn";
        toggle.setIcon(new MenuIcon(name, MINT));
        toggle.setToolTipText(name + " menu");
        toggle.getAccessibleContext().setAccessibleName(name + " menu");
        head.revalidate();
        foot.revalidate();
        rail.revalidate();
        scroll.revalidate();
        revalidate();
        repaint();
        reveal();
    }

    public Dimension getPreferredSize() {
        return new Dimension(compact ? 76 : 282, 650);
    }

    protected void paintComponent(Graphics graphics) {
        var g = (Graphics2D) graphics.create();
        g.setPaint(
                new GradientPaint(
                        0, 0, new Color(0x094b40), getWidth(), getHeight(), new Color(0x032e29)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private static JButton iconButton(String name, Color color) {
        var b =
                new JButton(new MenuIcon(name, color)) {
                    protected void paintComponent(Graphics graphics) {
                        if (getModel().isRollover() || hasFocus()) {
                            graphics.setColor(new Color(0x236555));
                            graphics.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                        }
                        super.paintComponent(graphics);
                    }
                };
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setRolloverEnabled(true);
        b.setBorder(null);
        b.setToolTipText(name);
        b.getAccessibleContext().setAccessibleName(name);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private class Band extends JPanel {
        final boolean top;

        Band(boolean top) {
            this.top = top;
            setLayout(null);
            setOpaque(false);
        }

        public Dimension getPreferredSize() {
            return new Dimension(0, compact ? 64 : top ? 92 : 80);
        }

        public void doLayout() {
            getComponent(0)
                    .setBounds(
                            compact ? (getWidth() - 40) / 2 : getWidth() - 58,
                            (getHeight() - 40) / 2,
                            40,
                            40);
        }

        protected void paintComponent(Graphics graphics) {
            var g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int y = top ? getHeight() - 1 : 0;
            g.setColor(LINE);
            g.drawLine(18, y, getWidth() - 18, y);
            if (!compact) {
                if (top) {
                    g.setColor(new Color(0xbaf4bc));
                    g.fillRoundRect(22, 24, 44, 44, 15, 15);
                    g.setColor(new Color(0x086042));
                    var leaf = new Path2D.Double();
                    leaf.moveTo(32, 53);
                    leaf.quadTo(29, 37, 56, 34);
                    leaf.quadTo(57, 61, 36, 56);
                    leaf.lineTo(49, 41);
                    leaf.closePath();
                    g.fill(leaf);
                    g.setStroke(new BasicStroke(2));
                    g.drawLine(32, 59, 48, 42);
                    g.setFont(new Font("Segoe UI", Font.BOLD, 22));
                    g.setColor(Color.WHITE);
                    g.drawString("Fresh", 77, 45);
                    g.setColor(new Color(0x98eaa3));
                    g.drawString("Mart", 77 + g.getFontMetrics().stringWidth("Fresh"), 45);
                    g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    g.setColor(MINT);
                    g.drawString("Quản lý cửa hàng", 78, 66);
                } else {
                    g.setColor(new Color(0xdcf6e9));
                    g.fillOval(23, 20, 40, 40);
                    g.setFont(new Font("Segoe UI", Font.BOLD, 14));
                    g.setColor(new Color(0x095943));
                    g.drawString(account.chuCai(), 32, 45);
                    g.setColor(Color.WHITE);
                    g.setFont(new Font("Segoe UI", Font.BOLD, 15));
                    g.clipRect(77,15,142,60);g.drawString(account.hoTen(), 77, 36);
                    g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    g.setColor(MINT);
                    g.drawString(account.vaiTro(), 77, 56);
                }
            }
            g.dispose();
        }
    }

    private class Group extends JComponent {
        final String name;

        Group(String name) {
            this.name = name;
        }

        protected void paintComponent(Graphics g) {
            int start = 9, y = getHeight() / 2;
            if (!compact) {
                g.setColor(MINT);
                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g.drawString(name, 12, 27);
                start = 25 + g.getFontMetrics().stringWidth(name);
                y = 22;
            }
            g.setColor(LINE);
            g.drawLine(start, y, getWidth() - 9, y);
        }
    }

    private class Rail extends JPanel implements Scrollable {
        Rail() {
            super(null);
            setOpaque(false);
        }

        public Dimension getPreferredSize() {
            return new Dimension(0, menuButtons.size()*41+(getComponentCount()-menuButtons.size())* (compact ? 14 : 39));
        }

        public void doLayout() {
            int y = 0, pad = compact ? 9 : 16;
            for (Component c : getComponents()) {
                int h = c instanceof MenuButton ? 41 : compact ? 14 : 39;
                c.setBounds(pad, y, Math.max(0, getWidth() - 2 * pad), h);
                y += h;
            }
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        public boolean getScrollableTracksViewportHeight() {
            return false;
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 27;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return Math.max(41, r.height - 41);
        }
    }
}
