package view;

import model.NhaCungCap;
import model.PhieuNhap;

import service.NhaCungCapService;
import service.NhapHangService;

import util.Session;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.text.*;

@SuppressWarnings("serial")
public class NhaCungCapPanel extends JPanel {
    private static final Color GREEN = new Color(0x087857),
            INK = new Color(0x193c34),
            MUTED = new Color(0x607671),
            BG = new Color(0xf0f5f3),
            LINE = new Color(0xdfe9e4),
            PALE = new Color(0xe7f5ef),
            WHITE = Color.WHITE,
            RED = new Color(0xb04443);

    private final Session session = Session.get();
    private final NhaCungCapService service = new NhaCungCapService();
    private final NhapHangService nhapHang = new NhapHangService();
    private List<NhaCungCap> data = List.of();
    private List<PhieuNhap> receipts = List.of();
    private String historyError = null;
    private boolean loaded, busy;

    private final JTextField search = new JTextField();
    private final JComboBox<String> filter =
            new JComboBox<>(new String[] {"Tất cả trạng thái", "Hoạt động", "Ngừng hoạt động"});
    private final JButton addSupplier = button("+ Thêm nhà cung cấp", true),
            reload = button("Tải lại", false);
    private final JLabel totalSuppliers = label("0 nhà cung cấp", 13, false, MUTED);
    private final JLabel message = label(" ", 13, false, MUTED);
    private final DefaultListModel<NhaCungCap> suppliers = new DefaultListModel<>();
    private final JList<NhaCungCap> directory = new JList<>(suppliers);

    private final JPanel profile = new RoundedPanel(20);

    private final JLabel avatar = label("", 25, true, GREEN),
            supplierName = label("", 24, true, INK),
            supplierCode = label("", 13, false, MUTED),
            supplierState = label("", 13, true, GREEN);
    private final RoundedPanel stateBadge = new RoundedPanel(24);
    private final JButton edit = button("Chỉnh sửa", false), more = button("•••", false);
    private final JLabel phone = label("", 15, true, INK),
            email = label("", 15, true, INK),
            tax = label("", 15, true, INK),
            address = label("", 15, true, INK);
    private final JLabel historyCount = label(" ", 14, false, MUTED),
            grandTotal = label("—", 21, true, GREEN);
    private final DefaultTableModel historyModel =
            new DefaultTableModel(
                    new String[] {"Mã phiếu", "Ngày nhập", "Số lô", "Giá trị nhập"}, 0) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable historyTable = new JTable(historyModel);
    private final CardLayout historyCards = new CardLayout();
    private final JPanel historyBody = new JPanel(historyCards);
    private final JLabel historyEmpty = label("", 14, false, MUTED);
    private final CardLayout profiles = new CardLayout();
    private final JPanel profileBody = new JPanel(profiles);

    private record Snapshot(
            List<NhaCungCap> suppliers, List<PhieuNhap> receipts, String historyError) {}

