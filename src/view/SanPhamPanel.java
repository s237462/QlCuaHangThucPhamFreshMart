package view;

import model.*;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import service.CaiDatService;
import service.SanPhamService;

import util.Session;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.text.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;

@SuppressWarnings("serial")
public class SanPhamPanel extends JPanel {
    static final Color GREEN = new Color(0x087655),
            INK = new Color(0x193c34),
            MUTED = new Color(0x607671),
            WHITE = Color.WHITE,
            BG = new Color(0xf0f5f3),
            MINT = new Color(0xe5f5ed),
            LINE = new Color(0xdfe9e4),
            RED = new Color(0xad3d3d),
            GOLD = new Color(0xa56817);
    private static final int SIZE = 8;
    private static final Locale VN = Locale.forLanguageTag("vi-VN");
    private final Session session = Session.get();
    private final boolean canWrite = util.PhanQuyen.quanLy();
    private final SanPhamService service = new SanPhamService();

    private List<DanhMuc> groups = List.of();
    private List<DonViTinh> units = List.of();
    private final List<SanPham> all = new ArrayList<>(), filtered = new ArrayList<>();
    private boolean busy, loadingFilters, tableMode;
    private int page;
    private final JTextField search = new JTextField();
    private final JComboBox<String> category = new JComboBox<>();
    private final JComboBox<String> status =
            new JComboBox<>(
                    new String[] {
                        "Tất cả trạng thái", "Đang bán", "Ngừng bán", "Sắp hết hàng", "Hết hàng"
                    });
    private final JLabel count = label("0 sản phẩm", 14, false, MUTED),
            results = label(" ", 13, false, MUTED),
            pages = label("1 / 1", 14, true, INK),
            feedback = label(" ", 13, false, MUTED);
    private final JButton add = button("+ Thêm thực phẩm", GREEN, WHITE),
            excel = button("Xuất Excel", WHITE, GREEN),
            reload = button("Tải lại", WHITE, GREEN),
            cards = button("Dạng thẻ", GREEN, WHITE),
            rows = button("Dạng bảng", WHITE, INK),
            prev = button("‹", WHITE, INK),
            next = button("›", WHITE, INK);
    private final JPanel catalog = transparent(new BorderLayout());
    private final List<AbstractButton> itemButtons = new ArrayList<>();

    private record Snapshot(
            List<SanPham> products, List<DanhMuc> categories, List<DonViTinh> units) {}

    public SanPhamPanel() {
        super(new BorderLayout());
        setBackground(BG);
        JPanel content = new Page();
        content.setLayout(new BorderLayout(0, 16));
        content.setBackground(BG);
        content.setBorder(new EmptyBorder(20, 24, 12, 24));
        JPanel north = transparent(new BorderLayout(0, 16));
        north.add(top(), BorderLayout.NORTH);
        north.add(toolbar());
        content.add(north, BorderLayout.NORTH);
        content.add(catalog);
        content.add(footer(), BorderLayout.SOUTH);
        JScrollPane sc = new JScrollPane(content);
        sc.setBorder(null);
        sc.getViewport().setBackground(BG);
        sc.getVerticalScrollBar().setUnitIncrement(30);
        sc.getHorizontalScrollBar().setUnitIncrement(30);
        add(sc);
        feedback.setBorder(new EmptyBorder(0, 24, 6, 24));
        add(feedback, BorderLayout.SOUTH);

        category.addItem("Tất cả danh mục");
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                filter(0);
                            }

                            public void removeUpdate(DocumentEvent e) {
                                filter(0);
                            }

