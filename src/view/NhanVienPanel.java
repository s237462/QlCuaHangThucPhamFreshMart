package view;

import dao.NhanVienDAO.DuLieu;

import model.*;

import service.NhanVienService;

import java.awt.*;
import java.awt.event.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class NhanVienPanel extends JPanel {
    static final Color G = new Color(0x087857),
            D = new Color(0x193c34),
            M = new Color(0x607671),
            BG = new Color(0xf1f6f4),
            W = Color.WHITE,
            RED = new Color(0xac3932);
    static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    static JPanel box(LayoutManager layout, Color bg, int pad) {
        var p = new JPanel(layout);
        p.setOpaque(bg != null);
        if (bg != null) {
            p.setBackground(bg);
            p.putClientProperty("FlatLaf.style", "arc: 18");
        }
        p.setBorder(new EmptyBorder(pad, pad, pad, pad));
        return p;
    }

    static JPanel row(Component left, Component right) {
        var p = box(new BorderLayout(10, 0), null, 0);
        p.add(left);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    static JLabel text(String s, int size, Color color) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    static JButton btn(String s, Color bg, Color fg, Runnable run) {
        var b = new JButton(s);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setMargin(new Insets(9, 12, 9, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> run.run());
        return b;
    }

    static JScrollPane scroll(Component c) {
        var sc = new JScrollPane(c);
        sc.setBorder(null);
        sc.getViewport().setBackground(W);
        sc.getVerticalScrollBar().setUnitIncrement(18);
        return sc;
    }

    private final NhanVienService service = new NhanVienService();
    private DuLieu data = new DuLieu(List.of(), List.of());
    private List<NhanVien> rows = List.of();
    private final JTextField search = new JTextField();
    private final JComboBox<Object> role = new JComboBox<>();
    private final JLabel status = text(" ", 13, M);
    private final JToggleButton[] tabs = new JToggleButton[3];
    private int tab;
    private boolean desc = true, busy;
    private final DefaultTableModel m =
            new DefaultTableModel(
                    new String[] {
                        "Nhân viên",
                        "Chức vụ",
                        "Điện thoại",
                        "Ngày vào làm",
                        "Trạng thái",
                        "Thao tác"
                    },
                    0) {
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable table = new JTable(m);
    private final JButton sort = btn("Ngày vào làm ↓", BG, D, this::sort);

    private void sort() {
        desc = !desc;
        sort.setText(desc ? "Ngày vào làm ↓" : "Ngày vào làm ↑");
        filter();
    }

    public NhanVienPanel() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(new EmptyBorder(20, 22, 20, 22));
        var body = box(new BorderLayout(0, 18), W, 24);
        add(body);
        var top = box(new BorderLayout(0, 16), null, 0);
        top.add(
                row(
                        text("Danh sách nhân viên", 24, D),
                        btn("+  Thêm nhân viên", G, W, () -> edit(null))),
                BorderLayout.NORTH);
        var strip = box(new FlowLayout(FlowLayout.LEFT, 12, 0), null, 0);
        var group = new ButtonGroup();
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            var b = new JToggleButton(new String[] {"Tất cả", "Đang làm việc", "Đã nghỉ việc"}[i]);
            tabs[i] = b;
            b.setContentAreaFilled(false);
            b.setFont(new Font("Segoe UI", Font.BOLD, 15));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            group.add(b);
            strip.add(b);
            b.addActionListener(
                    e -> {
                        tab = idx;
                        filter();
                    });
        }
        tabs[0].setSelected(true);
        top.add(strip);
        search.putClientProperty(
                "JTextField.placeholderText", "Tìm tên, mã nhân viên, số điện thoại hoặc email…");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setPreferredSize(new Dimension(240, 44));
        role.setPreferredSize(new Dimension(180, 42));
        role.addItem("Tất cả chức vụ");
        var reload = btn("↻", BG, G, () -> load(null));
        reload.setFont(new Font("Dialog", Font.BOLD, 18));
        reload.setToolTipText("Tải lại");
        top.add(row(search, row(role, row(sort, reload))), BorderLayout.SOUTH);
        body.add(top, BorderLayout.NORTH);
        body.add(status, BorderLayout.SOUTH);
        table.setShowGrid(false);
        table.setRowHeight(67);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 46));
        table.getTableHeader().setBackground(new Color(0xeaf3ef));
        table.getTableHeader().setForeground(D);
        int[] widths = {285, 145, 155, 150, 145, 140};
        for (int i = 0; i < 6; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean sel, boolean f, int r, int c) {
                        super.getTableCellRendererComponent(t, v, sel, false, r, c);
                        var n = rows.get(r);
                        setBackground(sel ? new Color(0xdef5e9) : W);
                        setForeground(c == 5 ? G : c == 4 ? n.dangLam() ? G : M : D);
                        setHorizontalAlignment(c == 0 ? LEFT : CENTER);
                        setFont(
                                t.getFont()
                                        .deriveFont(c == 0 || c > 3 ? Font.BOLD : Font.PLAIN, 15f));
                        setBorder(
                                BorderFactory.createCompoundBorder(
                                        BorderFactory.createMatteBorder(
                                                0,
                                                sel && c == 0 ? 4 : 0,
                                                1,
                                                0,
                                                sel ? G : new Color(0xe1ebe7)),
                                        new EmptyBorder(0, 9, 0, 9)));
                        setIcon(null);
                        setToolTipText(v.toString());
                        if (c == 0) {
                            setText(
                                    "<html>"
                                            + n.ten().replace("&", "&amp;").replace("<", "&lt;")
                                            + "<br><font color='#526e62' size='3'>"
                                            + n.ma()
                                            + "</font></html>");
                            setIcon(avatar(n, 42));
                            setIconTextGap(13);
                        }
                        return this;
                    }
                });
        var sc = scroll(table);
        sc.getViewport()
                .addChangeListener(
                        e -> {
                            int mode =
                                    sc.getViewport().getWidth() < 940
                                            ? JTable.AUTO_RESIZE_OFF
                                            : JTable.AUTO_RESIZE_ALL_COLUMNS;
                            if (mode != table.getAutoResizeMode()) table.setAutoResizeMode(mode);
                        });
        body.add(sc);
        table.addMouseListener(
                new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        int r = table.rowAtPoint(e.getPoint());
                        if (r >= 0
                                && SwingUtilities.isLeftMouseButton(e)
                                && (table.columnAtPoint(e.getPoint()) == 5
                                        || e.getClickCount() == 2)) open(rows.get(r));
                    }
                });
        table.addMouseMotionListener(
                new MouseMotionAdapter() {
                    public void mouseMoved(MouseEvent e) {
                        table.setCursor(
                                Cursor.getPredefinedCursor(
                                        table.columnAtPoint(e.getPoint()) == 5
                                                ? Cursor.HAND_CURSOR
                                                : Cursor.DEFAULT_CURSOR));
                    }
                });
        table.registerKeyboardAction(
                e -> {
                    if (table.getSelectedRow() >= 0) open(rows.get(table.getSelectedRow()));
                },
                KeyStroke.getKeyStroke("ENTER"),
                WHEN_FOCUSED);
        role.addActionListener(e -> filter());
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void changedUpdate(DocumentEvent e) {
                                filter();
                            }

                            public void insertUpdate(DocumentEvent e) {
                                filter();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                filter();
                            }
                        });
        addHierarchyListener(
                e -> {
                    if (isShowing() && (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
                        load(null);
                });
        filter();
    }

    static Icon avatar(NhanVien n, int size) {
        String[] parts = n.ten().strip().split("\\s+");
        String letters =
                n.ten().isBlank()
                        ? "?"
                        : (parts[0].substring(0, 1)
                                        + (parts.length > 1
                                                ? parts[parts.length - 1].substring(0, 1)
                                                : ""))
                                .toUpperCase(Locale.ROOT);
        return new Icon() {
            public int getIconWidth() {
                return size;
            }

            public int getIconHeight() {
                return size;
            }

            public void paintIcon(Component c, Graphics g, int x, int y) {
                var d = (Graphics2D) g.create();
                d.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                d.setColor(
                        new Color(
                                new int[] {0xe0eeff, 0xdef5e9, 0xf6ead7, 0xeee8fc}
                                        [Math.floorMod(n.id(), 4)]));
                d.fillOval(x, y, size, size);
                d.setFont(new Font("Segoe UI", Font.BOLD, size / 3));
                d.setColor(D);
                d.drawString(
                        letters,
                        x + (size - d.getFontMetrics().stringWidth(letters)) / 2,
                        y + size / 2 + size / 8);
                d.dispose();
            }
        };
    }

    private static String norm(String s) {
        return java.text.Normalizer.normalize(
                        s.toLowerCase(Locale.ROOT).replace('đ', 'd'), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("\\s+", "");
    }

    void showData(DuLieu d) {
        data = d;
        Object old = role.getSelectedItem();
        role.removeAllItems();
        role.addItem("Tất cả chức vụ");
        for (var v : d.chucVu()) role.addItem(v);
        if (d.chucVu().contains(old)) role.setSelectedItem(old);
        filter();
    }

    private void filter() {
        for (int i = 0; i < 3; i++) {
            tabs[i].setForeground(i == tab ? G : M);
            tabs[i].setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 3, 0, i == tab ? G : W),
                            new EmptyBorder(10, 9, 10, 9)));
        }
        String q = norm(search.getText());
        Object cv = role.getSelectedItem();
        var order = Comparator.comparing(NhanVien::vaoLam).thenComparingInt(NhanVien::id);
        rows =
                data.ds().stream()
                        .filter(
                                v ->
                                        (tab == 0 || v.dangLam() == (tab == 1))
                                                && (!(cv instanceof ChucVu)
                                                        || cv.equals(v.chucVu()))
                                                && norm(v.ma() + " " + v.ten() + " " + v.sdt() + " "
                                                                + v.email())
                                                        .contains(q))
                        .sorted(desc ? order.reversed() : order)
                        .toList();
        table.clearSelection();
        m.setRowCount(0);
        for (var v : rows)
            m.addRow(
                    new Object[] {
                        v.ten(),
                        v.chucVu().ten(),
                        v.sdt().isBlank() ? "—" : v.sdt(),
                        DATE.format(v.vaoLam()),
                        v.dangLam() ? "●  Đang làm" : "●  Đã nghỉ",
                        "Xem hồ sơ  ›"
                    });
        status.setText("Hiển thị " + rows.size() + " / " + data.ds().size() + " nhân viên");
    }

    static String error(Throwable e) {
        if (e instanceof java.sql.SQLException s) {
            if (s.getErrorCode() == 2601
                    || s.getErrorCode() == 2627
                    || "23505".equals(s.getSQLState())) return "Số điện thoại đã được sử dụng.";
            if (s.getErrorCode() == 547 || "23503".equals(s.getSQLState()))
                return "Hồ sơ có dữ liệu liên quan. Kiểm tra chức vụ hoặc dùng Cho nghỉ việc thay"
                           + " vì xóa.";
        }
        return Objects.toString(e.getMessage(), "Không thể xử lý yêu cầu.");
    }

    private void load(Callable<Void> change) {
        if (busy) return;
        busy = true;
        status.setText("Đang xử lý…");
        new SwingWorker<DuLieu, Void>() {
            boolean saved;

            protected DuLieu doInBackground() throws Exception {
                if (change != null) {
                    change.call();
                    saved = true;
                }
                return service.tai();
            }

            protected void done() {
                busy = false;
                try {
                    DuLieu d = get();
                    if (change != null) {
                        search.setText("");
                        tab = 0;
                        tabs[0].setSelected(true);
                        role.setSelectedIndex(0);
                    }
                    showData(d);
                } catch (Exception ex) {
                    status.setText(saved ? "Đã ghi. Hãy tải lại." : "Chưa hoàn tất. Hãy tải lại.");
                    ThongBaoDialog.showMessageDialog(
                            NhanVienPanel.this,
                            error(ex.getCause() == null ? ex : ex.getCause()),
                            "Nhân viên",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void edit(NhanVien n) {
        if (!busy && NhanVienDialog.mo(this, n, data.chucVu(), service)) load(() -> null);
    }

    private void open(NhanVien n) {
        if (busy) return;
        int action = NhanVienDialog.hoSo(this, n);
        if (action == 1) edit(n);
        if (action == 2 || action == 3) {
            String msg =
                    action == 3
                            ? "Xóa vĩnh viễn hồ sơ này?"
                            : n.dangLam()
                                    ? "Cho nghỉ việc và khóa tài khoản nếu có?"
                                    : "Khôi phục làm việc? Tài khoản đã khóa sẽ không tự mở.";
            if (ThongBaoDialog.showConfirmDialog(
                            this,
                            msg,
                            n.ma() + " • " + n.ten(),
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE)
                    == JOptionPane.YES_OPTION)
                load(
                        () -> {
                            if (action == 3) service.xoa(n);
                            else service.doi(n);
                            return null;
                        });
        }
    }
}