    public NhaCungCapPanel() {
        if (!util.PhanQuyen.quanLy())
            throw new SecurityException("Chỉ quản lý được mở Nhà cung cấp.");
        setLayout(new BorderLayout());
        setBackground(BG);
        JPanel content = new Page();
        content.setBackground(BG);
        content.setLayout(new BorderLayout(0, 20));
        content.setBorder(new EmptyBorder(20, 24, 12, 24));
        JPanel tools = transparent(new BorderLayout(12, 0));
        tools.add(label("Nhà cung cấp", 24, true, INK));
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        reload.setPreferredSize(new Dimension(105, 44));
        addSupplier.setPreferredSize(new Dimension(210, 44));
        actions.add(reload);
        actions.add(addSupplier);
        tools.add(actions, BorderLayout.EAST);
        content.add(tools, BorderLayout.NORTH);

        JPanel main = transparent(new BorderLayout(16, 0));
        main.add(directoryCard(), BorderLayout.WEST);
        main.add(profileCard());
        content.add(main);
        JScrollPane sc = new JScrollPane(content);
        sc.setBorder(null);
        sc.getViewport().setBackground(BG);
        sc.getVerticalScrollBar().setUnitIncrement(24);
        sc.getHorizontalScrollBar().setUnitIncrement(24);
        add(sc);
        message.setBorder(new EmptyBorder(0, 24, 8, 24));
        add(message, BorderLayout.SOUTH);

        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                filterList();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                filterList();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                filterList();
                            }
                        });
        filter.addActionListener(e -> filterList());
        directory.addListSelectionListener(
                e -> {
                    if (!e.getValueIsAdjusting()) showProfile();
                });
        reload.addActionListener(e -> taiDuLieu());
        addSupplier.addActionListener(e -> openForm(null));
        edit.addActionListener(
                e -> {
                    var d = directory.getSelectedValue();
                    if (d != null) openForm(d);
                });
        more.addActionListener(
                e -> {
                    var d = directory.getSelectedValue();
                    if (d != null && !busy) menu(d).show(more, 0, more.getHeight());
                });
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        taiDuLieu();
                });
        showProfile();
    }

    private static final class Page extends JPanel implements Scrollable {
        public Dimension getPreferredSize() {
            return new Dimension(1010, 714);
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 24;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return Math.max(24, (o == SwingConstants.VERTICAL ? r.height : r.width) - 24);
        }

        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
        }

        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
        }
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static JPanel card(int arc, Color color, LayoutManager layout, int padding) {
        JPanel p = new RoundedPanel(arc);
        p.setLayout(layout);
        p.setBackground(color);
        if (padding > 0) p.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return p;
    }

    private static Font font(int size, boolean bold) {
        Font f = UIManager.getFont("Label.font");
        return (f == null ? new Font("Dialog", Font.PLAIN, size) : f)
                .deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
    }

    private static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.putClientProperty("html.disable", true);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    private static JButton button(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(font(14, true));
        b.setForeground(primary ? WHITE : GREEN);
        b.setBackground(primary ? GREEN : WHITE);
        b.putClientProperty("FlatLaf.style", "arc: 12; margin: 8,12,8,12");
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JPanel line() {
        JPanel p = new JPanel();
        p.setBackground(LINE);
        p.setPreferredSize(new Dimension(1, 1));
        return p;
    }

    private static String initials(String name) {
        String[] words = name == null ? new String[0] : name.strip().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) return "?";
        String first = new String(Character.toChars(words[0].codePointAt(0)));
        String last =
                words.length > 1
                        ? new String(Character.toChars(words[words.length - 1].codePointAt(0)))
                        : "";
        return (first + last).toUpperCase(Locale.ROOT);
    }

    private static String value(String s) {
        return s == null || s.isBlank() ? "Chưa cung cấp" : s;
    }

    private static String norm(String s) {
        return Normalizer.normalize(
                        s == null ? "" : s.toLowerCase(Locale.ROOT).replace('đ', 'd'),
                        Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private static String money(BigDecimal n) {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        f.setMaximumFractionDigits(2);
        return f.format(n == null ? BigDecimal.ZERO : n) + " đ";
    }

    private JPanel directoryCard() {
        JPanel p = card(20, WHITE, new BorderLayout(0, 14), 16);
        p.setPreferredSize(new Dimension(346, 0));
        JPanel header = transparent(new BorderLayout(0, 12));
        JPanel h = transparent(new BorderLayout());
        h.add(label("Danh sách", 18, true, INK));
        h.add(totalSuppliers, BorderLayout.EAST);
        header.add(h, BorderLayout.NORTH);
        JPanel filters = transparent(new GridLayout(2, 1, 0, 10));
        search.putClientProperty("JTextField.placeholderText", "Tìm tên, mã, SĐT, MST…");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setPreferredSize(new Dimension(220, 42));
        filter.setPreferredSize(new Dimension(220, 40));
        filters.add(search);
        filters.add(filter);
        header.add(filters);
        p.add(header, BorderLayout.NORTH);

        directory.setBackground(WHITE);
        directory.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        directory.setFixedCellHeight(86);
        directory.setCellRenderer((list, d, index, selected, focus) -> supplierRow(d, selected));
        directory.setToolTipText("Chọn nhà cung cấp để xem hồ sơ");
        JScrollPane listScroll = new JScrollPane(directory);
        listScroll.setBorder(null);
        listScroll.getViewport().setBackground(WHITE);
        listScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.getVerticalScrollBar().setUnitIncrement(32);
        p.add(listScroll);

        JPanel foot = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        foot.add(label("●  Hoạt động", 12, false, GREEN));
        foot.add(label("●  Ngừng hoạt động", 12, false, MUTED));
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }

    private Component supplierRow(NhaCungCap d, boolean selected) {
        return new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setRenderingHint(
                            RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    int w = getWidth(), h = getHeight();
                    g.setColor(selected ? PALE : WHITE);
                    g.fillRoundRect(0, 3, w, h - 7, 12, 12);
                    if (selected) {
                        g.setColor(GREEN);
                        g.fillRoundRect(1, 9, 3, h - 19, 3, 3);
                    }
                    g.setColor(d.isTrangThai() ? new Color(0xd7efe3) : BG);
                    g.fillRoundRect(12, (h - 46) / 2, 46, 46, 14, 14);
                    g.setFont(font(15, true));
                    g.setColor(d.isTrangThai() ? GREEN : MUTED);
                    FontMetrics fm = g.getFontMetrics();
                    String letters = initials(d.getTenNhaCungCap());
                    g.drawString(
                            letters,
                            35 - fm.stringWidth(letters) / 2,
                            (h + fm.getAscent() - fm.getDescent()) / 2);
                    g.setColor(INK);
                    g.drawString(
                            fitText(g, d.getTenNhaCungCap(), Math.max(0, w - 92)), 69, h / 2 - 4);
                    g.setFont(font(12, false));
                    g.setColor(MUTED);
                    String sub = d.getMaHienThi() + " · " + d.getSoPhieuNhap() + " phiếu nhập";
                    g.drawString(fitText(g, sub, Math.max(0, w - 92)), 69, h / 2 + 16);
                    g.setColor(d.isTrangThai() ? GREEN : new Color(0xa8b5b0));
                    g.fillOval(w - 17, h / 2 - 4, 8, 8);
                    g.setColor(LINE);
                    g.drawLine(8, h - 1, w - 8, h - 1);
                } finally {
                    g.dispose();
                }
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(280, 86);
            }
        };
    }

    private static String fitText(Graphics2D g, String text, int width) {
        String full = text == null ? "" : text;
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(full) <= width) return full;
        String shortText = full;
        while (!shortText.isEmpty() && fm.stringWidth(shortText + "…") > width)
            shortText =
                    shortText.substring(0, shortText.offsetByCodePoints(shortText.length(), -1));
        return shortText + "…";
    }

    private JPanel profileCard() {
        profile.setLayout(new BorderLayout());
        profile.setBackground(WHITE);
        profile.setBorder(new EmptyBorder(16, 16, 16, 16));
        profileBody.setOpaque(false);
        JPanel empty = transparent(new GridBagLayout());
        JLabel noSupplier = label("Chọn nhà cung cấp để xem hồ sơ.", 16, false, MUTED);
        empty.add(noSupplier);
        profileBody.add(empty, "empty");
        JPanel detail = transparent(new BorderLayout(0, 16));
        JPanel top = transparent(new BorderLayout(0, 18));
        top.add(profileHeader(), BorderLayout.NORTH);
        top.add(contactCard());
        detail.add(top, BorderLayout.NORTH);
        detail.add(historyCard());
        profileBody.add(detail, "detail");
        profile.add(profileBody);
        return profile;
    }

    private JPanel profileHeader() {
        JPanel header = card(18, PALE, new BorderLayout(16, 0), 18);
        header.setPreferredSize(new Dimension(500, 142));
        JPanel photo = card(18, new Color(0xc7ead8), new BorderLayout(), 0);
        photo.setPreferredSize(new Dimension(72, 72));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        photo.add(avatar);
        JPanel left = transparent(new GridBagLayout());
        left.add(photo);
        header.add(left, BorderLayout.WEST);

        JPanel info = transparent(new BorderLayout(0, 4));
        info.add(supplierName, BorderLayout.NORTH);
        JPanel lower = transparent(new BorderLayout(0, 3));
        lower.add(supplierCode, BorderLayout.NORTH);
        stateBadge.setBackground(new Color(0xc8ecd9));
        stateBadge.setLayout(new BorderLayout());
        stateBadge.setPreferredSize(new Dimension(146, 25));
        supplierState.setHorizontalAlignment(SwingConstants.CENTER);
        stateBadge.add(supplierState);
        JPanel badge = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badge.add(stateBadge);
        lower.add(badge);
        info.add(lower);
        header.add(info);
        JPanel action = transparent(new GridBagLayout());
        JPanel pair = transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        edit.setPreferredSize(new Dimension(116, 42));
        more.setPreferredSize(new Dimension(43, 42));
        more.setToolTipText("Đổi trạng thái hoặc xóa");
        pair.add(edit);
        pair.add(more);
        action.add(pair);
        header.add(action, BorderLayout.EAST);
        return header;
    }

    private JPanel contactCard() {
        JPanel p = transparent(new BorderLayout(0, 12));
        p.setBorder(new EmptyBorder(0, 8, 0, 8));
        p.add(label("Thông tin liên hệ", 19, true, INK), BorderLayout.NORTH);
        JPanel grid = transparent(new GridLayout(2, 2, 12, 10));
        grid.add(infoBox("Điện thoại", phone));
        grid.add(infoBox("Email", email));
        grid.add(infoBox("Mã số thuế", tax));
        grid.add(infoBox("Địa chỉ", address));
        p.add(grid);
        return p;
    }

    private JPanel infoBox(String name, JLabel text) {
        JPanel box = card(12, new Color(0xf6f9f7), new BorderLayout(0, 5), 12);
        box.setPreferredSize(new Dimension(280, 78));
        box.add(label(name, 13, false, MUTED), BorderLayout.NORTH);
        box.add(text);
        return box;
    }

    private JPanel historyCard() {
        JPanel p = transparent(new BorderLayout(0, 12));
        p.setBorder(new EmptyBorder(0, 8, 4, 8));
        JPanel top = transparent(new BorderLayout(0, 17));
        top.add(line(), BorderLayout.NORTH);
        JPanel title = transparent(new BorderLayout());
        title.add(label("Lịch sử nhập hàng", 19, true, INK));
        title.add(historyCount, BorderLayout.EAST);
        top.add(title);
        p.add(top, BorderLayout.NORTH);

        historyTable.setFont(font(14, false));
        historyTable.setRowHeight(48);
        historyTable.setShowGrid(false);
        historyTable.setIntercellSpacing(new Dimension(0, 0));
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.setBackground(WHITE);
        historyTable.setSelectionBackground(PALE);
        historyTable.setSelectionForeground(INK);
        historyTable.getTableHeader().setReorderingAllowed(false);
        historyTable.getTableHeader().setPreferredSize(new Dimension(0, 42));
        historyTable
                .getTableHeader()
                .setDefaultRenderer(
                        new DefaultTableCellRenderer() {
                            public Component getTableCellRendererComponent(
                                    JTable t,
                                    Object v,
                                    boolean selected,
                                    boolean focus,
                                    int r,
                                    int c) {
                                super.getTableCellRendererComponent(t, v, false, false, r, c);
                                setFont(font(13, true));
                                setForeground(INK);
                                setBackground(new Color(0xedf5f1));
                                setHorizontalAlignment(c == 3 ? RIGHT : c == 2 ? CENTER : LEFT);
                                setBorder(new EmptyBorder(0, 12, 0, 12));
                                return this;
                            }
                        });
        historyTable.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean selected, boolean focus, int r, int c) {
                        super.getTableCellRendererComponent(t, v, selected, false, r, c);
                        setForeground(c == 0 ? GREEN : INK);
                        setBackground(selected ? PALE : WHITE);
                        setFont(font(14, c == 0 || c == 3));
                        setHorizontalAlignment(c == 3 ? RIGHT : c == 2 ? CENTER : LEFT);
                        setBorder(
                                BorderFactory.createCompoundBorder(
                                        BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                                        new EmptyBorder(0, 12, 0, 12)));
                        setToolTipText(String.valueOf(v));
                        return this;
                    }
                });
        historyTable.setFillsViewportHeight(true);
        int[] widths = {122, 150, 78, 190};
        for (int i = 0; i < widths.length; i++)
            historyTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane sc = new JScrollPane(historyTable);
        sc.setBorder(null);
        sc.setColumnHeaderView(historyTable.getTableHeader());
        sc.getViewport().setBackground(WHITE);
        historyBody.setOpaque(false);
        historyBody.add(sc, "list");
        JPanel empty = transparent(new GridBagLayout());
        empty.add(historyEmpty);
        historyBody.add(empty, "empty");
        p.add(historyBody);
        JPanel total = transparent(new BorderLayout());
        total.add(label("Tổng giá trị nhập", 14, true, MUTED));
        total.add(grandTotal, BorderLayout.EAST);
        p.add(total, BorderLayout.SOUTH);
        return p;
    }

    private int selectedId() {
        NhaCungCap d = directory.getSelectedValue();
        return d == null ? 0 : d.getMaNhaCungCap();
    }

    private void filterList() {
        filterList(selectedId());
    }

    private void filterList(int preferred) {
        String q = norm(search.getText().strip());
        String digits = search.getText().replaceAll("[^0-9]", "");
        int k = filter.getSelectedIndex();
        suppliers.clear();
        int row = -1;
        for (NhaCungCap d : data) {
            if (k != 0 && d.isTrangThai() != (k == 1)) continue;
            String combined =
                    norm(
                            d.getMaHienThi()
                                    + " "
                                    + d.getTenNhaCungCap()
                                    + " "
                                    + d.getSoDienThoai()
                                    + " "
                                    + d.getMaSoThue()
                                    + " "
                                    + d.getEmail());
            boolean phoneMatch =
                    !digits.isEmpty()
                            && search.getText().matches("[+0-9 -]+")
                            && value(d.getSoDienThoai()).replaceAll("[^0-9]", "").contains(digits);
            if (!combined.contains(q) && !phoneMatch) continue;
            if (d.getMaNhaCungCap() == preferred) row = suppliers.size();
            suppliers.addElement(d);
        }
        totalSuppliers.setText(
                suppliers.size() == data.size()
                        ? data.size() + " nhà cung cấp"
                        : suppliers.size() + " / " + data.size());
        if (!suppliers.isEmpty()) directory.setSelectedIndex(row >= 0 ? row : 0);
        else directory.clearSelection();
        showProfile();
    }

    private void setInfo(JLabel l, String text) {
        String shown = value(text);
        l.setText(shown);
        l.setToolTipText(shown);
    }

    private void showProfile() {
        NhaCungCap d = directory.getSelectedValue();
        edit.setEnabled(!busy && d != null);
        more.setEnabled(!busy && d != null);
        if (d == null) {
            profiles.show(profileBody, "empty");
            return;
        }
        profiles.show(profileBody, "detail");
        avatar.setText(initials(d.getTenNhaCungCap()));
        supplierName.setText(d.getTenNhaCungCap());
        supplierName.setToolTipText(d.getTenNhaCungCap());
        supplierCode.setText(d.getMaHienThi());
        supplierState.setText(d.isTrangThai() ? "Hoạt động" : "Ngừng hoạt động");
        supplierState.setForeground(d.isTrangThai() ? GREEN : MUTED);
        stateBadge.setBackground(d.isTrangThai() ? new Color(0xc8ecd9) : new Color(0xe1e8e4));
        setInfo(phone, d.getSoDienThoai());
        setInfo(email, d.getEmail());
        setInfo(tax, d.getMaSoThue());
        setInfo(address, d.getDiaChi());
        historyModel.setRowCount(0);
        if (historyError != null || !loaded) {
            historyCount.setText(d.getSoPhieuNhap() + " phiếu nhập");
            grandTotal.setText("—");
            historyEmpty.setText("Chưa tải được lịch sử. Nhấn Tải lại.");
            historyCards.show(historyBody, "empty");
            return;
        }
        List<PhieuNhap> history =
                receipts.stream().filter(p -> p.nhaCungCap().ma() == d.getMaNhaCungCap()).toList();
        BigDecimal total = BigDecimal.ZERO;
        for (PhieuNhap p : history) {
            historyModel.addRow(
                    new Object[] {
                        p.maPhieu(),
                        p.ngay().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        p.soLo(),
                        money(p.tong())
                    });
            total = total.add(p.tong());
        }
        historyCount.setText(history.size() + " phiếu nhập");
        grandTotal.setText(money(total));
        historyEmpty.setText("Nhà cung cấp chưa có phiếu nhập.");
        historyCards.show(historyBody, history.isEmpty() ? "empty" : "list");
    }

    private JPopupMenu menu(NhaCungCap d) {
        JPopupMenu p = new JPopupMenu();
        String status = d.isTrangThai() ? "Ngừng hoạt động" : "Khôi phục";
        JMenuItem toggle = p.add(status);
        JMenuItem delete = p.add("Xóa");
        delete.setForeground(RED);
        delete.setEnabled(d.getSoPhieuNhap() == 0);
        if (!delete.isEnabled()) delete.setToolTipText("Nhà cung cấp đã có phiếu nhập.");
        toggle.addActionListener(e -> confirm(d, false));
        delete.addActionListener(e -> confirm(d, true));
        return p;
    }

    private void confirm(NhaCungCap d, boolean delete) {
        if (busy || !Session.active(session) || delete && d.getSoPhieuNhap() > 0) return;
        String action = delete ? "Xóa" : d.isTrangThai() ? "Ngừng hoạt động" : "Khôi phục";
        String msg =
                action
                        + " nhà cung cấp "
                        + d.getMaHienThi()
                        + " – "
                        + d.getTenNhaCungCap()
                        + "?\n"
                        + (delete
                                ? "Thao tác này không thể hoàn tác."
                                : "Các phiếu nhập cũ vẫn được giữ nguyên.");
        if (ThongBaoDialog.showConfirmDialog(
                        this, msg, delete ? "Xác nhận xóa" : "Xác nhận", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION) execute(delete ? "delete" : "toggle", d, null);
    }

    // Giữ form mở khi SQL Server từ chối dữ liệu, tránh phải nhập lại.
    private void openForm(NhaCungCap old) {
        if (busy || !Session.active(session)) return;
        SupplierForm form = new SupplierForm(old);
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog =
                new JDialog(
                        owner,
                        old == null ? "Thêm nhà cung cấp" : "Chỉnh sửa nhà cung cấp",
                        Dialog.ModalityType.APPLICATION_MODAL);
        form.dialog = dialog;
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.setContentPane(form);
        dialog.getRootPane().setDefaultButton(form.save);
        dialog.getRootPane()
                .registerKeyboardAction(
                        e -> form.cancel(),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.addWindowListener(
                new WindowAdapter() {
                    public void windowOpened(WindowEvent e) {
                        form.name.requestFocusInWindow();
                    }

                    public void windowClosing(WindowEvent e) {
                        form.cancel();
                    }
                });
        dialog.pack();
        Rectangle bounds = dialog.getGraphicsConfiguration().getBounds();
        dialog.setSize(
                Math.min(dialog.getWidth(), bounds.width - 44),
                Math.min(dialog.getHeight(), bounds.height - 70));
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
        Component previous = host == null ? null : host.getGlassPane();
        boolean previousVisible = previous != null && previous.isVisible();
        JPanel shade =
                new JPanel() {
                    @Override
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
                host.setGlassPane(previous);
                previous.setVisible(previousVisible);
            }
            dialog.dispose();
        }
    }

    private final class SupplierForm extends RoundedPanel {
        final NhaCungCap original;
        final JTextField name = new JTextField(),
                tel = new JTextField(),
                mail = new JTextField(),
                mst = new JTextField();
        final JTextArea addr = new JTextArea(3, 24);
        final JButton save = button("Lưu nhà cung cấp", true),
                cancel = button("Hủy", false),
                close = button("×", false);
        final JLabel error = label(" ", 13, false, RED);
        JDialog dialog;

        SupplierForm(NhaCungCap old) {
            super(24);
            original = old;
            setBackground(WHITE);
            setLayout(new BorderLayout(0, 18));
            setBorder(new EmptyBorder(27, 30, 25, 30));
            setPreferredSize(new Dimension(720, 672));
            JPanel title = transparent(new BorderLayout(12, 7));
            JPanel words = transparent(new BorderLayout(0, 7));
            words.add(
                    label(
                            old == null ? "Thêm nhà cung cấp" : "Chỉnh sửa nhà cung cấp",
                            24,
                            true,
                            INK),
                    BorderLayout.NORTH);
            words.add(
                    label(
                            old == null ? "Mã nhà cung cấp tự động khi lưu" : old.getMaHienThi(),
                            14,
                            false,
                            MUTED));
            title.add(words);
            close.setPreferredSize(new Dimension(36, 36));
            close.setFont(font(23, false));
            close.setToolTipText("Đóng");
            close.putClientProperty("JButton.buttonType", "toolBarButton");
            title.add(close, BorderLayout.EAST);
            title.add(line(), BorderLayout.SOUTH);
            add(title, BorderLayout.NORTH);

            name.putClientProperty("JTextField.placeholderText", "Nhập tên nhà cung cấp");
            tel.putClientProperty("JTextField.placeholderText", "Nhập số điện thoại");
            mail.putClientProperty("JTextField.placeholderText", "email@example.com");
            mst.putClientProperty("JTextField.placeholderText", "Nhập mã số thuế");
            for (JTextField f : new JTextField[] {name, tel, mail, mst}) {
                f.setFont(font(15, false));
                f.setPreferredSize(new Dimension(270, 44));
            }
            addr.setFont(font(15, false));
            addr.setLineWrap(true);
            addr.setWrapStyleWord(true);
            addr.setBorder(new EmptyBorder(8, 10, 8, 10));
            if (old != null) {
                name.setText(old.getTenNhaCungCap());
                tel.setText(old.getSoDienThoai());
                mail.setText(old.getEmail());
                mst.setText(old.getMaSoThue());
                addr.setText(old.getDiaChi());
                save.setText("Lưu thay đổi");
            }
            digitsOnly(
                    tel,
                    s -> s.matches("[+]?[0-9 -]*"),
                    "Số điện thoại chỉ nhận số, dấu + ở đầu, khoảng trắng và dấu gạch ngang.");
            digitsOnly(
                    mst,
                    s -> s.matches("[0-9-]{0,20}"),
                    "Mã số thuế chỉ nhận số và dấu gạch ngang, tối đa 20 ký tự.");

            JPanel fields = transparent(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = 0;
            g.gridy = 0;
            g.weightx = 1;
            g.anchor = GridBagConstraints.NORTHWEST;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.gridwidth = 2;
            g.insets = new Insets(0, 0, 10, 0);
            fields.add(field("Tên nhà cung cấp *", name), g);
            g.gridy = 1;
            g.gridwidth = 1;
            g.insets = new Insets(0, 0, 10, 6);
            fields.add(field("Điện thoại", tel), g);
            g.gridx = 1;
            g.insets = new Insets(0, 6, 10, 0);
            fields.add(field("Email", mail), g);
            g.gridx = 0;
            g.gridy = 2;
            g.gridwidth = 2;
            g.insets = new Insets(0, 0, 10, 0);
            fields.add(field("Mã số thuế", mst), g);
            g.gridy = 3;
            JScrollPane addressScroll = new JScrollPane(addr);
            addressScroll.setPreferredSize(new Dimension(560, 82));
            fields.add(field("Địa chỉ", addressScroll), g);
            g.gridy = 4;
            g.weighty = 1;
            fields.add(Box.createVerticalGlue(), g);
            JScrollPane sc = new JScrollPane(fields);
            sc.setBorder(null);
            sc.getViewport().setBackground(WHITE);
            sc.getVerticalScrollBar().setUnitIncrement(16);
            add(sc);
            JPanel foot = transparent(new BorderLayout(0, 10));
            foot.add(error, BorderLayout.NORTH);
            JPanel buttons = transparent(new BorderLayout(12, 0));
            buttons.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                            new EmptyBorder(15, 0, 0, 0)));
            cancel.setPreferredSize(new Dimension(180, 48));
            save.setPreferredSize(new Dimension(220, 48));
            buttons.add(cancel, BorderLayout.WEST);
            buttons.add(save);
            foot.add(buttons);
            add(foot, BorderLayout.SOUTH);
            cancel.addActionListener(e -> cancel());
            close.addActionListener(e -> cancel());
            save.addActionListener(e -> submit());
        }

        private JPanel field(String title, JComponent input) {
            JPanel p = transparent(new BorderLayout(0, 7));
            JLabel l = label(title, 14, true, INK);
            l.setLabelFor(input == null ? name : input);
            p.add(l, BorderLayout.NORTH);
            p.add(input);
            return p;
        }

        private void digitsOnly(JTextField f, Predicate<String> accepts, String warning) {
            ((AbstractDocument) f.getDocument())
                    .setDocumentFilter(
                            new DocumentFilter() {
                                public void insertString(
                                        FilterBypass b, int offset, String text, AttributeSet a)
                                        throws BadLocationException {
                                    replace(b, offset, 0, text, a);
                                }

                                public void replace(
                                        FilterBypass b,
                                        int offset,
                                        int len,
                                        String text,
                                        AttributeSet a)
                                        throws BadLocationException {
                                    String before =
                                            b.getDocument().getText(0, b.getDocument().getLength());
                                    String next =
                                            before.substring(0, offset)
                                                    + (text == null ? "" : text)
                                                    + before.substring(offset + len);
                                    if (accepts.test(next)) {
                                        b.replace(offset, len, text, a);
                                        clearError();
                                    } else showError(warning, f);
                                }
                            });
        }

        private void clearError() {
            error.setText(" ");
            error.setToolTipText(null);
            for (JComponent c : new JComponent[] {name, tel, mail, mst, addr})
                c.putClientProperty("JComponent.outline", null);
        }

        private void showError(String text, JComponent c) {
            error.setText(text);
            error.setToolTipText(text);
            if (c != null) {
                c.putClientProperty("JComponent.outline", "error");
                c.requestFocusInWindow();
            }
        }

        private NhaCungCap validated() {
            clearError();
            String n = name.getText().strip(),
                    p = tel.getText().strip().replace(" ", "").replace("-", ""),
                    e = mail.getText().strip(),
                    m = mst.getText().strip(),
                    a = addr.getText().strip();
            if (n.isBlank() || n.length() > 150) {
                showError(
                        n.isBlank() ? "Vui lòng nhập tên nhà cung cấp." : "Tên tối đa 150 ký tự.",
                        name);
                return null;
            }
            if (!tel.getText().isBlank() && !p.matches("[+]?[0-9]{7,14}")) {
                showError("Số điện thoại cần từ 7 đến 14 chữ số.", tel);
                return null;
            }
            if (!e.isEmpty()
                    && (e.length() > 120
                            || !e.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}"))) {
                showError("Email không đúng định dạng hoặc quá 120 ký tự.", mail);
                return null;
            }
            if (!m.isEmpty() && (!m.matches("[0-9-]{1,20}") || !m.matches(".*[0-9].*"))) {
                showError("Kiểm tra mã số thuế (tối đa 20 ký tự).", mst);
                return null;
            }
            if (a.length() > 255) {
                showError("Địa chỉ tối đa 255 ký tự.", addr);
                return null;
            }
            NhaCungCap d = new NhaCungCap();
            if (original != null) d.setMaNhaCungCap(original.getMaNhaCungCap());
            d.setTenNhaCungCap(n);
            d.setSoDienThoai(p);
            d.setEmail(e);
            d.setMaSoThue(m);
            d.setDiaChi(a);
            return d;
        }

        private void submit() {
            if (busy) return;
            NhaCungCap d = validated();
            if (d != null) execute("save", d, this);
        }

        void setBusy(boolean value) {
            for (JComponent c : new JComponent[] {name, tel, mail, mst, addr, save, cancel, close})
                c.setEnabled(!value);
            if (value) {
                error.setForeground(MUTED);
                error.setText("Đang lưu…");
            } else error.setForeground(RED);
        }

        void cancel() {
            if (!busy) finish();
        }

        void finish() {
            if (dialog != null) dialog.dispose();
        }
    }

    public void taiDuLieu() {
        execute("load", null, null);
    }

    private Snapshot load() throws SQLException {
        List<NhaCungCap> suppliers = service.layDanhSach();
        try {
            return new Snapshot(suppliers, nhapHang.tai().phieu(), null);
        } catch (SQLException ex) {
            return new Snapshot(suppliers, List.of(), "Không tải được lịch sử nhập hàng.");
        }
    }

    private void feedback(String text, Color color) {
        message.setText(text);
        message.setForeground(color);
        message.setToolTipText(text);
    }

    private void busy(boolean value) {
        busy = value;
        for (JComponent c : new JComponent[] {search, filter, directory, addSupplier, reload})
            c.setEnabled(!value);
        edit.setEnabled(!value && directory.getSelectedValue() != null);
        more.setEnabled(!value && directory.getSelectedValue() != null);
    }

    private void execute(String op, NhaCungCap item, SupplierForm form) {
        if (busy || !Session.active(session)) return;
        int preserve =
                item != null && item.getMaNhaCungCap() > 0 ? item.getMaNhaCungCap() : selectedId();
        busy(true);
        if (form != null) form.setBusy(true);
        feedback("Đang xử lý…", MUTED);
        new SwingWorker<Snapshot, Void>() {
            private boolean written;

            protected Snapshot doInBackground() throws Exception {
                if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
                switch (op) {
                    case "save" -> service.luu(item);
                    case "delete" -> service.xoa(item);
                    case "toggle" -> service.doiTrangThai(item);
                    default -> {}
                }
                written = item != null;
                return load();
            }

            protected void done() {
                if (!Session.active(session)) {
                    if (form != null) form.finish();
                    return;
                }
                String failure = null;
                boolean success = false;
                try {
                    Snapshot s = get();
                    data = s.suppliers();
                    receipts = s.receipts();
                    historyError = s.historyError();
                    loaded = true;
                    if ("save".equals(op)) {
                        search.setText("");
                        filter.setSelectedIndex(0);
                    }
                    filterList(preserve);
                    feedback(
                            s.historyError() != null
                                    ? s.historyError()
                                    : switch (op) {
                                        case "save" -> "Đã lưu nhà cung cấp.";
                                        case "delete" -> "Đã xóa nhà cung cấp.";
                                        case "toggle" -> "Đã cập nhật trạng thái.";
                                        default -> "Đã tải danh sách nhà cung cấp.";
                                    },
                            s.historyError() != null ? RED : GREEN);
                    success = true;
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    failure =
                            cause.getMessage() == null
                                    ? "Không hoàn tất được thao tác. Hãy thử lại."
                                    : cause.getMessage();
                    if (cause instanceof SQLException sql) {
                        if (sql.getErrorCode() == 2601
                                || sql.getErrorCode() == 2627
                                || "23505".equals(sql.getSQLState()))
                            failure = "Mã số thuế đã tồn tại.";
                        else if (sql.getErrorCode() == 547)
                            failure = "Không thể xóa vì có dữ liệu liên quan.";
                    }
                    if (written) {
                        failure = "Đã lưu thay đổi nhưng chưa tải lại được. Nhấn Tải lại.";
                        data = List.of();
                        receipts = List.of();
                        loaded = false;
                        historyError = null;
                        filterList(0);
                    }
                    feedback(failure, RED);
                } finally {
                    busy(false);
                    if (form != null) form.setBusy(false);
                }
                if (form != null) {
                    if (success || written) form.finish();
                    else form.showError(failure, null);
                } else if (failure != null && isShowing())
                    ThongBaoDialog.showMessageDialog(
                            NhaCungCapPanel.this,
                            failure,
                            "Nhà cung cấp",
                            JOptionPane.WARNING_MESSAGE);
            }
        }.execute();
    }
}
