package view;

import dao.DiemDAO;
import dao.DiemDAO.Don;

import model.KhachHang;

import service.CaiDatService;
import service.KhachHangService;

import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class KhachHangPanel extends JPanel {
    private static final Color GREEN = new Color(0x087857),
            INK = new Color(0x193c34),
            GRAY = new Color(0x607671),
            BG = new Color(0xf1f6f4),
            MINT = new Color(0xdff5eb),
            WHITE = Color.WHITE,
            RED = new Color(0xb33c32);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final KhachHangService service = new KhachHangService();
    private final BiConsumer<Integer, Integer> sale;
    private final JTextField search = new JTextField();
    private final JComboBox<String> filter =
            new JComboBox<>(new String[] {"Tất cả điểm", "Có điểm", "Không có điểm"});
    private final JLabel[] counts = new JLabel[4];
    private final JLabel pageInfo = label("", 13, GRAY), notice = label(" ", 13, GREEN);
    private final JPanel detail = box(new BorderLayout(), WHITE, 14);
    private final JButton prev = button("‹", BG, INK),
            next = button("›", BG, INK),
            reload = button("↻", MINT, GREEN);
    private final DefaultTableModel model =
            new DefaultTableModel(
                    new String[] {"Mã KH", "Khách hàng", "Điện thoại", "Lần mua cuối", "Điểm"}, 0) {
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);
    private List<KhachHang> all = List.of(), filtered = List.of();
    private DiemDAO.TongHop totals = new DiemDAO.TongHop(Map.of(), 0, 0);
    private int page, token;
    private boolean loading;
    private KhachHang current;

    private record Info(List<Don> bills, List<Object[]> history) {}

    private record Data(List<KhachHang> list, DiemDAO.TongHop summary) {}

    private static JLabel label(String s, int size, Color color) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    private static JButton button(String s, Color bg, Color fg) {
        JButton b = new JButton(s);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMargin(new Insets(8, 11, 8, 11));
        return b;
    }

    private static JPanel box(LayoutManager layout, Color c, int pad) {
        JPanel p = new JPanel(layout);
        p.setOpaque(c != null);
        if (c != null) p.setBackground(c);
        if (c != null) p.putClientProperty("FlatLaf.style", "arc: 20");
        p.setBorder(new EmptyBorder(pad, pad, pad, pad));
        return p;
    }

    private static JPanel row(Component left, Component right) {
        JPanel p = box(new BorderLayout(6, 0), null, 0);
        p.add(left);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    private static JScrollPane scroll(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(null);
        s.getViewport().setBackground(WHITE);
        s.getVerticalScrollBar().setUnitIncrement(18);
        return s;
    }

    private static String digits(long n) {
        return String.format(Locale.forLanguageTag("vi-VN"), "%,d", n);
    }

    public KhachHangPanel(BiConsumer<Integer, Integer> sale) {
        this.sale = sale;
        setLayout(new BorderLayout(0, 14));
        setBackground(BG);
        setBorder(new EmptyBorder(16, 18, 6, 18));
        JPanel cards = box(new GridLayout(1, 4, 12, 0), null, 0);
        String[] names = {
            "Tổng khách hàng", "Khách có điểm", "Tích trong tháng", "Đổi trong tháng"
        };
        String[] icons = {"♙", "★", "+", "↗"};
        Color[] colors = {GREEN, new Color(0x3269b0), new Color(0xa86309), new Color(0x8550ac)};
        for (int i = 0; i < 4; i++) {
            JPanel card = box(new BorderLayout(12, 0), WHITE, 14);
            JPanel icon =
                    box(
                            new GridBagLayout(),
                            new Color(new int[] {0xdcf6e9, 0xe5efff, 0xfff1d7, 0xf3e9ff}[i]),
                            0);
            icon.setPreferredSize(new Dimension(44, 48));
            icon.putClientProperty("FlatLaf.style", "arc: 48");
            JLabel symbol = label(icons[i], 23, colors[i]);
            symbol.setFont(new Font("Dialog", Font.BOLD, 23));
            icon.add(symbol);
            card.add(icon, BorderLayout.WEST);
            JPanel nums = box(new GridLayout(2, 1), null, 0);
            nums.add(label(names[i], 14, GRAY));
            nums.add(counts[i] = label("—", 23, INK));
            card.add(nums);
            cards.add(card);
        }
        add(cards, BorderLayout.NORTH);
        JPanel left = box(new BorderLayout(0, 12), WHITE, 16);
        JButton add = button("+  Thêm khách hàng", GREEN, WHITE);
        add.addActionListener(e -> edit(null));
        JPanel top = box(new GridLayout(2, 1, 0, 12), null, 0);
        top.add(row(label("Danh sách khách hàng", 19, INK), add));
        search.putClientProperty(
                "JTextField.placeholderText", "Tìm theo mã, họ tên, số điện thoại…");
        search.putClientProperty("JTextField.showClearButton", true);
        reload.setToolTipText("Tải lại");
        reload.setFont(new Font("Dialog", Font.BOLD, 18));
        top.add(row(search, row(filter, reload)));
        left.add(top, BorderLayout.NORTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(56);
        table.setShowGrid(false);
        table.getTableHeader().setBackground(BG);
        table.getTableHeader().setPreferredSize(new Dimension(0, 43));
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {82, 205, 122, 126, 62};
        for (int i = 0; i < 5; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object value, boolean selected, boolean focus, int r, int c) {
                        super.getTableCellRendererComponent(t, value, selected, false, r, c);
                        setBackground(selected ? MINT : WHITE);
                        setForeground(c == 4 ? GREEN : c == 1 ? INK : GRAY);
                        setFont(t.getFont().deriveFont(c == 1 || c == 4 ? Font.BOLD : Font.PLAIN));
                        setHorizontalAlignment(c == 1 ? LEFT : CENTER);
                        setIcon(c == 1 ? avatar(value.toString(), r) : null);
                        setIconTextGap(8);
                        setToolTipText(value.toString());
                        return this;
                    }
                });
        table.getSelectionModel()
                .addListSelectionListener(
                        e -> {
                            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0)
                                select(filtered.get(page * 9 + table.getSelectedRow()));
                        });
        JScrollPane list = scroll(table);
        left.add(list);
        list.getViewport()
                .addChangeListener(
                        e -> {
                            int mode =
                                    list.getViewport().getWidth() < 570
                                            ? JTable.AUTO_RESIZE_OFF
                                            : JTable.AUTO_RESIZE_ALL_COLUMNS;
                            if (mode != table.getAutoResizeMode()) table.setAutoResizeMode(mode);
                        });
        left.add(row(pageInfo, row(prev, next)), BorderLayout.SOUTH);
        JPanel center = box(new BorderLayout(14, 0), null, 0);
        center.add(left);
        detail.setPreferredSize(new Dimension(430, 0));
        center.add(detail, BorderLayout.EAST);
        add(center);
        add(notice, BorderLayout.SOUTH);
        center.addComponentListener(
                new java.awt.event.ComponentAdapter() {
                    public void componentResized(java.awt.event.ComponentEvent e) {
                        detail.setPreferredSize(
                                new Dimension(
                                        Math.min(450, Math.max(330, center.getWidth() * 36 / 100)),
                                        0));
                        center.revalidate();
                    }
                });
        reload.addActionListener(e -> refresh(id()));
        prev.addActionListener(
                e -> {
                    page--;
                    display(0);
                });
        next.addActionListener(
                e -> {
                    page++;
                    display(0);
                });
        filter.addActionListener(e -> filter(0));
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void changedUpdate(DocumentEvent e) {
                                filter(0);
                            }

                            public void insertUpdate(DocumentEvent e) {
                                filter(0);
                            }

                            public void removeUpdate(DocumentEvent e) {
                                filter(0);
                            }
                        });
        addHierarchyListener(
                e -> {
                    if (isShowing() && (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
                        refresh(id());
                });
        display(0);
    }

    private static Icon avatar(String name, int index) {
        String[] a = name.strip().split(" +");
        String initials =
                name.isBlank()
                        ? "?"
                        : (a[0].substring(0, 1)
                                        + (a.length > 1 ? a[a.length - 1].substring(0, 1) : ""))
                                .toUpperCase(Locale.ROOT);
        return new Icon() {
            public int getIconWidth() {
                return 36;
            }

            public int getIconHeight() {
                return 36;
            }

            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D d = (Graphics2D) g.create();
                d.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                d.setColor(
                        new Color(new int[] {0xdcf6e9, 0xe5efff, 0xfff1d7, 0xf3e9ff}[index % 4]));
                d.fillOval(x, y, 36, 36);
                d.setColor(INK);
                d.setFont(new Font("Segoe UI", Font.BOLD, 13));
                d.drawString(
                        initials, x + 18 - d.getFontMetrics().stringWidth(initials) / 2, y + 23);
                d.dispose();
            }
        };
    }

    private int id() {
        return current == null ? 0 : current.getMaKhachHang();
    }

    private static String norm(String s) {
        return Normalizer.normalize(
                        s.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private void filter(int wanted) {
        String q = norm(search.getText().strip());
        int f = filter.getSelectedIndex();
        filtered =
                all.stream()
                        .filter(
                                k ->
                                        (f == 0 || (k.getDiemTichLuy() > 0) == (f == 1))
                                                && norm(k.getMaHienThi()
                                                                + " "
                                                                + k.getHoTen()
                                                                + " "
                                                                + k.getSoDienThoai()
                                                                + " "
                                                                + k.getEmail())
                                                        .contains(q))
                        .toList();
        page = 0;
        for (int i = 0; i < filtered.size(); i++)
            if (filtered.get(i).getMaKhachHang() == wanted) page = i / 9;
        display(wanted);
    }

    private void display(int wanted) {
        token++;
        current = null;
        table.clearSelection();
        model.setRowCount(0);
        int start = page * 9, end = Math.min(start + 9, filtered.size()), sel = 0;
        for (int i = start; i < end; i++) {
            KhachHang k = filtered.get(i);
            var date = totals.lanCuoi().get(k.getMaKhachHang());
            if (k.getMaKhachHang() == wanted) sel = i - start;
            model.addRow(
                    new Object[] {
                        k.getMaHienThi(),
                        k.getHoTen(),
                        k.getSoDienThoai(),
                        date == null ? "—" : DATE.format(date),
                        digits(k.getDiemTichLuy())
                    });
        }
        prev.setEnabled(page > 0);
        next.setEnabled(end < filtered.size());
        pageInfo.setText(
                (end == 0 ? 0 : start + 1)
                        + "–"
                        + end
                        + " trong "
                        + filtered.size()
                        + " khách hàng");
        if (end > start) table.setRowSelectionInterval(sel, sel);
        else panel(label("Chưa chọn khách hàng", 16, GRAY));
    }

    private void panel(Component c) {
        detail.removeAll();
        detail.add(c);
        detail.revalidate();
        detail.repaint();
    }

    private static String error(Exception ex) {
        Throwable e = ex.getCause() == null ? ex : ex.getCause();
        if (e instanceof java.sql.SQLException s) {
            if (s.getErrorCode() == 2601
                    || s.getErrorCode() == 2627
                    || "23505".equals(s.getSQLState())) return "Số điện thoại đã được sử dụng.";
            if (s.getErrorCode() == 547) return "Khách hàng đã có dữ liệu liên quan.";
        }
        return Objects.toString(e.getMessage(), "Không xử lý được yêu cầu.");
    }

    private void message(String s, Color color) {
        notice.setText(s.length() > 90 ? s.substring(0, 87) + "…" : s);
        notice.setToolTipText(s);
        notice.setForeground(color);
    }

    private void refresh(int wanted) {
        if (loading) return;
        loading = true;
        reload.setEnabled(false);
        message("Đang tải…", GRAY);
        new SwingWorker<Data, Void>() {
            protected Data doInBackground() throws Exception {
                return new Data(service.layDanhSach(), DiemDAO.tongHop());
            }

            protected void done() {
                loading = false;
                reload.setEnabled(true);
                try {
                    Data d = get();
                    all = d.list();
                    totals = d.summary();
                    counts[0].setText(digits(all.size()));
                    counts[1].setText(
                            digits(all.stream().filter(k -> k.getDiemTichLuy() > 0).count()));
                    counts[2].setText("+" + digits(totals.cong()));
                    counts[3].setText(digits(totals.tru()));
                    filter(wanted);
                    message(" ", GREEN);
                } catch (Exception ex) {
                    message(error(ex), RED);
                }
            }
        }.execute();
    }

    private void select(KhachHang k) {
        current = k;
        int seq = ++token;
        panel(label("Đang tải điểm…", 15, GRAY));
        new SwingWorker<Info, Void>() {
            protected Info doInBackground() throws Exception {
                return new Info(
                        DiemDAO.choTich(k.getMaKhachHang()), service.lichSu(k.getMaKhachHang()));
            }

            protected void done() {
                if (seq != token) return;
                try {
                    showInfo(k, get());
                } catch (Exception ex) {
                    panel(label("Không tải được điểm. Hãy tải lại.", 14, RED));
                    message(error(ex), RED);
                }
            }
        }.execute();
    }

    private static void line(JPanel p, JComponent c, int h) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        c.setPreferredSize(new Dimension(225, h));
        c.setMinimumSize(new Dimension(0, h));
        p.add(c);
        p.add(Box.createVerticalStrut(9));
    }

    private void showInfo(KhachHang k, Info info) {
        JPanel stack = box(null, WHITE, 3);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        JPanel who = box(new GridLayout(2, 1), null, 0);
        who.add(label(k.getHoTen(), 19, INK));
        who.add(label(k.getMaHienThi() + "  •  " + k.getSoDienThoai(), 13, GRAY));
        JButton edit = button("Chỉnh sửa", BG, GREEN);
        edit.addActionListener(e -> edit(k));
        JPanel name = row(who, edit);
        name.add(new JLabel(avatar(k.getHoTen(), 0)), BorderLayout.WEST);
        line(stack, name, 54);
        JPanel card =
                new JPanel(new GridLayout(3, 1)) {
                    protected void paintComponent(Graphics g) {
                        Graphics2D d = (Graphics2D) g.create();
                        d.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        d.setColor(new Color(0x075943));
                        d.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                        d.setColor(new Color(255, 255, 255, 30));
                        for (int i = 0; i < 7; i++)
                            d.drawOval(getWidth() - 165 + i * 12, -50 + i * 8, 230, 230);
                        d.dispose();
                    }
                };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 18, 12, 18));
        card.add(row(label("ĐIỂM KHẢ DỤNG", 13, MINT), label("FreshMart", 16, WHITE)));
        card.add(label(digits(k.getDiemTichLuy()) + " điểm", 29, WHITE));
        card.add(label("Thành viên từ " + DATE.format(k.getNgayDangKy()), 13, MINT));
        line(stack, card, 135);
        JTabbedPane tabs = new JTabbedPane();
        tabs.putClientProperty("FlatLaf.style", "underlineColor: #087857; tabWidthMode: equal");
        JPanel earn = box(new GridLayout(5, 1, 0, 5), WHITE, 4);
        JComboBox<Don> bills = new JComboBox<>(info.bills().toArray(Don[]::new));
        JLabel plus = label("", 14, GREEN), after = label("", 15, INK);
        JButton apply = button("Xác nhận tích điểm", GREEN, WHITE);
        earn.add(label("Hóa đơn đã thanh toán", 14, INK));
        earn.add(bills);
        var cfg = CaiDatService.hienTai();
        earn.add(row(label("Điểm của hóa đơn theo quy tắc lúc bán", 13, GRAY), plus));
        earn.add(row(label("Sau khi cộng", 14, INK), after));
        earn.add(apply);
        Runnable update =
                () -> {
                    Don d = (Don) bills.getSelectedItem();
                    apply.setEnabled(d != null);
                    bills.setEnabled(d != null);
                    if (d == null) {
                        apply.setText("Không có đơn chờ tích điểm");
                        after.setText(digits(k.getDiemTichLuy()) + " điểm");
                        return;
                    }
                    plus.setText("+" + digits(d.diem()) + " điểm");
                    after.setText(digits(k.getDiemTichLuy() + d.diem()) + " điểm");
                    apply.setText("Xác nhận tích " + digits(d.diem()) + " điểm");
                };
        bills.addActionListener(e -> update.run());
        update.run();
        apply.addActionListener(
                e -> {
                    Don d = (Don) bills.getSelectedItem();
                    if (d != null)
                        write(
                                () -> {
                                    DiemDAO.boSung(k.getMaKhachHang(), d);
                                    return null;
                                },
                                k.getMaKhachHang(),
                                false);
                });
        tabs.addTab("Tích điểm", earn);
        JPanel redeem = box(new GridLayout(5, 1, 0, 5), WHITE, 4);
        int buoc = cfg.diemDoi();
        int max =
                cfg.batDiem()
                        ? (int)
                                Math.min(
                                        Integer.MAX_VALUE / buoc,
                                        Math.max(0, k.getDiemTichLuy() / buoc))
                        : 0;
        JSpinner amount =
                new JSpinner(new SpinnerNumberModel(max > 0 ? buoc : 0, 0, max * buoc, buoc));
        JLabel discount = label("", 15, GREEN);
        JButton go =
                button(
                        max == 0
                                ? (!cfg.batDiem()
                                        ? "Đang tắt đổi điểm"
                                        : "Cần ít nhất " + digits(buoc) + " điểm")
                                : "Chuyển sang Bán hàng",
                        GREEN,
                        WHITE);
        amount.setEnabled(max > 0);
        go.setEnabled(max > 0);
        Runnable calc =
                () ->
                        discount.setText(
                                "Giảm "
                                        + digits(
                                                cfg.giam((Integer) amount.getValue())
                                                        .longValueExact())
                                        + " đ");
        amount.addChangeListener(e -> calc.run());
        calc.run();
        redeem.add(label(digits(buoc) + " điểm = " + digits(cfg.tienDoi()) + " đ", 14, INK));
        redeem.add(amount);
        redeem.add(discount);
        redeem.add(label("Chỉ trừ điểm khi thanh toán thành công.", 12, GRAY));
        redeem.add(go);
        go.addActionListener(
                e -> {
                    try {
                        amount.commitEdit();
                        int n = (Integer) amount.getValue();
                        if (n < buoc || n % buoc != 0 || n > max * buoc)
                            throw new IllegalArgumentException();
                        sale.accept(k.getMaKhachHang(), n);
                    } catch (Exception ex) {
                        message("Nhập bội số của " + digits(buoc) + " trong số dư hiện có.", RED);
                    }
                });
        tabs.addTab("Đổi điểm", redeem);
        line(stack, tabs, 266);
        JButton more = button("Xem tất cả", WHITE, GREEN);
        more.addActionListener(e -> history(k, info.history()));
        line(stack, row(label("Lịch sử điểm", 17, INK), more), 40);
        if (info.history().isEmpty()) line(stack, label("Chưa có giao dịch điểm.", 14, GRAY), 40);
        for (Object[] r : info.history().stream().limit(3).toList()) {
            int n = (Integer) r[2];
            boolean pos = n > 0;
            JPanel text = box(new GridLayout(2, 1), null, 0);
            text.add(
                    label(
                            (pos ? "Tích điểm" : "Đổi điểm") + String.format("   •   HD%03d", r[1]),
                            14,
                            INK));
            text.add(label(DATE.format(((java.sql.Timestamp) r[0]).toLocalDateTime()), 12, GRAY));
            JPanel item =
                    row(
                            text,
                            label(
                                    (pos ? "+" : "") + digits(n),
                                    16,
                                    pos ? GREEN : new Color(0xa86309)));
            JPanel sign = box(new GridBagLayout(), pos ? MINT : new Color(0xfff1d7), 8);
            sign.add(label(pos ? "+" : "−", 18, pos ? GREEN : new Color(0xa86309)));
            item.add(sign, BorderLayout.WEST);
            line(stack, item, 46);
        }
        JPanel wrap = box(new BorderLayout(), WHITE, 0);
        wrap.add(stack, BorderLayout.NORTH);
        JScrollPane sc = scroll(wrap);
        sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        panel(sc);
    }

    private void history(KhachHang k, List<Object[]> rows) {
        DefaultTableModel m =
                new DefaultTableModel(new String[] {"Thời gian", "Hóa đơn", "Điểm", "Ghi chú"}, 0) {
                    public boolean isCellEditable(int r, int c) {
                        return false;
                    }
                };
        for (Object[] r : rows) m.addRow(r);
        JTable t = new JTable(m);
        t.setRowHeight(36);
        t.getColumnModel().getColumn(0).setPreferredWidth(190);
        t.getColumnModel().getColumn(3).setPreferredWidth(220);
        t.setPreferredScrollableViewportSize(new Dimension(640, 300));
        ThongBaoDialog.showMessageDialog(
                this, scroll(t), "Lịch sử điểm • " + k.getHoTen(), JOptionPane.PLAIN_MESSAGE);
    }

    private void edit(KhachHang k) {
        if (loading) return;
        JTextField name = new JTextField(k == null ? "" : k.getHoTen(), 26),
                phone = new JTextField(k == null ? "" : k.getSoDienThoai()),
                email = new JTextField(k == null ? "" : k.getEmail()),
                addr = new JTextField(k == null ? "" : k.getDiaChi());
        Object[] form = {"Họ tên *", name, "Điện thoại", phone, "Email", email, "Địa chỉ", addr};
        Object[] buttons =
                k == null
                        ? new String[] {"Thêm mới", "Hủy"}
                        : util.PhanQuyen.quanLy()
                                ? new String[] {"Cập nhật", "Hủy", "Xóa"}
                                : new String[] {"Cập nhật", "Hủy"};
        while (true) {
            int choice =
                    ThongBaoDialog.showOptionDialog(
                            this,
                            form,
                            k == null ? "Thêm khách hàng" : "Chỉnh sửa " + k.getMaHienThi(),
                            JOptionPane.DEFAULT_OPTION,
                            JOptionPane.PLAIN_MESSAGE,
                            null,
                            buttons,
                            buttons[0]);
            if (choice == 2 && k != null) {
                if (ThongBaoDialog.showConfirmDialog(
                                this,
                                "Xóa " + k.getHoTen() + " (" + k.getMaHienThi() + ")?",
                                "Xác nhận xóa",
                                JOptionPane.YES_NO_OPTION)
                        == JOptionPane.YES_OPTION)
                    write(
                            () -> {
                                service.xoa(k);
                                return null;
                            },
                            0,
                            true);
                return;
            }
            if (choice != 0) return;
            KhachHang v = new KhachHang();
            if (k != null) v.setMaKhachHang(k.getMaKhachHang());
            v.setHoTen(name.getText());
            v.setSoDienThoai(phone.getText());
            v.setEmail(email.getText());
            v.setDiaChi(addr.getText());
            try {
                service.kiemTra(v);
            } catch (IllegalArgumentException ex) {
                ThongBaoDialog.showMessageDialog(this, ex.getMessage());
                continue;
            }
            write(
                    () -> {
                        service.luu(v);
                        return null;
                    },
                    v.getMaKhachHang(),
                    true);
            return;
        }
    }

    private void write(Callable<Void> action, int wanted, boolean reset) {
        if (loading) return;
        loading = true;
        reload.setEnabled(false);
        message("Đang lưu…", GRAY);
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                return action.call();
            }

            protected void done() {
                loading = false;
                reload.setEnabled(true);
                try {
                    get();
                    if (reset) {
                        search.setText("");
                        filter.setSelectedIndex(0);
                    }
                } catch (Exception ex) {
                    ThongBaoDialog.showMessageDialog(
                            KhachHangPanel.this,
                            error(ex),
                            "Chưa lưu được",
                            JOptionPane.WARNING_MESSAGE);
                }
                refresh(wanted);
            }
        }.execute();
    }
}
