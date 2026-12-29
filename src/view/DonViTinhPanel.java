package view;

import model.DonViTinh;

import service.DonViTinhService;

import util.Session;

import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;

@SuppressWarnings("serial")
public class DonViTinhPanel extends JPanel {
    private static final Color GREEN = new Color(0x087857),
            DARK = new Color(0x193c34),
            MUTED = new Color(0x607671),
            BG = new Color(0xf0f5f3),
            LINE = new Color(0xdfe9e4),
            WHITE = Color.WHITE;
    private final Session session = Session.get();
    private final DonViTinhService service = new DonViTinhService();
    private ArrayList<DonViTinh> data = new ArrayList<>();
    private final JTextField search = new JTextField();
    private final JComboBox<String> status =
            new JComboBox<>(new String[] {"Tất cả trạng thái", "Hoạt động", "Ngừng hoạt động"});
    private final JComboBox<String> sort =
            new JComboBox<>(
                    new String[] {"Dùng nhiều nhất", "Dùng ít nhất", "Tên A – Z", "Mã tăng dần"});
    private final JButton addUnit = button("+  Thêm đơn vị tính"), reload = button("Tải lại");
    private final JPanel rows = new JPanel();
    private final JScrollPane scroll = new JScrollPane(rows);
    private final JLabel count = label("", 14, false), summary = label("", 14, false);
    private boolean busy;

