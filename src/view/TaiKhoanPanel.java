package view;

import static view.NhanVienPanel.*;

import model.TaiKhoan;

import service.TaiKhoanService;

import util.*;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class TaiKhoanPanel extends JPanel {
    private final TaiKhoanService service = new TaiKhoanService();
    private final JTextField search = new JTextField();
    private final JComboBox<String> role =
            new JComboBox<>(new String[] {"Tất cả chức vụ", "Quản lý", "Nhân viên"});
    private final JComboBox<String> state =
            new JComboBox<>(new String[] {"Tất cả trạng thái", "Hoạt động", "Đã khóa"});
    private final JLabel count = text(" ", 14, M);
    private final JButton create = btn("+  Tạo tài khoản", G, W, () -> addAccount(null));
    private final JButton[] tabs = new JButton[3];
    private final DefaultTableModel m =
            new DefaultTableModel() {
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable table = new JTable(m);
    private List<TaiKhoan> all = List.of(), rows = List.of();
    private int tab;
    private boolean busy;

    public TaiKhoanPanel() {
        if (!PhanQuyen.quanLy())
            throw new SecurityException("Chỉ quản lý được mở trang tài khoản.");
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(new javax.swing.border.EmptyBorder(20, 22, 20, 22));
        var body = box(new BorderLayout(0, 18), W, 25);
        add(body);
        var top = box(new BorderLayout(0, 15), null, 0);
        top.add(row(text("Quản lý tài khoản", 24, D), create), BorderLayout.NORTH);
        var strip = box(new FlowLayout(FlowLayout.LEFT, 14, 0), null, 0);
        for (int i = 0; i < 3; i++) {
            int idx = i;
            var b =
                    btn(
                            new String[] {"Tài khoản", "Chưa có tài khoản", "Quyền theo chức vụ"}
                                    [i],
                            W,
                            D,
                            () -> {
                                tab = idx;
                                search.setText("");
                                filter();
                            });
            tabs[i] = b;
            b.setContentAreaFilled(false);
            strip.add(b);
        }
        top.add(strip);
        search.putClientProperty(
                "JTextField.placeholderText", "Tìm tên đăng nhập, mã hoặc tên nhân viên…");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setPreferredSize(new Dimension(220, 44));
        JButton reload = btn("↻", BG, G, () -> load(null));
        reload.setFont(new Font("Dialog", Font.BOLD, 19));
        reload.setToolTipText("Tải lại");
        top.add(row(search, row(role, row(state, reload))), BorderLayout.SOUTH);
        body.add(top, BorderLayout.NORTH);
        table.setRowHeight(65);
        table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(BG);
        table.getTableHeader().setPreferredSize(new Dimension(0, 45));
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object value, boolean sel, boolean focus, int r, int c) {
                        super.getTableCellRendererComponent(t, value, sel, false, r, c);
                        setBackground(sel ? new Color(0xdff5eb) : W);
                        setForeground(D);
                        setToolTipText(value.toString());
                        setHorizontalAlignment(c == 0 ? LEFT : CENTER);
                        setBorder(new javax.swing.border.EmptyBorder(2, 10, 2, 10));
                        setFont(t.getFont().deriveFont(c == 0 ? Font.BOLD : Font.PLAIN, 14f));
                        if (tab != 2) {
                            var v = rows.get(r);
                            if (c == 0)
                                setText(
                                        "<html>"
                                                + v.hoTen()
                                                        .replace("&", "&amp;")
                                                        .replace("<", "&lt;")
                                                + "<br><font color='#526e62' size='3'>"
                                                + v.ma()
                                                + "</font></html>");
                            if (c == 4) setForeground(v.hopLe() ? G : v.id() == 0 ? M : RED);
                            if (c == 5) {
                                setForeground(G);
                                setFont(t.getFont().deriveFont(Font.BOLD));
                            }
                        } else if (c == 2) setForeground(value.equals("Không truy cập") ? M : G);
                        return this;
                    }
                });
        table.addMouseListener(
                new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        if (SwingUtilities.isLeftMouseButton(e)
                                && (table.columnAtPoint(e.getPoint()) == 5
                                        || e.getClickCount() == 2))
                            manage(table.rowAtPoint(e.getPoint()));
                    }
                });
        table.registerKeyboardAction(
                e -> manage(table.getSelectedRow()), KeyStroke.getKeyStroke("ENTER"), WHEN_FOCUSED);
        var sc = scroll(table);
        sc.getViewport()
                .addChangeListener(
                        e -> {
                            int mode =
                                    sc.getViewport().getWidth() < 920
                                            ? JTable.AUTO_RESIZE_OFF
                                            : JTable.AUTO_RESIZE_ALL_COLUMNS;
                            if (mode != table.getAutoResizeMode()) table.setAutoResizeMode(mode);
                        });
        body.add(sc);
        var foot = box(new BorderLayout(0, 12), null, 0);
        foot.add(count, BorderLayout.NORTH);
        var note = box(new BorderLayout(), BG, 13);
        note.add(text("Quyền truy cập được xác định theo chức vụ trong hồ sơ nhân viên.", 14, G));
        foot.add(note);
        body.add(foot, BorderLayout.SOUTH);
        role.addActionListener(e -> filter());
        state.addActionListener(e -> filter());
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

    private String norm(String s) {
        return java.text.Normalizer.normalize(
                        s.toLowerCase(Locale.ROOT).replace('đ', 'd'), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private void filter() {
        for (int i = 0; i < 3; i++) {
            tabs[i].setForeground(i == tab ? G : M);
            tabs[i].setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 3, 0, i == tab ? G : W),
                            new javax.swing.border.EmptyBorder(9, 7, 9, 7)));
        }
        state.setVisible(tab == 0);
        role.setVisible(tab != 2);
        search.putClientProperty(
                "JTextField.placeholderText",
                tab == 2 ? "Tìm chức năng…" : "Tìm tên đăng nhập, mã hoặc tên nhân viên…");
        m.setRowCount(0);
        String q = norm(search.getText().strip());
        if (tab == 2) {
            m.setColumnIdentifiers(new String[] {"Chức năng", "Quản lý", "Nhân viên"});
            table.setRowHeight(43);
            for (String key : PhanQuyen.TRANG)
                if (norm(key).contains(q))
                    m.addRow(
                            new Object[] {
                                key,
                                Set.of("Thống kê", "Cài đặt").contains(key)
                                        ? "Đang phát triển"
                                        : "Được truy cập",
                                PhanQuyen.quyenNV(key)
                            });
            m.addRow(new Object[] {"Đổi mật khẩu cá nhân", "Được phép", "Được phép"});
            count.setText("Quyền được áp dụng theo vai trò, không chỉnh riêng từng tài khoản.");
            return;
        }
        table.setRowHeight(65);
        m.setColumnIdentifiers(
                new String[] {
                    "Nhân viên", "Tên đăng nhập", "Chức vụ", "Ngày tạo", "Trạng thái", "Thao tác"
                });
        int[] widths = {245, 175, 128, 137, 160, 150};
        for (int i = 0; i < 6; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        rows =
                all.stream()
                        .filter(
                                v ->
                                        (tab == 0 ? v.id() > 0 : v.id() == 0 && v.lam())
                                                && (role.getSelectedIndex() == 0
                                                        || v.vaiTro()
                                                                .equals(role.getSelectedItem()))
                                                && (tab != 0
                                                        || state.getSelectedIndex() == 0
                                                        || v.hopLe()
                                                                == (state.getSelectedIndex() == 1))
                                                && norm(v.hoTen() + " " + v.ten() + " " + v.ma())
                                                        .contains(q))
                        .toList();
        for (var a : rows)
            m.addRow(
                    new Object[] {
                        a.hoTen(),
                        a.id() == 0 ? "—" : a.ten(),
                        a.vaiTro(),
                        a.ngay() == null ? "—" : DATE.format(a.ngay()),
                        a.id() == 0
                                ? "Chưa cấp"
                                : !a.lam()
                                        ? "Đã nghỉ việc"
                                        : a.hopLe() ? "● Hoạt động" : "● Đã khóa",
                        a.id() == 0 ? "Tạo tài khoản ›" : "Quản lý ›"
                    });
        long active = rows.stream().filter(TaiKhoan::hopLe).count();
        count.setText(
                tab == 0
                        ? rows.size()
                                + " tài khoản   •   "
                                + active
                                + " hoạt động   •   "
                                + (rows.size() - active)
                                + " không hoạt động"
                        : rows.size() + " nhân viên chưa được cấp tài khoản");
    }

    void display(List<TaiKhoan> list) {
        all = list;
        filter();
    }

    private void addAccount(TaiKhoan selected) {
        if (busy) return;
        var list =
                all.stream()
                        .filter(
                                a ->
                                        a.id() == 0
                                                && a.lam()
                                                && Set.of("Quản lý", "Nhân viên")
                                                        .contains(a.vaiTro()))
                        .toList();
        if (TaiKhoanDialog.create(this, list, selected)) {
            tab = 0;
            search.setText("");
            state.setSelectedIndex(0);
            role.setSelectedIndex(0);
            load(null);
        }
    }

    private void manage(int r) {
        if (busy || tab == 2 || r < 0) return;
        var a = rows.get(r);
        if (a.id() == 0) {
            addAccount(a);
            return;
        }
        if (a.id() == Session.user().id()) {
            DoiMatKhauDialog.mo(this, a);
            return;
        }
        if (!a.lam()) {
            ThongBaoDialog.showMessageDialog(
                    this, "Nhân viên đã nghỉ việc. Hãy kiểm tra hồ sơ trước.");
            return;
        }
        String op = a.bat() ? "Khóa tài khoản" : "Mở khóa";
        int option =
                ThongBaoDialog.showOptionDialog(
                        this,
                        a + " • " + a.vaiTro(),
                        a.ten(),
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.PLAIN_MESSAGE,
                        null,
                        new String[] {op, "Đặt lại mật khẩu", "Đóng"},
                        "Đóng");
        if (option == 0
                && ThongBaoDialog.showConfirmDialog(
                                this,
                                op + " " + a.ten() + "?",
                                "Xác nhận",
                                JOptionPane.YES_NO_OPTION)
                        == JOptionPane.YES_OPTION) load(a);
        if (option == 1) DoiMatKhauDialog.mo(this, a);
    }

    private void load(TaiKhoan change) {
        if (busy) return;
        busy = true;
        create.setEnabled(false);
        count.setText("Đang xử lý…");
        new SwingWorker<List<TaiKhoan>, Void>() {
            protected List<TaiKhoan> doInBackground() throws Exception {
                if (change != null) service.status(change);
                return service.list();
            }

            protected void done() {
                busy = false;
                create.setEnabled(true);
                try {
                    display(get());
                } catch (Exception ex) {
                    count.setText(TaiKhoanDialog.error(ex.getCause()));
                }
            }
        }.execute();
    }
}
