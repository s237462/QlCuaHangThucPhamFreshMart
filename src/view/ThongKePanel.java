package view;

import model.ThongKe;
import model.ThongKe.*;

import service.ThongKeService;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class ThongKePanel extends JPanel {
    static final Color INK = new Color(0x193c34),
            GREEN = new Color(0x087857),
            RED = new Color(0xb04443),
            BG = new Color(0xf0f5f3);
    static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    static String num(Object n) {
        return java.text.NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(n);
    }

    static String formatCell(Object v) {
        return v instanceof LocalDate d
                ? DATE.format(d)
                : v instanceof Number ? num(v) : Objects.toString(v, "");
    }

    static String code(String prefix, int id) {
        return prefix + String.format("%03d", id);
    }

    final util.Session session = util.Session.get();
    final ThongKeService service = new ThongKeService();
    final JComboBox<String> range =
            new JComboBox<>(
                    new String[] {
                        "Hôm nay", "7 ngày gần nhất", "Tuần này", "Tháng này", "Năm nay", "Tùy chọn"
                    });
    final JTextField from = new JTextField(9), to = new JTextField(9), search = new JTextField(24);
    final JComboBox<String> group = new JComboBox<>(),
            sort = new JComboBox<>(new String[] {"Doanh số cao nhất", "Số lượng cao nhất"});
    final JButton export = button("↓  Xuất Excel"),
            apply = button("Áp dụng"),
            refresh = button("Làm mới");
    final JLabel status = label("", 14), title = label("", 18);
    final JPanel cards = panel(new GridLayout(1, 0, 12, 0)),
            filters = panel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    final BieuDoThongKe chart = new BieuDoThongKe();
    final JTabbedPane tabs = new JTabbedPane();
    final JTable table =
            new JTable() {
                public boolean isCellEditable(int r, int c) {
                    return false;
                }

                public String getToolTipText(MouseEvent e) {
                    int i = rowAtPoint(e.getPoint()), j = columnAtPoint(e.getPoint());
                    return i < 0 || j < 0 ? null : formatCell(getValueAt(i, j));
                }
            };
    final String[][] heads = {
        {
            "Ngày",
            "Hóa đơn",
            "Doanh thu thuần (đ)",
            "Giá vốn (đ)",
            "Lợi nhuận gộp (đ)",
            "Biên lợi nhuận"
        },
        {"Hạng", "Mã SP", "Tên thực phẩm", "Danh mục", "Đơn vị", "Đã bán", "Doanh số (đ)"},
        {
            "Ngày hủy",
            "Phiếu hủy",
            "Thực phẩm",
            "Mã lô",
            "Số lượng",
            "Đơn vị",
            "Lý do",
            "Thiệt hại (đ)"
        }
    };
    final List<Object[]> rows = new ArrayList<>();
    ThongKe data;
    boolean busy, changing;
    String period = "";

    static JLabel label(String s, int size) {
        var l = new JLabel(s);
        l.setFont(l.getFont().deriveFont(1, (float) size));
        l.setForeground(INK);
        return l;
    }

    static JButton button(String s) {
        var b = new JButton(s);
        b.setBackground(GREEN);
        b.setForeground(Color.WHITE);
        b.setMargin(new Insets(8, 15, 8, 15));
        return b;
    }

    static JPanel panel(LayoutManager layout) {
        var p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel row(Component a, Component b) {
        var p = panel(new BorderLayout(10, 0));
        p.add(a);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    static void watch(JTextField f, Runnable run) {
        f.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                run.run();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                run.run();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                run.run();
                            }
                        });
    }

    static class Body extends JPanel implements Scrollable {
        Body() {
            super(new BorderLayout(0, 12));
            setBackground(BG);
            setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 20;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 200;
        }

        public boolean getScrollableTracksViewportWidth() {
            return getParent().getWidth() >= getPreferredSize().width;
        }

        public boolean getScrollableTracksViewportHeight() {
            return getParent().getHeight() >= getPreferredSize().height;
        }
    }

    public ThongKePanel() {
        super(new BorderLayout());
        if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được xem thống kê.");
        var body = new Body();
        var scroll = new JScrollPane(body);
        scroll.setBorder(null);
        add(scroll);
        var top = panel(new BorderLayout(0, 10));
        body.add(top, BorderLayout.NORTH);
        top.add(row(label("Báo cáo kinh doanh", 24), export), BorderLayout.NORTH);
        var dates = panel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        dates.setOpaque(true);
        dates.setBackground(Color.WHITE);
        for (var c :
                new Component[] {
                    range, label("Từ ngày", 13), from, label("Đến ngày", 13), to, apply, refresh
                }) dates.add(c);
        top.add(dates);
        for (String s : new String[] {"Tổng hợp doanh thu", "Sản phẩm bán chạy", "Hủy hàng"})
            tabs.addTab(s, new JPanel());
        tabs.setPreferredSize(new Dimension(700, 39));
        top.add(tabs, BorderLayout.SOUTH);
        var middle = panel(new BorderLayout(0, 12));
        body.add(middle);
        var summary = panel(new BorderLayout(0, 12));
        summary.add(cards, BorderLayout.NORTH);
        summary.add(chart);
        middle.add(summary, BorderLayout.NORTH);
        var detail = new JPanel(new BorderLayout(0, 9));
        detail.setBackground(Color.WHITE);
        detail.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        middle.add(detail);
        var bar = panel(new BorderLayout(0, 6));
        bar.add(title, BorderLayout.NORTH);
        bar.add(filters);
        detail.add(bar, BorderLayout.NORTH);
        search.putClientProperty("JTextField.placeholderText", "Tìm mã, tên thực phẩm…");
        search.putClientProperty("JTextField.showClearButton", true);
        group.setPreferredSize(new Dimension(190, 35));
        filters.add(search);
        filters.add(group);
        filters.add(sort);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xd7f4e5));
        table.setSelectionForeground(INK);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(new Color(0xe4f1ea));
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean sel, boolean focus, int r, int col) {
                        super.getTableCellRendererComponent(t, formatCell(v), sel, false, r, col);
                        setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                        setHorizontalAlignment(
                                v instanceof Number || formatCell(v).endsWith("%") ? RIGHT : LEFT);
                        setBackground(
                                sel
                                        ? t.getSelectionBackground()
                                        : r % 2 == 0 ? Color.WHITE : new Color(0xf6faf8));
                        setForeground(v instanceof BigDecimal b && b.signum() < 0 ? RED : INK);
                        return this;
                    }
                });
        table.setPreferredScrollableViewportSize(new Dimension(920, 224));
        var pane = new JScrollPane(table);
        pane.setBorder(null);
        detail.add(pane);
        detail.add(status, BorderLayout.SOUTH);
        range.setSelectedIndex(1);
        preset();
        range.addActionListener(e -> preset());
        for (var f : List.of(from, to)) {
            f.setToolTipText("dd/MM/yyyy");
            f.addActionListener(e -> load());
            watch(
                    f,
                    () -> {
                        if (!changing) range.setSelectedIndex(5);
                    });
        }
        apply.addActionListener(e -> load());
        refresh.addActionListener(
                e -> {
                    preset();
                    load();
                });
        export.addActionListener(e -> save());
        export.setEnabled(false);
        tabs.addChangeListener(
                e -> {
                    search.setText("");
                    if (group.getItemCount() > 0) group.setSelectedIndex(0);
                    draw();
                });
        watch(search, this::draw);
        group.addActionListener(e -> draw());
        sort.addActionListener(e -> draw());
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        load();
                });
    }

    void preset() {
        var b = LocalDate.now();
        var a =
                switch (range.getSelectedIndex()) {
                    case 0 -> b;
                    case 1 -> b.minusDays(6);
                    case 2 -> b.with(java.time.DayOfWeek.MONDAY);
                    case 3 -> b.withDayOfMonth(1);
                    case 4 -> b.withDayOfYear(1);
                    default -> null;
                };
        if (a != null) {
            changing = true;
            from.setText(DATE.format(a));
            to.setText(DATE.format(b));
            changing = false;
        }
    }

    void load() {
        if (busy || !util.Session.active(session)) return;
        LocalDate a, b;
        try {
            a = LocalDate.parse(from.getText().trim(), DATE);
            b = LocalDate.parse(to.getText().trim(), DATE);
            if (a.isAfter(b)) throw new DateTimeException("");
        } catch (DateTimeException e) {
            ThongBaoDialog.showMessageDialog(
                    this, "Nhập ngày dạng dd/MM/yyyy. Từ ngày phải trước hoặc bằng đến ngày.");
            return;
        }
        busy = true;
        data = null;
        chart.data = null;
        chart.repaint();
        cards.removeAll();
        cards.revalidate();
        cards.repaint();
        table.setModel(new DefaultTableModel());
        title.setText("");
        status.setText("Đang tải báo cáo…");
        export.setEnabled(false);
        apply.setEnabled(false);
        refresh.setEnabled(false);
        new SwingWorker<ThongKe, Void>() {
            protected ThongKe doInBackground() throws Exception {
                return service.tai(a, b);
            }

            protected void done() {
                if (!util.Session.active(session)) return;
                try {
                    var d = get();
                    var names = new TreeSet<String>();
                    d.hang().forEach(p -> names.add(p.nhom()));
                    d.huy().forEach(p -> names.add(p.nhom()));
                    group.removeAllItems();
                    group.addItem("Tất cả danh mục");
                    names.forEach(group::addItem);
                    period = DATE.format(a) + " – " + DATE.format(b);
                    data = d;
                    draw();
                } catch (Exception ex) {
                    status.setText("Không tải được báo cáo. Hãy thử lại.");
                    ThongBaoDialog.showMessageDialog(
                            ThongKePanel.this, Objects.toString(ex.getCause(), ex.toString()));
                } finally {
                    busy = false;
                    apply.setEnabled(true);
                    refresh.setEnabled(true);
                }
            }
        }.execute();
    }

    void card(String name, String val, Color color) {
        var p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(14, 15, 14, 15));
        p.add(label(name, 14), BorderLayout.NORTH);
        var v = label(val, 21);
        v.setForeground(color);
        v.setToolTipText(val);
        p.add(v);
        cards.add(p);
    }

    boolean match(String category, String value) {
        return (group.getSelectedIndex() <= 0 || category.equals(group.getSelectedItem()))
                && value.toLowerCase(Locale.ROOT)
                        .contains(search.getText().strip().toLowerCase(Locale.ROOT));
    }

    void draw() {
        if (data == null) return;
        int tab = tabs.getSelectedIndex();
        rows.clear();
        cards.removeAll();
        cards.setVisible(tab != 1);
        chart.setVisible(tab == 0);
        chart.data = data;
        chart.repaint();
        filters.setVisible(tab != 0);
        sort.setVisible(tab == 1);
        title.setText(
                new String[] {
                                    "Chi tiết doanh thu theo ngày",
                                    "Sản phẩm bán chạy",
                                    "Chi tiết thực phẩm đã hủy"
                                }
                                [tab]
                        + "    •    "
                        + period);
        BigDecimal total = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        long count = 0;
        if (tab == 0) {
            for (var d : data.ngay()) {
                total = total.add(d.thu());
                cost = cost.add(d.von());
                count += d.so();
                rows.add(
                        new Object[] {
                            d.date(),
                            d.so(),
                            d.thu(),
                            d.von(),
                            d.lai(),
                            d.thu().signum() == 0
                                    ? "—"
                                    : num(
                                                    d.lai()
                                                            .multiply(BigDecimal.valueOf(100))
                                                            .divide(
                                                                    d.thu(),
                                                                    1,
                                                                    RoundingMode.HALF_UP))
                                            + "%"
                        });
            }
            var profit = total.subtract(cost);
            card("Doanh thu thuần", num(total) + " đ", GREEN);
            card("Lợi nhuận gộp", num(profit) + " đ", profit.signum() < 0 ? RED : GREEN);
            card("Hóa đơn đã thanh toán", num(count), new Color(0x2866a5));
            card(
                    "Thiệt hại hủy hàng",
                    num(data.huy().stream().map(Huy::tien).reduce(BigDecimal.ZERO, BigDecimal::add))
                            + " đ",
                    RED);
            status.setText(
                    count == 0
                            ? "Không có hóa đơn đã thanh toán"
                            : "Tổng giá vốn   "
                                    + num(cost)
                                    + " đ     •     Lợi nhuận gộp   "
                                    + num(profit)
                                    + " đ");
        } else if (tab == 1) {
            var items = new ArrayList<>(data.hang());
            if (sort.getSelectedIndex() == 1) items.sort(Comparator.comparing(Hang::sl).reversed());
            for (var p : items)
                if (match(p.nhom(), code("SP", p.id()) + " " + p.ten())) {
                    total = total.add(p.tien());
                    rows.add(
                            new Object[] {
                                rows.size() + 1,
                                code("SP", p.id()),
                                p.ten(),
                                p.nhom(),
                                p.dv(),
                                p.sl(),
                                p.tien()
                            });
                }
            status.setText(
                    rows.size()
                            + " sản phẩm   •   Doanh số trước giảm giá hóa đơn   "
                            + num(total)
                            + " đ");
        } else {
            var ids = new HashSet<Integer>();
            var docs = new HashSet<Integer>();
            for (var p : data.huy())
                if (match(
                        p.nhom(),
                        code("PH", p.phieu())
                                + " "
                                + code("LH", p.lo())
                                + " "
                                + code("SP", p.sp())
                                + " "
                                + p.ten()
                                + " "
                                + p.lyDo())) {
                    total = total.add(p.tien());
                    ids.add(p.sp());
                    docs.add(p.phieu());
                    rows.add(
                            new Object[] {
                                p.date(),
                                code("PH", p.phieu()),
                                p.ten(),
                                code("LH", p.lo()),
                                p.sl(),
                                p.dv(),
                                p.lyDo(),
                                p.tien()
                            });
                }
            card("Phiếu hủy", "" + docs.size(), GREEN);
            card("Sản phẩm bị hủy", "" + ids.size(), GREEN);
            card("Thiệt hại theo giá nhập", num(total) + " đ", RED);
            status.setText(rows.size() + " dòng hàng hủy");
        }
        if (rows.isEmpty()) status.setText("Không có dữ liệu phù hợp.");
        table.setModel(new DefaultTableModel(rows.toArray(Object[][]::new), heads[tab]));
        export.setEnabled(!rows.isEmpty());
        revalidate();
        repaint();
    }

    void save() {
        int tab = tabs.getSelectedIndex();
        var copy = new ArrayList<>(rows);
        var chooser = new JFileChooser();
        chooser.setSelectedFile(new File("ThongKe_" + tab + ".xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        var file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx"))
            file = new File(file + ".xlsx");
        if (file.exists()
                && ThongBaoDialog.showConfirmDialog(
                                this, "Ghi đè tệp đã có?", "Excel", JOptionPane.YES_NO_OPTION)
                        != 0) return;
        if (!util.Session.active(session)) return;
        try {
            service.xuat(file, tabs.getTitleAt(tab), heads[tab], copy);
            ThongBaoDialog.showMessageDialog(this, "Đã xuất " + copy.size() + " dòng.");
        } catch (Exception ex) {
            ThongBaoDialog.showMessageDialog(this, ex.getMessage());
        }
    }
}