                            public void changedUpdate(DocumentEvent e) {
                                filter(0);
                            }
                        });
        category.addActionListener(e -> filter(0));
        status.addActionListener(e -> filter(0));
        prev.addActionListener(
                e -> {
                    page--;
                    render();
                });
        next.addActionListener(
                e -> {
                    page++;
                    render();
                });
        cards.addActionListener(e -> setMode(false));
        rows.addActionListener(e -> setMode(true));
        reload.addActionListener(e -> taiLai());
        add.addActionListener(e -> edit(null));
        excel.addActionListener(e -> exportExcel());
        render();
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        taiLai();
                });
    }

    private static class Page extends JPanel implements Scrollable {
        public Dimension getPreferredSize() {
            return new Dimension(1140, 806);
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 30;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return Math.max(30, (o == SwingConstants.VERTICAL ? r.height : r.width) - 30);
        }

        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
        }

        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
        }
    }

    private boolean manager() {
        return canWrite && Session.active(session);
    }

    private JPanel top() {
        JPanel p = transparent(new BorderLayout(12, 0));
        JPanel text = transparent(new BorderLayout(0, 4));
        text.add(label("Danh sách thực phẩm", 25, true, INK), BorderLayout.NORTH);
        text.add(count);
        p.add(text);
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        excel.setPreferredSize(new Dimension(136, 44));
        add.setPreferredSize(new Dimension(190, 44));
        if (canWrite) {
            actions.add(excel);
            actions.add(add);
        }
        p.add(actions, BorderLayout.EAST);
        return p;
    }

    private JPanel toolbar() {
        JPanel p = card(16, WHITE, new BorderLayout(10, 0), 12);
        search.putClientProperty("JTextField.placeholderText", "Tìm tên, mã sản phẩm, mã vạch…");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setFont(font(14, false));
        search.setPreferredSize(new Dimension(225, 40));
        p.add(search);
        JPanel controls = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        category.setPreferredSize(new Dimension(176, 40));
        status.setPreferredSize(new Dimension(175, 40));
        reload.setPreferredSize(new Dimension(85, 40));
        controls.add(category);
        controls.add(status);
        controls.add(reload);
        JPanel modes = card(12, BG, new GridLayout(1, 2, 3, 0), 3);
        cards.setPreferredSize(new Dimension(103, 34));
        rows.setPreferredSize(new Dimension(108, 34));
        modes.add(cards);
        modes.add(rows);
        controls.add(modes);
        p.add(controls, BorderLayout.EAST);
        return p;
    }

    private JPanel footer() {
        JPanel p = transparent(new BorderLayout());
        p.add(results);
        JPanel nav = transparent(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        prev.setPreferredSize(new Dimension(44, 36));
        next.setPreferredSize(new Dimension(44, 36));
        nav.add(prev);
        nav.add(pages);
        nav.add(next);
        p.add(nav, BorderLayout.EAST);
        return p;
    }

    static JPanel transparent(LayoutManager l) {
        JPanel p = new JPanel(l);
        p.setOpaque(false);
        return p;
    }

    static JPanel card(int arc, Color color, LayoutManager l, int padding) {
        JPanel p = new RoundedPanel(arc);
        p.setBackground(color);
        p.setLayout(l);
        if (padding > 0) p.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return p;
    }

    static Font font(int size, boolean bold) {
        Font f = UIManager.getFont("Label.font");
        return (f == null ? new Font("Dialog", Font.PLAIN, size) : f)
                .deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.putClientProperty("html.disable", true);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(font(13, true));
        b.setForeground(fg);
        b.setBackground(bg);
        b.putClientProperty("FlatLaf.style", "arc: 12; margin: 5,8,5,8");
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JPanel line() {
        JPanel p = new JPanel();
        p.setBackground(LINE);
        p.setPreferredSize(new Dimension(1, 1));
        return p;
    }

    static String num(Number v) {
        return NumberFormat.getNumberInstance(VN).format(v);
    }

    static String norm(String s) {
        return Normalizer.normalize(
                        s == null ? "" : s.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd');
    }

    static String value(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    static boolean low(SanPham s) {
        return s.getTrangThai()
                && s.getTonKho().signum() > 0
                && s.getTonKho().compareTo(s.getMucTonToiThieu()) <= 0;
    }

    private static boolean empty(SanPham s) {
        return s.getTrangThai() && s.getTonKho().signum() <= 0;
    }

    static String state(SanPham s) {
        return !s.getTrangThai()
                ? "Ngừng bán"
                : empty(s) ? "Hết hàng" : low(s) ? "Sắp hết" : "Đang bán";
    }

    static Color stateColor(SanPham s) {
        return !s.getTrangThai() ? MUTED : empty(s) ? RED : low(s) ? GOLD : GREEN;
    }

    static Color stateBg(SanPham s) {
        return !s.getTrangThai()
                ? BG
                : empty(s) ? new Color(0xfbe9e7) : low(s) ? new Color(0xfff0dc) : MINT;
    }

    private static JComponent badge(String text, Color fg, Color bg) {
        JLabel l = label(text, 12, true, fg);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setBorder(new EmptyBorder(4, 8, 4, 8));
        JPanel p = card(24, bg, new BorderLayout(), 0);
        p.add(l);
        return p;
    }

    private void setMode(boolean table) {
        tableMode = table;
        render();
    }

    private void filter(int preferred) {
        if (loadingFilters) return;
        filtered.clear();
        String q = norm(search.getText());
        int k = category.getSelectedIndex(), statusIndex = status.getSelectedIndex();
        int selectedCategory = k > 0 && k <= groups.size() ? groups.get(k - 1).getMaDanhMuc() : -1;
        int target = -1;
        for (SanPham s : all) {
            if (selectedCategory > 0 && selectedCategory != s.getMaDanhMuc()) continue;
            if (statusIndex == 1 && !s.getTrangThai()
                    || statusIndex == 2 && s.getTrangThai()
                    || statusIndex == 3 && !low(s)
                    || statusIndex == 4 && !empty(s)) continue;
            if (!norm(s.code() + " " + s.getTenSanPham() + " " + s.getMaVach()).contains(q))
                continue;
            if (s.getMaSanPham() == preferred) target = filtered.size();
            filtered.add(s);
        }
        page = target < 0 ? 0 : target / SIZE;
        render();
    }

    private void render() {
        int n = filtered.size(), last = Math.max(0, (n - 1) / SIZE);
        page = Math.max(0, Math.min(last, page));
        int start = page * SIZE, end = Math.min(n, start + SIZE);
        count.setText(all.size() + " sản phẩm");
        results.setText(
                n == 0
                        ? "Không tìm thấy sản phẩm"
                        : "Hiển thị " + (start + 1) + "–" + end + " / " + n + " sản phẩm");
        pages.setText((page + 1) + " / " + (last + 1));
        prev.setEnabled(!busy && page > 0);
        next.setEnabled(!busy && page < last);
        cards.setBackground(tableMode ? WHITE : GREEN);
        cards.setForeground(tableMode ? INK : WHITE);
        rows.setBackground(tableMode ? GREEN : WHITE);
        rows.setForeground(tableMode ? WHITE : INK);
        itemButtons.clear();
        catalog.removeAll();
        if (n == 0) {
            JPanel blank = card(16, WHITE, new GridBagLayout(), 20);
            blank.add(
                    label(
                            busy ? "Đang tải thực phẩm…" : "Không có sản phẩm phù hợp.",
                            17,
                            false,
                            MUTED));
            catalog.add(blank);
        } else if (tableMode) {
            catalog.add(table(start, end));
        } else {
            JPanel grid = transparent(new GridLayout(2, 4, 14, 14));
            for (int i = start; i < end; i++) grid.add(tile(filtered.get(i)));
            for (int i = end - start; i < SIZE; i++) grid.add(transparent(new BorderLayout()));
            catalog.add(grid);
        }
        for (AbstractButton b : itemButtons) b.setEnabled(!busy);
        catalog.revalidate();
        catalog.repaint();
    }

    private JComponent tile(SanPham s) {
        JPanel p = card(18, WHITE, new BorderLayout(0, 6), 12);
        JPanel body = transparent(new BorderLayout(0, 3));
        Photo photo = new Photo(s.getAnh());
        photo.setToolTipText("Xem " + s.getTenSanPham());
        photo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        photo.addMouseListener(
                new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        details(s);
                    }
                });
        JComponent codeTag = badge(s.code(), MUTED, BG);
        JComponent stateTag = badge(state(s), stateColor(s), stateBg(s));
        JLayeredPane media =
                new JLayeredPane() {
                    @Override
                    public void doLayout() {
                        photo.setBounds(0, 0, getWidth(), getHeight());
                        Dimension a = codeTag.getPreferredSize(), b = stateTag.getPreferredSize();
                        codeTag.setBounds(0, 0, a.width, a.height);
                        stateTag.setBounds(Math.max(0, getWidth() - b.width), 0, b.width, b.height);
                    }
                };
        media.setPreferredSize(new Dimension(170, 125));
        media.add(photo, JLayeredPane.DEFAULT_LAYER);
        media.add(codeTag, JLayeredPane.PALETTE_LAYER);
        media.add(stateTag, JLayeredPane.PALETTE_LAYER);
        body.add(media);
        JPanel info = transparent(new BorderLayout());
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        info.add(stack);
        JLabel cat = label(s.getTenDanhMuc(), 12, false, MUTED);
        cat.setToolTipText(s.getTenDanhMuc());
        stack.add(cat);
        JLabel name = label(s.getTenSanPham(), 17, true, INK);
        name.setToolTipText(s.getTenSanPham());
        stack.add(name);
        JLabel price = label(num(s.getGiaBan()) + " đ / " + s.getTenDonViTinh(), 15, true, GREEN);
        price.setToolTipText(price.getText());
        stack.add(price);
        stack.add(
                label(
                        "Tồn: " + num(s.getTonKho()) + " " + s.getTenDonViTinh(),
                        13,
                        true,
                        low(s) || empty(s) ? stateColor(s) : MUTED));
        for (Component child : stack.getComponents())
            if (child instanceof JComponent comp) {
                comp.setAlignmentX(Component.LEFT_ALIGNMENT);
                comp.setMaximumSize(
                        new Dimension(Integer.MAX_VALUE, comp.getPreferredSize().height));
            }
        body.add(info, BorderLayout.SOUTH);
        p.add(body);
        JPanel bottom = transparent(new BorderLayout(0, 6));
        bottom.add(line(), BorderLayout.NORTH);
        JPanel actions = transparent(new BorderLayout(5, 0));
        JButton view = itemAction("Chi tiết", WHITE, INK, () -> details(s));
        if (canWrite) {
            JPanel pair = transparent(new GridLayout(1, 2, 5, 0));
            pair.add(view);
            pair.add(itemAction("Chỉnh sửa", MINT, GREEN, () -> edit(s)));
            actions.add(pair);
            actions.add(more(s), BorderLayout.EAST);
        } else actions.add(view);
        bottom.add(actions);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    // Cột cố định tỷ lệ, dùng nút Swing thật trong mỗi dòng (không giả nút bằng renderer).
    private static final int[] WIDTHS = {280, 160, 145, 135, 100, 112, 150};

    private JPanel table(int start, int end) {
        JPanel p = card(18, WHITE, new BorderLayout(0, 0), 12);
        JPanel header = card(10, new Color(0xedf5f1), new GridBagLayout(), 0);
        String[] headers = {
            "Thực phẩm", "Danh mục", "Mã vạch", "Giá bán", "Tồn kho", "Trạng thái", "Thao tác"
        };
        for (int i = 0; i < headers.length; i++)
            column(header, label(headers[i], 13, true, INK), i, 42);
        p.add(header, BorderLayout.NORTH);
        JPanel body = transparent(new GridLayout(SIZE, 1, 0, 0));
        for (int i = start; i < end; i++) body.add(tableRow(filtered.get(i)));
        for (int i = end - start; i < SIZE; i++) body.add(transparent(new BorderLayout()));
        p.add(body);
        return p;
    }

    private void column(JPanel r, JComponent item, int index, int height) {
        JPanel cell = transparent(new BorderLayout());
        cell.setBorder(new EmptyBorder(4, 8, 4, 8));
        cell.add(item);
        cell.setPreferredSize(new Dimension(WIDTHS[index], height));
        cell.setMinimumSize(new Dimension(WIDTHS[index] / 2, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = index;
        g.gridy = 0;
        g.weightx = WIDTHS[index];
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        r.add(cell, g);
    }

    private JPanel tableRow(SanPham s) {
        JPanel row = transparent(new BorderLayout());
        JPanel cells = transparent(new GridBagLayout());
        JPanel product = transparent(new BorderLayout(10, 0));
        Photo photo = new Photo(s.getAnh());
        photo.setPreferredSize(new Dimension(62, 50));
        product.add(photo, BorderLayout.WEST);
        JPanel info = transparent(new GridLayout(2, 1, 0, 1));
        JLabel name = label(s.getTenSanPham(), 15, true, INK);
        name.setToolTipText(s.getTenSanPham());
        name.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter open =
                new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        details(s);
                    }
                };
        name.addMouseListener(open);
        photo.addMouseListener(open);
        info.add(name);
        info.add(label(s.code(), 12, false, MUTED));
        product.add(info);
        column(cells, product, 0, 58);
        JLabel cat = label(s.getTenDanhMuc(), 13, false, INK);
        cat.setToolTipText(s.getTenDanhMuc());
        column(cells, cat, 1, 58);
        JLabel bar = label(value(s.getMaVach()), 12, false, MUTED);
        bar.setToolTipText(s.getMaVach());
        column(cells, bar, 2, 58);
        JPanel price = transparent(new GridLayout(2, 1));
        price.add(label(num(s.getGiaBan()) + " đ", 14, true, GREEN));
        price.add(label("/ " + s.getTenDonViTinh(), 12, false, MUTED));
        column(cells, price, 3, 58);
        JLabel stock =
                label(
                        num(s.getTonKho()) + " " + s.getTenDonViTinh(),
                        13,
                        true,
                        low(s) || empty(s) ? stateColor(s) : INK);
        stock.setToolTipText(stock.getText());
        column(cells, stock, 4, 58);
        JPanel flag = transparent(new GridBagLayout());
        flag.add(badge(state(s), stateColor(s), stateBg(s)));
        column(cells, flag, 5, 58);
        JPanel buttons = transparent(new GridBagLayout());
        JPanel group = transparent(new BorderLayout(5, 0));
        if (canWrite) {
            JButton edit = itemAction("Sửa", MINT, GREEN, () -> edit(s));
            edit.setPreferredSize(new Dimension(62, 34));
            group.add(edit);
            group.add(more(s), BorderLayout.EAST);
        } else {
            JButton view = itemAction("Chi tiết", WHITE, INK, () -> details(s));
            view.setPreferredSize(new Dimension(86, 34));
            group.add(view);
        }
        buttons.add(group);
        column(cells, buttons, 6, 58);
        row.add(cells);
        row.add(line(), BorderLayout.SOUTH);
        return row;
    }

    private JButton itemAction(String text, Color bg, Color fg, Runnable run) {
        JButton b = button(text, bg, fg);
        b.addActionListener(
                e -> {
                    if (!busy && Session.active(session)) run.run();
                });
        b.setPreferredSize(new Dimension(95, 34));
        itemButtons.add(b);
        return b;
    }

    private JButton more(SanPham s) {
        JButton b = button("•••", WHITE, GREEN);
        b.setPreferredSize(new Dimension(36, 34));
        b.setToolTipText("Thao tác");
        b.addActionListener(
                e -> {
                    if (!busy && manager()) menu(s).show(b, 0, b.getHeight());
                });
        itemButtons.add(b);
        return b;
    }

    private JPopupMenu menu(SanPham s) {
        JPopupMenu p = new JPopupMenu();
        JMenuItem view = p.add("Xem chi tiết");
        view.addActionListener(e -> details(s));
        if (manager()) {
            JMenuItem status = p.add(s.getTrangThai() ? "Ngừng bán" : "Khôi phục");
            status.addActionListener(e -> confirm(s, false));
            JMenuItem delete = p.add("Xóa");
            delete.setForeground(RED);
            delete.addActionListener(e -> confirm(s, true));
        }
        return p;
    }

    private void details(SanPham s) {
        if (busy || !Session.active(session)) return;
        ThongBaoDialog.showMessageDialog(
                this,
                s.getTenSanPham()
                        + "  •  "
                        + s.code()
                        + "\nMã vạch: "
                        + value(s.getMaVach())
                        + "\nDanh mục: "
                        + s.getTenDanhMuc()
                        + "\nGiá bán: "
                        + num(s.getGiaBan())
                        + " đ / "
                        + s.getTenDonViTinh()
                        + "\nTồn kho: "
                        + num(s.getTonKho())
                        + " "
                        + s.getTenDonViTinh()
                        + "\nTồn tối thiểu: "
                        + num(s.getMucTonToiThieu())
                        + "\n"
                        + s.state()
                        + "\nMô tả: "
                        + value(s.getMoTa()),
                "Chi tiết thực phẩm",
                JOptionPane.INFORMATION_MESSAGE,
                new ImageIcon(Photo.thumbnail(s.getAnh(), 96, 96)));
    }

    private void confirm(SanPham s, boolean delete) {
        if (busy || !manager()) return;
        String op = delete ? "Xóa" : s.getTrangThai() ? "Ngừng bán" : "Khôi phục";
        if (ThongBaoDialog.showConfirmDialog(
                        this,
                        op
                                + " "
                                + s.code()
                                + " – "
                                + s.getTenSanPham()
                                + "?"
                                + (delete
                                        ? "\nChỉ xóa được sản phẩm chưa có liên kết dữ liệu."
                                        : ""),
                        "Xác nhận",
                        JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION) execute(delete ? "delete" : "toggle", s, null, null);
    }

    private void edit(SanPham old) {
        if (busy || !manager()) return;
        SanPham draft = old == null ? new SanPham() : new SanPham(old);
        if (old == null) draft.setMucTonToiThieu(CaiDatService.hienTai().tonMacDinh());
        List<DanhMuc> nhom =
                groups.stream()
                        .filter(d -> d.isTrangThai() || d.getMaDanhMuc() == draft.getMaDanhMuc())
                        .toList();
        List<DonViTinh> dv =
                units.stream()
                        .filter(
                                d ->
                                        d.isTrangThai()
                                                || d.getMaDonViTinh() == draft.getMaDonViTinh())
                        .toList();
        if (nhom.isEmpty() || dv.isEmpty()) {
            ThongBaoDialog.showMessageDialog(
                    this, "Cần có danh mục và đơn vị tính đang hoạt động.");
            return;
        }
        SanPhamDialog form = new SanPhamDialog(draft, List.copyOf(all), nhom, dv, old == null);
        form.onSave(item -> execute("save", item, old, form));
        form.mo(this);
    }

    public void taiLai() {
        execute("load", null, null, null);
    }

    private void setBusy(boolean on) {
        busy = on;
        for (JComponent b :
                new JComponent[] {search, category, status, add, excel, reload, cards, rows})
            b.setEnabled(!on);
        for (AbstractButton b : itemButtons) b.setEnabled(!on);
        if (on) {
            prev.setEnabled(false);
            next.setEnabled(false);
        } else {
            int last = Math.max(0, (filtered.size() - 1) / SIZE);
            prev.setEnabled(page > 0);
            next.setEnabled(page < last);
        }
    }

    private String errorText(Throwable err) {
        if (err instanceof java.sql.SQLException sql
                && (sql.getErrorCode() == 2601
                        || sql.getErrorCode() == 2627
                        || "23505".equals(sql.getSQLState())))
            return "Mã vạch đã tồn tại. Vui lòng chọn mã khác.";
        return err.getMessage() == null ? "Không thể thực hiện thao tác." : err.getMessage();
    }

    private void execute(String op, SanPham item, SanPham previous, SanPhamDialog form) {
        if (busy || !Session.active(session) || (!op.equals("load") && !manager())) return;
        setBusy(true);
        feedback.setForeground(MUTED);
        feedback.setText("Đang xử lý…");
        if (form != null) form.setBusy(true);
        new SwingWorker<Snapshot, Void>() {
            boolean written;

            protected Snapshot doInBackground() throws Exception {
                if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
                switch (op) {
                    case "save" -> service.luu(item, previous);
                    case "toggle" -> service.doiTrangThai(item);
                    case "delete" -> service.xoa(item);
                }
                written = !op.equals("load");
                return new Snapshot(service.layDanhSach(), service.danhMuc(), service.donVi());
            }

            protected void done() {
                try {
                    Snapshot data = get();
                    if (!Session.active(session)) return;
                    int oldCat =
                            category.getSelectedIndex() > 0
                                            && category.getSelectedIndex() <= groups.size()
                                    ? groups.get(category.getSelectedIndex() - 1).getMaDanhMuc()
                                    : -1;
                    loadingFilters = true;
                    groups = data.categories();
                    units = data.units();
                    all.clear();
                    all.addAll(data.products());
                    category.removeAllItems();
                    category.addItem("Tất cả danh mục");
                    int idx = 0;
                    for (DanhMuc d : groups) {
                        category.addItem(d.getTenDanhMuc());
                        if (d.getMaDanhMuc() == oldCat) idx = category.getItemCount() - 1;
                    }
                    if (op.equals("save")) {
                        search.setText("");
                        status.setSelectedIndex(0);
                        idx = 0;
                    }
                    category.setSelectedIndex(idx);
                    loadingFilters = false;
                    setBusy(false);
                    filter(item == null ? 0 : item.getMaSanPham());
                    feedback.setForeground(GREEN);
                    feedback.setText(written ? "Đã lưu thay đổi." : "Đã tải danh sách thực phẩm.");
                    feedback.setToolTipText(feedback.getText());
                    if (form != null) form.saved();
                } catch (Exception e) {
                    Throwable err = e.getCause() == null ? e : e.getCause();
                    String msg = errorText(err);
                    if (written && form != null) form.saved();
                    else if (form != null) {
                        form.setBusy(false);
                        form.showError(msg, null);
                    }
                    feedback.setForeground(RED);
                    feedback.setText(written ? "Đã ghi dữ liệu, hãy tải lại danh sách." : msg);
                    feedback.setToolTipText(msg);
                    if (written) {
                        all.clear();
                        filtered.clear();
                        render();
                    }
                } finally {
                    loadingFilters = false;
                    setBusy(false);
                }
            }
        }.execute();
    }

    static final class Photo extends JComponent {
        private BufferedImage image;

        Photo(BufferedImage image) {
            this.image = image;
            setOpaque(false);
        }

        void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics gg) {
            Graphics2D g = (Graphics2D) gg.create();
            try {
                paint(g, image, getWidth(), getHeight());
            } finally {
                g.dispose();
            }
        }

        private static void paint(Graphics2D g, BufferedImage image, int w, int h) {
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (image != null) {
                double scale =
                        Math.min(
                                (double) Math.max(1, w - 6) / image.getWidth(),
                                (double) Math.max(1, h - 6) / image.getHeight());
                int iw = Math.max(1, (int) (scale * image.getWidth())),
                        ih = Math.max(1, (int) (scale * image.getHeight()));
                g.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
            } else {
                g.setColor(BG);
                g.fillRoundRect(3, 3, Math.max(0, w - 6), Math.max(0, h - 6), 12, 12);
                g.setColor(MUTED);
                int cx = w / 2, cy = h / 2;
                int k = Math.max(8, Math.min(32, Math.min(w, h) / 3));
                g.setStroke(new BasicStroke(1.6f));
                g.drawRoundRect(cx - k / 2, cy - k / 2, k, k, 5, 5);
                g.drawOval(cx - k / 4, cy - k / 4, 4, 4);
                g.drawPolyline(
                        new int[] {cx - k / 2 + 2, cx, cx + k / 2 - 2},
                        new int[] {cy + k / 3, cy - 1, cy + k / 3},
                        3);
            }
        }

        static BufferedImage thumbnail(BufferedImage img, int w, int h) {
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            paint(g, img, w, h);
            g.dispose();
            return out;
        }
    }

    // Xuất tất cả các trang đang khớp với bộ lọc.
    private void exportExcel() {
        if (busy || !manager()) return;
        if (filtered.isEmpty()) {
            ThongBaoDialog.showMessageDialog(this, "Không có sản phẩm để xuất.");
            return;
        }
        JFileChooser chon = new JFileChooser();
        chon.setDialogTitle("Xuất danh sách thực phẩm");
        chon.setSelectedFile(new File("FreshMart.xlsx"));
        chon.setAcceptAllFileFilterUsed(false);
        chon.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
        if (chon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chon.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            file = new File(file.getAbsolutePath() + ".xlsx");
        }
        if (file.exists()) {
            int traLoi =
                    ThongBaoDialog.showConfirmDialog(
                            this,
                            "Ghi đè " + file.getName() + "?",
                            "Xác nhận",
                            JOptionPane.YES_NO_OPTION);
            if (traLoi != JOptionPane.YES_OPTION) return;
        }
        try {
            ghiExcel(file);
            ThongBaoDialog.showMessageDialog(
                    this, "Đã xuất " + filtered.size() + " sản phẩm.\n" + file.getAbsolutePath());
        } catch (IOException e) {
            ThongBaoDialog.showMessageDialog(
                    this,
                    "Không thể lưu. Hãy đóng file đang mở trong Excel"
                            + " hoặc chọn thư mục khác.\n"
                            + e.getMessage());
        }
    }

    void ghiExcel(File file) throws IOException {
        try (XSSFWorkbook excel = new XSSFWorkbook()) {
            Sheet trang = excel.createSheet("Thực phẩm");
            int[] rong = {8, 13, 32, 20, 23, 12, 20, 14, 19};
            String[] headers = {
                "STT",
                "Mã SP",
                "Tên thực phẩm",
                "Mã vạch",
                "Danh mục",
                "Đơn vị",
                "Giá bán",
                "Tồn kho",
                "Trạng thái"
            };

            // Tiêu đề trắng trên nền xanh.
            CellStyle tieuDe = excel.createCellStyle();
            org.apache.poi.ss.usermodel.Font chu = excel.createFont();
            chu.setBold(true);
            chu.setColor(IndexedColors.WHITE.getIndex());
            tieuDe.setFont(chu);
            tieuDe.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            tieuDe.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            org.apache.poi.ss.usermodel.Row dau = trang.createRow(0);
            dau.setHeightInPoints(25);
            for (int i = 0; i < 9; i++) {
                trang.setColumnWidth(i, rong[i] * 256);
                dau.createCell(i).setCellValue(headers[i]);
                dau.getCell(i).setCellStyle(tieuDe);
            }
            CellStyle tien = excel.createCellStyle();
            tien.setDataFormat(excel.createDataFormat().getFormat("#,##0.## \"đ\""));

            // Mã vạch là chuỗi để giữ số 0 đầu. Giá bán và tồn kho là số.
            int stt = 1;
            for (SanPham sp : filtered) {
                org.apache.poi.ss.usermodel.Row dong = trang.createRow(stt);
                dong.setHeightInPoints(20);
                dong.createCell(0).setCellValue(stt);
                dong.createCell(1).setCellValue(sp.code());
                dong.createCell(2).setCellValue(sp.getTenSanPham());
                dong.createCell(3).setCellValue(sp.getMaVach());
                dong.createCell(4).setCellValue(sp.getTenDanhMuc());
                dong.createCell(5).setCellValue(sp.getTenDonViTinh());
                dong.createCell(6).setCellValue(sp.getGiaBan().doubleValue());
                dong.getCell(6).setCellStyle(tien);
                dong.createCell(7).setCellValue(sp.getTonKho().doubleValue());
                dong.createCell(8).setCellValue(sp.state());
                stt++;
            }
            trang.createFreezePane(0, 1);
            trang.setAutoFilter(new CellRangeAddress(0, filtered.size(), 0, 8));
            try (FileOutputStream out = new FileOutputStream(file)) {
                excel.write(out);
            }
        }
    }
}