    public DonViTinhPanel() {
        if (!util.PhanQuyen.quanLy())
            throw new SecurityException("Chỉ quản lý được mở Đơn vị tính.");
        setLayout(new BorderLayout(0, 20));
        setBackground(BG);
        setBorder(new EmptyBorder(22, 24, 24, 24));
        JPanel top = area(new BorderLayout());
        top.add(label("Mức sử dụng đơn vị tính", 23, true));
        addUnit.setBackground(GREEN);
        addUnit.setForeground(WHITE);
        addUnit.setPreferredSize(new Dimension(196, 46));
        top.add(addUnit, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        JPanel body = new RoundedPanel(20);
        body.setBackground(WHITE);
        body.setLayout(new BorderLayout(0, 17));
        body.setBorder(new EmptyBorder(20, 20, 16, 20));
        add(body);
        JPanel tools = area(new BorderLayout(12, 0));
        search.putClientProperty("JTextField.placeholderText", "Tìm mã hoặc tên đơn vị tính…");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setPreferredSize(new Dimension(120, 44));
        tools.add(search);
        JPanel options = area(new BorderLayout(10, 0));
        status.setPreferredSize(new Dimension(175, 44));
        sort.setPreferredSize(new Dimension(168, 44));
        reload.setPreferredSize(new Dimension(94, 44));
        options.add(status, BorderLayout.WEST);
        options.add(sort);
        options.add(reload, BorderLayout.EAST);
        tools.add(options, BorderLayout.EAST);
        body.add(tools, BorderLayout.NORTH);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBackground(WHITE);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(32);
        JPanel head = line(44);
        head.setBackground(new Color(0xedf5f1));
        for (String s : new String[] {"Đơn vị tính", "Sản phẩm sử dụng", "Trạng thái", "Thao tác"})
            head.add(label(s, 13, true));
        scroll.setColumnHeaderView(head);
        body.add(scroll);
        JPanel foot = area(new BorderLayout());
        foot.add(count);
        foot.add(summary, BorderLayout.EAST);
        summary.setForeground(MUTED);
        body.add(foot, BorderLayout.SOUTH);
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                refresh();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                refresh();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                refresh();
                            }
                        });
        status.addActionListener(e -> refresh());
        sort.addActionListener(e -> refresh());
        reload.addActionListener(e -> taiDuLieu());
        addUnit.addActionListener(e -> edit(null, ""));
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        taiDuLieu();
                });
    }

    private static JPanel area(LayoutManager l) {
        JPanel p = new JPanel(l);
        p.setOpaque(false);
        return p;
    }

    private static JLabel label(String s, int size, boolean bold) {
        JLabel l = new JLabel(s);
        l.putClientProperty("html.disable", true);
        l.setForeground(DARK);
        l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        return l;
    }

    private static JButton button(String s) {
        JButton b = new JButton(s);
        b.setBackground(WHITE);
        b.setForeground(GREEN);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JPanel line(int height) {
        JPanel p = new JPanel(new GridLayout(1, 4, 12, 0));
        p.setBackground(WHITE);
        p.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                        new EmptyBorder(0, 12, 0, 12)));
        p.setPreferredSize(new Dimension(650, height));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        p.setMinimumSize(new Dimension(650, height));
        return p;
    }

    private static String norm(String s) {
        return Normalizer.normalize(
                        s.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private void refresh() {
        String q = norm(search.getText().strip());
        int k = status.getSelectedIndex();
        Comparator<DonViTinh> usage = Comparator.comparingInt(DonViTinh::getSoSanPham);
        Comparator<DonViTinh> order =
                switch (sort.getSelectedIndex()) {
                    case 1 -> usage;
                    case 2 -> Comparator.comparing(d -> norm(d.getTenDonViTinh()));
                    case 3 -> Comparator.comparingInt(DonViTinh::getMaDonViTinh);
                    default -> usage.reversed();
                };
        var visible =
                data.stream()
                        .filter(d -> k == 0 || d.isTrangThai() == (k == 1))
                        .filter(d -> norm(d.getMaHienThi() + " " + d.getTenDonViTinh()).contains(q))
                        .sorted(order.thenComparingInt(DonViTinh::getMaDonViTinh))
                        .toList();
        int max = data.stream().mapToInt(DonViTinh::getSoSanPham).max().orElse(0);
        rows.removeAll();
        for (var d : visible) rows.add(row(d, Math.max(1, max)));
        if (visible.isEmpty()) {
            JLabel empty =
                    label(
                            data.isEmpty()
                                    ? "Chưa có đơn vị tính."
                                    : "Không tìm thấy đơn vị tính phù hợp.",
                            14,
                            false);
            empty.setBorder(new EmptyBorder(24, 12, 12, 0));
            rows.add(empty);
        }
        long active = visible.stream().filter(DonViTinh::isTrangThai).count();
        count.setText(visible.size() + " / " + data.size() + " đơn vị tính");
        summary.setText(
                active + " đang hoạt động   ·   " + (visible.size() - active) + " ngừng hoạt động");
        rows.revalidate();
        rows.repaint();
        scroll.getViewport().setViewPosition(new Point());
    }

    private JPanel row(DonViTinh d, int max) {
        JPanel r = line(64);
        boolean on = d.isTrangThai();
        JPanel unit = area(new BorderLayout(10, 0));
        JLabel name = label(d.getTenDonViTinh(), 15, true);
        name.setForeground(GREEN);
        name.setToolTipText(d.getTenDonViTinh());
        unit.add(name);
        JLabel id = label(d.getMaHienThi(), 13, false);
        id.setForeground(MUTED);
        id.setBorder(new EmptyBorder(0, 0, 0, 12));
        unit.add(id, BorderLayout.EAST);
        r.add(unit);
        JPanel usage = area(new BorderLayout(10, 0));
        usage.setBorder(new EmptyBorder(0, 0, 0, 12));
        int n = d.getSoSanPham();
        JProgressBar bar = new JProgressBar(0, max);
        bar.setValue(n);
        bar.setForeground(new Color(0x189773));
        bar.setBackground(new Color(0xeaf1ee));
        bar.setBorder(null);
        bar.setToolTipText(n + " sản phẩm dùng " + d.getTenDonViTinh());
        JPanel middle = area(new GridLayout(1, 1));
        middle.setBorder(new EmptyBorder(27, 0, 27, 0));
        middle.add(bar);
        usage.add(middle);
        usage.add(label("" + n, 14, true), BorderLayout.EAST);
        r.add(usage);
        JPanel badge = area(new FlowLayout(FlowLayout.LEFT, 0, 16));
        RoundedPanel pill = new RoundedPanel(30);
        pill.setLayout(new BorderLayout());
        pill.setBackground(on ? new Color(0xe1f6ea) : BG);
        JLabel state = label(on ? "Hoạt động" : "Ngừng hoạt động", 13, true);
        state.setForeground(on ? GREEN : MUTED);
        state.setHorizontalAlignment(SwingConstants.CENTER);
        pill.setPreferredSize(new Dimension(145, 31));
        pill.add(state);
        badge.add(pill);
        r.add(badge);
        JPanel actions = area(new FlowLayout(FlowLayout.LEFT, 0, 14));
        JButton editBtn = button("Chỉnh sửa"), more = button("•••");
        for (JButton b : new JButton[] {editBtn, more}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            b.setPreferredSize(new Dimension(b == more ? 40 : 100, 35));
            b.setEnabled(!busy);
            actions.add(b);
        }
        more.setToolTipText("Đổi trạng thái hoặc xóa");
        more.setForeground(MUTED);
        editBtn.addActionListener(e -> edit(d, d.getTenDonViTinh()));
        more.addActionListener(e -> menu(d).show(more, 0, more.getHeight()));
        r.add(actions);
        return r;
    }

    private JPopupMenu menu(DonViTinh d) {
        JPopupMenu menu = new JPopupMenu();
        String action = d.isTrangThai() ? "Ngừng hoạt động" : "Khôi phục";
        JMenuItem toggle = menu.add(action), del = menu.add("Xóa");
        del.setEnabled(d.getSoSanPham() == 0);
        del.setForeground(new Color(0xb04443));
        if (!del.isEnabled()) del.setToolTipText("Đang có sản phẩm sử dụng đơn vị tính này.");
        toggle.addActionListener(e -> confirm(d, action, false));
        del.addActionListener(e -> confirm(d, "Xóa", true));
        return menu;
    }

    private void confirm(DonViTinh d, String action, boolean delete) {
        if (busy || !Session.active(session) || delete && d.getSoSanPham() > 0) return;
        String message =
                action
                        + " đơn vị tính "
                        + d.getMaHienThi()
                        + " – "
                        + d.getTenDonViTinh()
                        + "?"
                        + (delete
                                ? "\nThao tác này không thể hoàn tác."
                                : "\nTrạng thái các sản phẩm vẫn giữ nguyên.");
        if (ThongBaoDialog.showConfirmDialog(
                        this,
                        message,
                        delete ? "Xác nhận xóa" : "Xác nhận",
                        JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION) execute(delete ? "delete" : "toggle", d);
    }

    private void edit(DonViTinh old, String value) {
        JTextField field = new JTextField(value);
        field.putClientProperty("JTextField.placeholderText", "Ví dụ: kg, Hộp, Chai");
        String hint = "Tên đơn vị tính * (tối đa 30 ký tự)";
        while (!busy && Session.active(session)) {
            String title = old == null ? "Thêm đơn vị tính" : "Chỉnh sửa " + old.getMaHienThi();
            if (ThongBaoDialog.showOptionDialog(
                            this,
                            new Object[] {hint, field},
                            title,
                            JOptionPane.DEFAULT_OPTION,
                            JOptionPane.QUESTION_MESSAGE,
                            null,
                            new String[] {"Lưu", "Hủy"},
                            "Hủy")
                    != 0) return;
            String name = field.getText().strip();
            if (name.isBlank() || name.length() > 30) {
                hint =
                        name.isBlank()
                                ? "Vui lòng nhập tên đơn vị tính."
                                : "Tên đơn vị tính tối đa 30 ký tự.";
                continue;
            }
            DonViTinh item = new DonViTinh();
            if (old != null) item.setMaDonViTinh(old.getMaDonViTinh());
            item.setTenDonViTinh(name);
            execute("save", item);
            return;
        }
    }

    public void taiDuLieu() {
        execute("load", null);
    }

    private void execute(String op, DonViTinh item) {
        if (busy || !Session.active(session)) return;
        busy = true;
        for (JComponent c : new JComponent[] {search, status, sort, addUnit, reload})
            c.setEnabled(false);
        refresh();
        count.setText("Đang xử lý…");
        new SwingWorker<ArrayList<DonViTinh>, Void>() {
            boolean written;

            protected ArrayList<DonViTinh> doInBackground() throws Exception {
                if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
                switch (op) {
                    case "save" -> service.luu(item);
                    case "delete" -> service.xoa(item);
                    case "toggle" -> service.doiTrangThai(item);
                }
                written = item != null;
                return service.layDanhSach();
            }

            protected void done() {
                if (!Session.active(session)) return;
                String error = null;
                try {
                    data = get();
                    if ("save".equals(op)) {
                        search.setText("");
                        status.setSelectedIndex(0);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    error = cause.getMessage();
                    if (error == null) error = "Hãy tải lại dữ liệu.";
                    if (cause instanceof java.sql.SQLException sql
                            && (sql.getErrorCode() == 2601 || sql.getErrorCode() == 2627))
                        error = "Tên đơn vị tính đã tồn tại.";
                    if (written) {
                        data.clear();
                        error = "Đã ghi dữ liệu nhưng chưa đọc lại được. Nhấn Tải lại.";
                    }
                }
                busy = false;
                for (JComponent c : new JComponent[] {search, status, sort, addUnit, reload})
                    c.setEnabled(true);
                refresh();
                if (error != null) {
                    ThongBaoDialog.showMessageDialog(
                            DonViTinhPanel.this, error, "Đơn vị tính", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }
}
