package view;

import dao.KhuyenMaiDAO.Data;

import model.*;

import service.KhuyenMaiService;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class KhuyenMaiPanel extends JPanel {
    static final Color GREEN = new Color(0x087857),
            DARK = new Color(0x193c34),
            BG = new Color(0xf1f6f4),
            MUTED = new Color(0x607671),
            WHITE = Color.WHITE,
            RED = new Color(0xb33c32),
            ORANGE = new Color(0x98520a);
    static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    static String money(BigDecimal n) {
        return java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(n)
                + " đ";
    }

    static String norm(String s) {
        return java.text.Normalizer.normalize(
                        s.toLowerCase(Locale.ROOT).replace('đ', 'd'), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    static void listen(JTextField t, Runnable f) {
        t.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void changedUpdate(DocumentEvent e) {
                                f.run();
                            }

                            public void insertUpdate(DocumentEvent e) {
                                f.run();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                f.run();
                            }
                        });
    }

    static JLabel label(String s, int size, Color c) {
        var l = new JLabel(s);
        l.setForeground(c);
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        return l;
    }

    static JPanel box(LayoutManager layout, Color c, int pad) {
        var p = new JPanel(layout);
        p.setOpaque(c != null);
        if (c != null) {
            p.setBackground(c);
            p.putClientProperty("FlatLaf.style", "arc: 20");
        }
        p.setBorder(new EmptyBorder(pad, pad, pad, pad));
        return p;
    }

    static JPanel row(Component a, Component b) {
        var p = box(new BorderLayout(8, 0), null, 0);
        p.add(a);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    static JButton btn(String s, Color bg, Color fg, Runnable f) {
        var b = new JButton(s);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setMargin(new Insets(9, 12, 9, 12));
        b.setBackground(bg);
        b.setForeground(fg);
        if(!util.PhanQuyen.quanLy()&&!s.equals("↻"))b.setVisible(false);
        b.addActionListener(e -> f.run());
        return b;
    }

    static JScrollPane scroll(Component c) {
        var sc = new JScrollPane(c);
        sc.setBorder(null);
        sc.getViewport().setBackground(WHITE);
        sc.getVerticalScrollBar().setUnitIncrement(20);
        return sc;
    }

    static JTable grid(DefaultTableModel m, int h) {
        var t = new JTable(m);
        t.setRowHeight(h);
        t.setShowGrid(false);
        t.setSelectionBackground(new Color(0xdff5eb));
        t.setSelectionForeground(DARK);
        t.getTableHeader().setBackground(BG);
        t.getTableHeader().setPreferredSize(new Dimension(0, 40));
        t.getTableHeader().setReorderingAllowed(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return t;
    }

    private final KhuyenMaiService service = new KhuyenMaiService();
    private Data data = new Data(List.of(), Map.of(), LocalDate.now());
    private final String[] types = {
        "Tất cả trạng thái", "Đang áp dụng", "Sắp diễn ra", "Đã kết thúc", "Tạm dừng"
    };
    private final JLabel[] nums = new JLabel[4];
    private final JTextField search = new JTextField();
    private final JComboBox<String> filter = new JComboBox<>(types);
    private final JLabel count = label(" ", 13, MUTED);
    private final JPanel side = box(new BorderLayout(0, 14), WHITE, 16);
    private final DefaultTableModel m =
            new DefaultTableModel(
                    new String[] {"Chương trình", "Mức giảm", "Thời gian", "Trạng thái"}, 0) {
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable table = grid(m, 63);
    private List<KhuyenMai> rows = List.of();
    private boolean busy;

    public KhuyenMaiPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(BG);
        setBorder(new EmptyBorder(16, 18, 14, 18));
        JPanel cards = box(new GridLayout(1, 4, 14, 0), null, 0);
        for (int i = 0; i < 4; i++) {
            JPanel card = box(new BorderLayout(12, 0), WHITE, 14);
            JPanel icon =
                    box(
                            new GridBagLayout(),
                            new Color(new int[] {0xe5efff, 0xdcf6e9, 0xfff1d7, 0xedf1f0}[i]),
                            0);
            JLabel mark =
                    label(
                            new String[] {"%", "✓", "◷", "■"}[i],
                            23,
                            new Color(new int[] {0x3269b0, 0x087757, 0xa86309, 0x607671}[i]));
            mark.setFont(new Font("Dialog", Font.BOLD, 23));
            icon.add(mark);
            icon.setPreferredSize(new Dimension(48, 52));
            card.add(icon, BorderLayout.WEST);
            var text = box(new GridLayout(2, 1), null, 0);
            text.add(label(i == 0 ? "Tổng chương trình" : types[i], 14, MUTED));
            text.add(nums[i] = label("—", 24, DARK));
            card.add(text);
            cards.add(card);
        }
        add(cards, BorderLayout.NORTH);
        var center = box(new BorderLayout(16, 0), null, 0);
        var left = box(new BorderLayout(0, 14), WHITE, 18);
        var tools = box(new GridLayout(2, 1, 0, 12), null, 0);
        tools.add(
                row(
                        label("Chương trình khuyến mãi", 19, DARK),
                        btn("+  Tạo khuyến mãi", GREEN, WHITE, () -> edit(null))));
        search.putClientProperty(
                "JTextField.placeholderText", "Tìm theo mã hoặc tên chương trình…");
        search.putClientProperty("JTextField.showClearButton", true);
        var reload = btn("↻", BG, GREEN, () -> load(null));
        reload.setFont(new Font("Dialog", Font.BOLD, 18));
        reload.setToolTipText("Tải lại");
        tools.add(row(search, row(filter, reload)));
        left.add(tools, BorderLayout.NORTH);
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                        super.getTableCellRendererComponent(t, v, sel, false, r, c);
                        setHorizontalAlignment(c == 0 ? LEFT : CENTER);
                        setForeground(
                                c == 1
                                        ? GREEN
                                        : c == 3
                                                ? switch (v.toString()) {
                                                    case "Đang áp dụng" -> GREEN;
                                                    case "Sắp diễn ra" -> ORANGE;
                                                    case "Tạm dừng" -> RED;
                                                    default -> MUTED;
                                                }
                                                : DARK);
                        setToolTipText(v.toString());
                        setFont(
                                t.getFont()
                                        .deriveFont(
                                                c == 2 ? Font.PLAIN : Font.BOLD,
                                                c == 2 ? 13f : 14f));
                        if (c == 0) {
                            var k = rows.get(r);
                            setText(
                                    "<html>"
                                            + k.ten().replace("&", "&amp;").replace("<", "&lt;")
                                            + "<br><font color='#607671'>"
                                            + k.ma()
                                            + "</font></html>");
                        }
                        return this;
                    }
                });
        int[] widths = {210, 100, 198, 145};
        for (int i = 0; i < 4; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        var sc = scroll(table);
        sc.getViewport()
                .addChangeListener(
                        e -> {
                            int mode =
                                    sc.getViewport().getWidth() < 640
                                            ? JTable.AUTO_RESIZE_OFF
                                            : JTable.AUTO_RESIZE_ALL_COLUMNS;
                            if (table.getAutoResizeMode() != mode) table.setAutoResizeMode(mode);
                        });
        left.add(sc);
        left.add(count, BorderLayout.SOUTH);
        center.add(left);
        side.setPreferredSize(new Dimension(430, 0));
        center.add(side, BorderLayout.EAST);
        add(center);
        center.addComponentListener(
                new ComponentAdapter() {
                    public void componentResized(ComponentEvent e) {
                        side.setPreferredSize(
                                new Dimension(
                                        Math.max(345, Math.min(450, center.getWidth() * 36 / 100)),
                                        0));
                        center.revalidate();
                    }
                });
        table.getSelectionModel()
                .addListSelectionListener(
                        e -> {
                            if (!e.getValueIsAdjusting()) details();
                        });
        listen(search, () -> filter(0));
        filter.addActionListener(e -> filter(0));
        addHierarchyListener(
                e -> {
                    if (isShowing() && (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
                        load(null);
                });
    }

    private void edit(KhuyenMai k) {
        if (busy) return;
        KhuyenMai v = KhuyenMaiDialog.mo(this, data, k);
        if (v != null) load(() -> service.luu(v));
    }

    private void load(Callable<Integer> action) {
        if (busy) return;
        busy = true;
        count.setText("Đang xử lý…");
        new SwingWorker<Data, Void>() {
            int id;
            boolean saved;

            protected Data doInBackground() throws Exception {
                if (action != null) {
                    id = action.call();
                    saved = true;
                }
                return service.tai();
            }

            protected void done() {
                busy = false;
                try {
                    data = get();
                    if (action != null) {
                        search.setText("");
                        filter.setSelectedIndex(0);
                    }
                    display(data, id);
                } catch (Exception ex) {
                    count.setText(
                            saved ? "Đã lưu. Hãy tải lại." : "Không thực hiện được. Hãy tải lại.");
                    ThongBaoDialog.showMessageDialog(
                            KhuyenMaiPanel.this,
                            ex.getCause() == null ? ex.toString() : ex.getCause().getMessage(),
                            "Khuyến mãi",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    void display(Data d, int id) {
        data = d;
        nums[0].setText("" + d.ds().size());
        for (int i = 1; i < 4; i++) {
            String s = types[i];
            nums[i].setText(
                    "" + d.ds().stream().filter(k -> k.trangThai(d.ngay()).equals(s)).count());
        }
        filter(id);
    }

    private void filter(int id) {
        table.clearSelection();
        m.setRowCount(0);
        String q = norm(search.getText().strip());
        rows =
                data.ds().stream()
                        .filter(
                                k ->
                                        norm(k.ma() + " " + k.ten()).contains(q)
                                                && (filter.getSelectedIndex() == 0
                                                        || k.trangThai(data.ngay())
                                                                .equals(filter.getSelectedItem())))
                        .toList();
        int sel = 0;
        for (var k : rows) {
            if (k.id() == id) sel = m.getRowCount();
            m.addRow(
                    new Object[] {
                        k.ten(),
                        k.giam().stripTrailingZeros().toPlainString() + "%",
                        DATE.format(k.tu()) + " – " + DATE.format(k.den()),
                        k.trangThai(data.ngay())
                    });
        }
        count.setText("Hiển thị " + rows.size() + " / " + data.ds().size() + " chương trình");
        if (!rows.isEmpty()) {
            table.setRowSelectionInterval(sel, sel);
            table.scrollRectToVisible(table.getCellRect(sel, 0, true));
        } else details();
    }

    private void details() {
        side.removeAll();
        int r = table.getSelectedRow();
        if (r < 0) {
            side.add(label("Chưa chọn chương trình", 16, MUTED));
            side.revalidate();
            side.repaint();
            return;
        }
        var k = rows.get(r);
        var top = box(new BorderLayout(0, 16), null, 0);
        top.add(
                row(
                        label("Chi tiết khuyến mãi", 18, DARK),
                        btn("Chỉnh sửa", BG, GREEN, () -> edit(k))),
                BorderLayout.NORTH);
        var card = box(new GridLayout(4, 1, 0, 5), new Color(0x075943), 18);
        card.add(label(k.ma() + "   •   " + k.trangThai(data.ngay()), 14, new Color(0xb6ecd6)));
        JLabel name = label(k.ten(), 20, WHITE);
        name.setToolTipText(k.ten());
        card.add(name);
        card.add(label("Giảm " + k.giam().stripTrailingZeros().toPlainString() + "%", 27, WHITE));
        card.add(label(DATE.format(k.tu()) + "  –  " + DATE.format(k.den()), 15, WHITE));
        top.add(card);
        top.add(
                row(
                        label("Sản phẩm áp dụng", 16, DARK),
                        label(k.sp().size() + " sản phẩm", 14, GREEN)),
                BorderLayout.SOUTH);
        side.add(top, BorderLayout.NORTH);
        var lines =
                new DefaultTableModel(new String[] {"Sản phẩm", "Giá bán", "Sau giảm"}, 0) {
                    public boolean isCellEditable(int r, int c) {
                        return false;
                    }
                };
        for (var p : data.sp().values())
            if (k.sp().contains(p.id()))
                lines.addRow(
                        new Object[] {
                            p.ten() + " / " + p.dv(), money(p.gia()), money(p.sauGiam(k.giam()))
                        });
        var t = grid(lines, 49);
        t.getColumnModel().getColumn(0).setPreferredWidth(145);
        t.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean s, boolean f, int r, int c) {
                        super.getTableCellRendererComponent(t, v, s, f, r, c);
                        setForeground(c == 2 ? GREEN : DARK);
                        setToolTipText(v.toString());
                        return this;
                    }
                });
        side.add(scroll(t));
        var bottom = box(new BorderLayout(0, 14), null, 0);
        bottom.add(label("Giá dự kiến chỉ tính ưu đãi này.", 13, MUTED), BorderLayout.NORTH);
        bottom.add(
                row(
                        btn(
                                k.bat() ? "Tạm dừng" : "Kích hoạt",
                                new Color(0xfff1d7),
                                ORANGE,
                                () -> load(() -> service.luu(k.daoTrangThai()))),
                        btn(
                                "Xóa",
                                new Color(0xfceaea),
                                RED,
                                () -> {
                                    if (!busy
                                            && ThongBaoDialog.showConfirmDialog(
                                                            this,
                                                            "Xóa " + k.ma() + " – " + k.ten() + "?",
                                                            "Xác nhận xóa",
                                                            JOptionPane.YES_NO_OPTION)
                                                    == JOptionPane.YES_OPTION)
                                        load(() -> service.xoa(k));
                                })));
        side.add(bottom, BorderLayout.SOUTH);
        side.revalidate();
        side.repaint();
    }
}
