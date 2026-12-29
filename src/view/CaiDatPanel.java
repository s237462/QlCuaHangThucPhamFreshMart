package view;

import dao.CaiDatDAO.Log;

import model.CaiDat;

import service.CaiDatService;

import util.Session;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

@SuppressWarnings("serial")
public final class CaiDatPanel extends JPanel {
    private static final Color BG = new Color(0xf0f5f3),
            INK = new Color(0x193c34),
            MUTED = new Color(0x607671),
            GREEN = new Color(0x087857),
            MINT = new Color(0xdff5e9),
            LINE = new Color(0xdfe9e4),
            WHITE = Color.WHITE;
    private static final String[] NAMES = {
        "Thông tin cửa hàng",
        "Bán hàng & hóa đơn",
        "Tích điểm",
        "Cảnh báo hàng hóa",
        "Nhật ký hoạt động",
        "Trợ lý AI"
    };
    private static final String[] ICONS = {
        "Kho hàng", "Hóa đơn", "Khách hàng", "Hạn sử dụng", "Thống kê", "Cài đặt"
    };
    private final Session session = Session.get();
    private final CaiDatService service = new CaiDatService();
    private final CaiDatAIPanel aiSettings = new CaiDatAIPanel();
    private CaiDat loaded;
    private byte[] logo;
    private boolean busy, loadingFields;
    private int active;
    private final JLabel title = label(NAMES[0], 24, INK, true),
            message = label("Đang tải cài đặt…", 13, MUTED, false);
    private final JButton[] navigation = new JButton[NAMES.length];
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards), foot = transparent(new BorderLayout(8, 0));
    private final JButton save = button("Lưu thay đổi", true),
            cancel = button("Hủy", false),
            reload = button("Làm mới", false);
    private final JTextField ten = field(),
            diaChi = field(),
            sdt = field(),
            email = field(),
            tieuDe = field(),
            camOn = field();
    private final JComboBox<Integer> khoGiay = new JComboBox<>(new Integer[] {80, 58});
    private final JCheckBox inSauBan = check("Mở hộp thoại in sau khi thanh toán"),
            hienDiem = check("Hiển thị điểm thành viên trên hóa đơn"),
            batDiem = check("Bật tích điểm thành viên");
    private final JTextField tienTich = field(),
            diemTich = field(),
            diemDoi = field(),
            tienDoi = field(),
            canhBao = field(),
            khanCap = field(),
            ton = field();
    private final JLabel logoView = label("FreshMart", 15, GREEN, true),
            receiptLogo = label("", 15, GREEN, true);
    private final JLabel example = label("", 14, INK, false);
    private final JTextArea receipt = new JTextArea();
    private final JComboBox<String> logRange =
            new JComboBox<>(
                    new String[] {"7 ngày gần nhất", "30 ngày gần nhất", "Hôm nay", "Năm nay"});
    private final JComboBox<String> account = new JComboBox<>(new String[] {"Tất cả tài khoản"}),
            action = new JComboBox<>(new String[] {"Tất cả hoạt động"});
    private final JButton logsRefresh = button("Làm mới", true);
    private final JLabel logsCount = label("", 13, MUTED, false);
    private final DefaultTableModel logModel =
            new DefaultTableModel(
                    new String[] {"Thời gian", "Tài khoản", "Hoạt động", "Chi tiết"}, 0) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
    private final JTable logTable = new JTable(logModel);
    private List<Log> logs = List.of();

    public CaiDatPanel() {
        super(new BorderLayout(16, 0));
        if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được mở cài đặt.");
        setBackground(BG);
        setBorder(new EmptyBorder(20, 20, 20, 20));
        var nav = round();
        nav.setLayout(new BorderLayout(0, 14));
        nav.setPreferredSize(new Dimension(253, 500));
        nav.setBorder(new EmptyBorder(18, 12, 16, 12));
        nav.add(label("Cài đặt hệ thống", 19, INK, true), BorderLayout.NORTH);
        var menu = transparent(new GridLayout(0, 1, 0, 8));
        for (int i = 0; i < NAMES.length; i++) {
            final int index = i;
            var b = button(NAMES[i], false);
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setPreferredSize(new Dimension(226, 49));
            b.setIconTextGap(10);
            b.addActionListener(e -> select(index));
            menu.add(b);
            navigation[i] = b;
        }
        var top = transparent(new BorderLayout());
        top.add(menu, BorderLayout.NORTH);
        nav.add(top);
        add(nav, BorderLayout.WEST);
        var page = round();
        page.setBorder(new EmptyBorder(22, 26, 18, 26));
        page.setLayout(new BorderLayout(0, 20));
        var heading = transparent(new BorderLayout());
        heading.add(title);
        heading.add(reload, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);
        body.setOpaque(false);
        body.add(scroll(store()), "0");
        body.add(scroll(sales()), "1");
        body.add(scroll(points()), "2");
        body.add(scroll(warnings()), "3");
        body.add(journal(), "4");
        body.add(scroll(aiSettings), "5");
        page.add(body);
        var buttons = transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        buttons.add(cancel);
        buttons.add(save);
        foot.add(message);
        foot.add(buttons, BorderLayout.EAST);
        foot.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                        new EmptyBorder(14, 0, 0, 0)));
        page.add(foot, BorderLayout.SOUTH);
        add(page);
        save.addActionListener(e -> save());
        cancel.addActionListener(
                e -> {
                    if (loaded != null) {
                        populate(loaded);
                        message.setText("Đã bỏ thay đổi chưa lưu.");
                    }
                });
        reload.addActionListener(e -> load());
        for (var f :
                List.of(
                        ten, diaChi, sdt, email, tieuDe, camOn, tienTich, diemTich, tienDoi,
                        diemDoi, canhBao, khanCap, ton))
            f.getDocument()
                    .addDocumentListener(
                            new DocumentListener() {
                                public void insertUpdate(DocumentEvent e) {
                                    preview();
                                }

                                public void removeUpdate(DocumentEvent e) {
                                    preview();
                                }

                                public void changedUpdate(DocumentEvent e) {
                                    preview();
                                }
                            });
        for (var b : List.of(hienDiem, batDiem, inSauBan)) b.addActionListener(e -> preview());
        khoGiay.addActionListener(e -> preview());
        logRange.addActionListener(e -> loadLogs());
        logsRefresh.addActionListener(e -> loadLogs());
        account.addActionListener(e -> filterLogs());
        action.addActionListener(e -> filterLogs());
        select(0);
        enableSave(false);
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        load();
                });
    }

    private static JLabel label(String s, int n, Color color, boolean bold) {
        var l = new JLabel(s);
        l.setForeground(color);
        l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) n));
        return l;
    }

    private static JPanel transparent(LayoutManager l) {
        var p = new JPanel(l);
        p.setOpaque(false);
        return p;
    }

    private static JPanel round() {
        var p = new RoundedPanel(18);
        p.setBackground(WHITE);
        return p;
    }

    private static JButton button(String s, boolean main) {
        var b = new JButton(s);
        b.setForeground(main ? WHITE : INK);
        b.setBackground(main ? GREEN : new Color(0xf0f5f3));
        b.setMargin(new Insets(10, 16, 10, 16));
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        return b;
    }

    private static JCheckBox check(String s) {
        var c = new JCheckBox(s);
        c.setForeground(INK);
        c.setOpaque(false);
        c.setFont(c.getFont().deriveFont(15f));
        c.setIconTextGap(14);
        c.setHorizontalTextPosition(SwingConstants.LEFT);
        Icon toggle =
                new Icon() {
                    public int getIconWidth() {
                        return 48;
                    }

                    public int getIconHeight() {
                        return 27;
                    }

                    public void paintIcon(Component comp, Graphics graphics, int x, int y) {
                        var b = (JCheckBox) comp;
                        var g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(b.isSelected() ? GREEN : new Color(0xa7b6b0));
                        g.fillRoundRect(x, y, 48, 27, 27, 27);
                        g.setColor(WHITE);
                        g.fillOval(x + (b.isSelected() ? 24 : 3), y + 3, 21, 21);
                        g.dispose();
                    }
                };
        c.setIcon(toggle);
        c.setSelectedIcon(toggle);
        return c;
    }

    private static JTextField field() {
        var f = new JTextField();
        f.setPreferredSize(new Dimension(120, 43));
        return f;
    }

    private static JPanel stack() {
        var p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(4, 2, 4, 6));
        return p;
    }

    private static void line(JPanel p, Component c, int height, int gap) {
        var q = transparent(new BorderLayout());
        q.add(c);
        q.setAlignmentX(LEFT_ALIGNMENT);
        q.setPreferredSize(new Dimension(20, height));
        q.setMinimumSize(new Dimension(0, height));
        q.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        p.add(q);
        if (gap > 0) p.add(Box.createVerticalStrut(gap));
    }

    private static JPanel input(String text, JComponent c) {
        var p = transparent(new BorderLayout(0, 8));
        p.add(label(text, 14, INK, true), BorderLayout.NORTH);
        p.add(c);
        return p;
    }

    private static JPanel two(Component one, Component two) {
        var p = transparent(new GridLayout(1, 2, 18, 0));
        p.add(one);
        p.add(two);
        return p;
    }

    private static JScrollPane scroll(Component p) {
        var s = new JScrollPane(p);
        s.setBorder(null);
        s.getViewport().setOpaque(false);
        s.setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return s;
    }

    private static JPanel note(Component c) {
        var p = new RoundedPanel(12);
        p.setBackground(new Color(0xedf7f2));
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(12, 16, 12, 16));
        p.add(c);
        return p;
    }

    private JPanel store() {
        var p = stack();
        line(p, label("Logo cửa hàng", 16, INK, true), 28, 8);
        var image = transparent(new BorderLayout(14, 0));
        logoView.setOpaque(true);
        logoView.setBackground(MINT);
        logoView.setHorizontalAlignment(SwingConstants.CENTER);
        logoView.setPreferredSize(new Dimension(115, 115));
        image.add(logoView, BorderLayout.WEST);
        var choose = button("Chọn ảnh", false);
        choose.addActionListener(e -> chooseLogo());
        var clear = button("Bỏ ảnh", false);
        clear.addActionListener(
                e -> {
                    if (!busy && loaded != null) {
                        logo = null;
                        preview();
                    }
                });
        var controls = stack();
        var row = transparent(new FlowLayout(FlowLayout.LEFT, 7, 0));
        row.add(choose);
        row.add(clear);
        line(controls, row, 48, 8);
        line(controls, label("PNG, JPG · ≤ 2 MB · ≤ 2000 × 2000 px", 13, MUTED, false), 25, 0);
        image.add(controls);
        line(p, image, 115, 26);
        line(p, input("Tên cửa hàng *", ten), 77, 20);
        line(p, two(input("Số điện thoại", sdt), input("Email", email)), 77, 20);
        line(p, input("Địa chỉ cửa hàng", diaChi), 77, 24);
        line(
                p,
                note(
                        label(
                                "Thông tin này được sử dụng khi in hoặc lưu PDF hóa đơn.",
                                14,
                                GREEN,
                                false)),
                57,
                0);
        return p;
    }

    private JPanel sales() {
        var p = transparent(new GridLayout(1, 2, 18, 0));
        var left = stack();
        line(left, input("Tiêu đề hóa đơn *", tieuDe), 77, 20);
        line(left, input("Khổ giấy (mm)", khoGiay), 77, 20);
        line(left, input("Lời cảm ơn", camOn), 77, 23);
        line(left, inSauBan, 43, 10);
        line(left, hienDiem, 43, 16);
        line(left, note(label("Hộp thoại in cho phép chọn máy in.", 13, GREEN, false)), 52, 0);
        p.add(left);
        var preview = round();
        preview.setBackground(BG);
        preview.setLayout(new BorderLayout(0, 12));
        preview.setBorder(new EmptyBorder(16, 16, 16, 16));
        var label = label("Xem trước hóa đơn", 17, INK, true);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        preview.add(label, BorderLayout.NORTH);
        var ticket = new JPanel(new BorderLayout());
        ticket.setBackground(WHITE);
        ticket.setBorder(new EmptyBorder(16, 10, 16, 10));
        receiptLogo.setHorizontalAlignment(SwingConstants.CENTER);
        ticket.add(receiptLogo, BorderLayout.NORTH);
        receipt.setEditable(false);
        receipt.setOpaque(false);
        receipt.setForeground(INK);
        receipt.setFont(new Font("Monospaced", Font.PLAIN, 13));
        receipt.setLineWrap(true);
        receipt.setWrapStyleWord(true);
        receipt.setMargin(new Insets(12, 6, 8, 6));
        ticket.add(receipt);
        preview.add(ticket);
        p.add(preview);
        p.setPreferredSize(new Dimension(720, 574));
        return p;
    }

    private JPanel points() {
        var p = stack();
        line(p, batDiem, 44, 22);
        line(p, new JSeparator(), 2, 23);
        line(p, label("Quy tắc tích điểm", 19, INK, true), 34, 12);
        line(
                p,
                two(
                        input("Số tiền đã thanh toán (đ)", tienTich),
                        input("Điểm nhận được", diemTich)),
                77,
                30);
        line(p, label("Quy tắc đổi điểm", 19, INK, true), 34, 12);
        line(
                p,
                two(input("Số điểm mỗi lần đổi", diemDoi), input("Số tiền giảm (đ)", tienDoi)),
                77,
                25);
        line(p, note(example), 67, 15);
        line(
                p,
                label(
                        "Điểm cũ vẫn được giữ. Tỷ lệ mới áp dụng cho đơn bán sau khi lưu.",
                        13,
                        MUTED,
                        false),
                28,
                0);
        return p;
    }

    private JPanel warnings() {
        var p = stack();
        line(p, label("Hạn sử dụng", 19, INK, true), 33, 14);
        line(
                p,
                two(
                        input("Cảnh báo sắp hết hạn (ngày)", canhBao),
                        input("Cần xử lý ngay (ngày)", khanCap)),
                77,
                24);
        var tags = transparent(new GridLayout(1, 4, 8, 0));
        String[] names = {"Còn hạn", "Sắp hết hạn", "Cần xử lý", "Đã hết hạn"};
        Color[] fills = {MINT, new Color(0xfff2dc), new Color(0xffe6d9), new Color(0xfce7e7)};
        for (int i = 0; i < 4; i++) {
            var l = label(names[i], 13, INK, true);
            l.setOpaque(true);
            l.setBackground(fills[i]);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            tags.add(l);
        }
        line(p, tags, 40, 30);
        line(p, new JSeparator(), 2, 24);
        line(p, label("Tồn kho", 19, INK, true), 33, 12);
        line(p, input("Mức tồn tối thiểu mặc định", ton), 77, 20);
        line(
                p,
                note(
                        label(
                                "Áp dụng cho sản phẩm mới. Sản phẩm hiện có giữ mức tồn riêng.",
                                13,
                                GREEN,
                                false)),
                62,
                0);
        return p;
    }

    private JPanel journal() {
        var p = transparent(new BorderLayout(0, 14));
        var filters = transparent(new GridLayout(1, 4, 9, 0));
        for (var c : List.of(logRange, account, action, logsRefresh)) filters.add(c);
        p.add(filters, BorderLayout.NORTH);
        logTable.setFillsViewportHeight(true);
        logTable.setRowHeight(51);
        logTable.setSelectionBackground(MINT);
        logTable.setSelectionForeground(INK);
        logTable.getTableHeader().setReorderingAllowed(false);
        logTable.getTableHeader().setBackground(new Color(0xe8f2ee));
        logTable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        logTable.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean selected, boolean focus, int r, int c) {
                        super.getTableCellRendererComponent(t, v, selected, false, r, c);
                        setBorder(new EmptyBorder(0, 8, 0, 8));
                        setForeground(c == 2 ? GREEN : INK);
                        setBackground(selected ? MINT : r % 2 == 0 ? WHITE : new Color(0xf6faf8));
                        setToolTipText(Objects.toString(v, ""));
                        return this;
                    }
                });
        var s = new JScrollPane(logTable);
        s.setBorder(BorderFactory.createLineBorder(LINE));
        p.add(s);
        p.add(logsCount, BorderLayout.SOUTH);
        return p;
    }

    void select(int i) {
        if (active == 5 && i != 5) aiSettings.roiTrang();
        active = i;
        title.setText(NAMES[i]);
        cards.show(body, Integer.toString(i));
        foot.setVisible(i < 4);
        reload.setVisible(i < 4);
        for (int j = 0; j < navigation.length; j++) {
            var n = navigation[j];
            n.setBackground(j == i ? MINT : WHITE);
            n.setForeground(j == i ? GREEN : MUTED);
            n.setIcon(new MenuIcon(ICONS[j], j == i ? GREEN : MUTED));
        }
        if (i == 4 && isShowing()) loadLogs();
        if (i == 5) aiSettings.moTrang();
        if (i < 4 && loaded == null && isShowing()) load();
    }

    private void enableSave(boolean ok) {
        save.setEnabled(ok);
        cancel.setEnabled(ok);
        reload.setEnabled(!busy);
        for (var f :
                List.of(
                        ten, diaChi, sdt, email, tieuDe, camOn, tienTich, diemTich, diemDoi,
                        tienDoi, canhBao, khanCap, ton)) f.setEditable(ok);
        for (var c : List.of(khoGiay, inSauBan, hienDiem, batDiem)) c.setEnabled(ok);
    }

    private void load() {
        if (busy || !Session.active(session)) return;
        if (active == 5) {
            aiSettings.moTrang();
            return;
        }
        if (active == 4) {
            loadLogs();
            return;
        }
        busy = true;
        enableSave(false);
        message.setText("Đang tải cấu hình…");
        new SwingWorker<CaiDat, Void>() {
            protected CaiDat doInBackground() throws Exception {
                return CaiDatService.capNhat();
            }

            protected void done() {
                if (!Session.active(session)) return;
                busy = false;
                try {
                    loaded = get();
                    populate(loaded);
                    message.setText("Thay đổi có hiệu lực sau khi lưu.");
                } catch (Exception ex) {
                    loaded = null;
                    message.setText(
                            "Không tải được. Kiểm tra kết nối và script CapNhatCaiDat.sql.");
                    error(ex);
                }
                enableSave(loaded != null);
            }
        }.execute();
    }

    void populate(CaiDat d) {
        loaded = d;
        loadingFields = true;
        ten.setText(d.ten());
        diaChi.setText(d.diaChi());
        sdt.setText(d.sdt());
        email.setText(d.email());
        logo = d.logo();
        tieuDe.setText(d.tieuDe());
        khoGiay.setSelectedItem(d.khoGiay());
        camOn.setText(d.camOn());
        inSauBan.setSelected(d.inSauBan());
        hienDiem.setSelected(d.hienDiem());
        batDiem.setSelected(d.batDiem());
        tienTich.setText("" + d.tienTich());
        diemTich.setText("" + d.diemTich());
        diemDoi.setText("" + d.diemDoi());
        tienDoi.setText("" + d.tienDoi());
        canhBao.setText("" + d.canhBao());
        khanCap.setText("" + d.khanCap());
        ton.setText(d.tonMacDinh().stripTrailingZeros().toPlainString());
        loadingFields = false;
        preview();
        enableSave(!busy);
        message.setText("Thay đổi có hiệu lực sau khi lưu.");
    }

    private static int number(JTextField f) {
        return Integer.parseInt(f.getText().strip());
    }

    CaiDat read() {
        try {
            return new CaiDat(
                    loaded.phienBan(),
                    ten.getText().strip(),
                    diaChi.getText().strip(),
                    sdt.getText().strip(),
                    email.getText().strip(),
                    logo,
                    tieuDe.getText().strip(),
                    (Integer) khoGiay.getSelectedItem(),
                    camOn.getText().strip(),
                    inSauBan.isSelected(),
                    hienDiem.isSelected(),
                    batDiem.isSelected(),
                    number(tienTich),
                    number(diemTich),
                    number(diemDoi),
                    number(tienDoi),
                    number(canhBao),
                    number(khanCap),
                    new BigDecimal(ton.getText().strip().replace(',', '.')));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Các trường số cần nhập đúng định dạng, không nhập chữ.");
        }
    }

    private void save() {
        if (busy || loaded == null || !Session.active(session)) return;
        CaiDat d;
        try {
            d = read();
            CaiDatService.kiemTra(d);
        } catch (Exception e) {
            error(e);
            return;
        }
        busy = true;
        enableSave(false);
        message.setText("Đang lưu…");
        new SwingWorker<CaiDat, Void>() {
            protected CaiDat doInBackground() throws Exception {
                return service.luu(d);
            }

            protected void done() {
                if (!Session.active(session)) return;
                busy = false;
                try {
                    populate(get());
                    message.setText("Đã lưu thay đổi.");
                } catch (Exception e) {
                    message.setText("Chưa lưu được. Kiểm tra thông báo.");
                    error(e);
                }
                enableSave(loaded != null);
            }
        }.execute();
    }

    private void chooseLogo() {
        if (busy || loaded == null) return;
        var f = new JFileChooser();
        f.setFileFilter(
                new javax.swing.filechooser.FileNameExtensionFilter(
                        "Ảnh PNG, JPG", "png", "jpg", "jpeg"));
        if (f.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            var file = f.getSelectedFile().toPath();
            if (Files.size(file) > 2 * 1024 * 1024) throw new IOException("Ảnh quá 2 MB.");
            var bytes = Files.readAllBytes(file);
            CaiDatService.kiemTraAnh(bytes);
            logo = bytes;
            preview();
        } catch (Exception e) {
            error(e);
        }
    }

    private static ImageIcon icon(byte[] b, int size) {
        if (b == null) return null;
        try {
            var im = ImageIO.read(new ByteArrayInputStream(b));
            if (im == null) return null;
            double scale = Math.min(size / (double) im.getWidth(), size / (double) im.getHeight());
            return new ImageIcon(
                    im.getScaledInstance(
                            Math.max(1, (int) (im.getWidth() * scale)),
                            Math.max(1, (int) (im.getHeight() * scale)),
                            Image.SCALE_SMOOTH));
        } catch (IOException ex) {
            return null;
        }
    }

    private void preview() {
        if (loadingFields) return;
        var image = icon(logo, 92);
        logoView.setIcon(image);
        logoView.setText(image == null ? "FreshMart" : "");
        receiptLogo.setIcon(icon(logo, 64));
        receiptLogo.setVisible(logo != null);
        try {
            var fmt = java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
            int amount = number(tienTich), points = number(diemTich);
            long earn = amount > 0 ? (250000L / amount) * points : 0;
            example.setText(
                    !batDiem.isSelected()
                            ? "Chương trình tích và đổi điểm đang tắt."
                            : "Ví dụ: Hóa đơn 250.000 đ → " + fmt.format(earn) + " điểm.");
            long sample = amount > 0 && batDiem.isSelected() ? 40000L / amount * points : 0;
            receipt.setText(
                    ten.getText()
                            + "\n"
                            + diaChi.getText()
                            + "\n"
                            + sdt.getText()
                            + "\n"
                            + email.getText()
                            + "\n\n"
                            + tieuDe.getText()
                            + "\nKhổ "
                            + khoGiay.getSelectedItem()
                            + " mm · Minh họa\n"
                            + "——————————————\n"
                            + "Sữa Vinamilk × 5\n"
                            + "                     40.000 đ\n"
                            + "——————————————\n"
                            + "Thanh toán           40.000 đ\n"
                            + (hienDiem.isSelected()
                                    ? "Điểm tích lũy        +" + sample + "\n"
                                    : "")
                            + "\n"
                            + camOn.getText());
            receipt.setCaretPosition(0);
        } catch (RuntimeException e) {
            example.setText("Nhập tỷ lệ điểm hợp lệ để xem ví dụ.");
        }
    }

    private boolean logBusy;

    private void loadLogs() {
        if (logBusy || !Session.active(session)) return;
        logBusy = true;
        logsRefresh.setEnabled(false);
        logRange.setEnabled(false);
        logsCount.setText("Đang tải nhật ký…");
        LocalDate b = LocalDate.now();
        LocalDate a =
                switch (logRange.getSelectedIndex()) {
                    case 1 -> b.minusDays(29);
                    case 2 -> b;
                    case 3 -> b.withDayOfYear(1);
                    default -> b.minusDays(6);
                };
        new SwingWorker<List<Log>, Void>() {
            protected List<Log> doInBackground() throws Exception {
                return service.nhatKy(a, b);
            }

            protected void done() {
                if (!Session.active(session)) return;
                logBusy = false;
                logsRefresh.setEnabled(true);
                logRange.setEnabled(true);
                try {
                    showLogs(get());
                } catch (Exception e) {
                    logs = List.of();
                    filterLogs();
                    logsCount.setText("Không tải được nhật ký.");
                    error(e);
                }
            }
        }.execute();
    }

    void showLogs(List<Log> ds) {
        logs = ds;
        var names = new TreeSet<String>();
        var actions = new TreeSet<String>();
        for (var a : ds) {
            names.add(a.ten());
            actions.add(a.hd());
        }
        account.removeAllItems();
        account.addItem("Tất cả tài khoản");
        names.forEach(account::addItem);
        action.removeAllItems();
        action.addItem("Tất cả hoạt động");
        actions.forEach(action::addItem);
        filterLogs();
    }

    void filterLogs() {
        logModel.setRowCount(0);
        var tf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        for (var a : logs)
            if ((account.getSelectedIndex() <= 0 || a.ten().equals(account.getSelectedItem()))
                    && (action.getSelectedIndex() <= 0 || a.hd().equals(action.getSelectedItem())))
                logModel.addRow(new Object[] {tf.format(a.ngay()), a.ten(), a.hd(), a.noiDung()});
        logsCount.setText(
                logModel.getRowCount()
                        + " hoạt động"
                        + (logs.size() == 2000 ? " · Hiển thị tối đa 2.000 bản ghi mới nhất" : ""));
    }

    private void error(Throwable e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        ThongBaoDialog.showMessageDialog(
                this,
                Objects.toString(cause.getMessage(), "Có lỗi xảy ra."),
                "Cài đặt",
                JOptionPane.WARNING_MESSAGE);
    }
}