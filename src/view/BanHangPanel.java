package view;

import model.BanHang;
import model.BanHang.*;
import model.GioHang;

import service.BanHangService;
import service.CaiDatService;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.text.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.event.*;

@SuppressWarnings("serial")
public class BanHangPanel extends JPanel {
    static final Color XANH = new Color(0x087653),
            CHU = new Color(0x153a30),
            NEN = new Color(0xeff5f2),
            MO = new Color(0x536c64),
            DO = new Color(0xb82e30),
            MINT = new Color(0xdef5e7),
            CAM = new Color(0xb24a08);
    private final BanHangService service = new BanHangService();
    private final GioHang gio = new GioHang();
    private DuLieu data;
    private boolean ban;
    private int maCho, diemCho;

    void chonDoi(int ma, int diem) {
        maCho = ma;
        diemCho = diem;
    }

    private int trang = 0, soCot = 3;
    private String nhom = "";
    private final JTextField tim = new JTextField();
    private final JPanel trai = hop(new BorderLayout(0, 10), 10),
            phai = hop(new BorderLayout(0, 10), 12);
    private final JPanel luoi = new JPanel(),
            danhMuc = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
    private final JPanel hang = new JPanel();
    private final JLabel bao = chu("Đang tải…", 12, MO),
            phan = chu("", 13, MO),
            dem = chu("Giỏ hàng", 21, CHU);
    private final JLabel tam = chu("", 14, CHU), giam = chu("", 14, XANH), tong = chu("", 21, XANH);
    private final JButton tai = nut("Tải lại", NEN, CHU),
            truoc = nut("‹", NEN, CHU),
            sau = nut("›", NEN, CHU),
            xoa = nut("Xóa tất cả", new Color(0xffeeee), DO),
            tra = nut("Kiểm tra hóa đơn (F9)", XANH, Color.WHITE);
    private final JComboBox<Nguoi> kh = new JComboBox<>();

    static JPanel hop(LayoutManager l, int n) {
        JPanel p = new JPanel(l);
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(n, n, n, n));
        return p;
    }

    static JLabel chu(String s, int size, Color c) {
        JLabel l = new JLabel(s);
        l.putClientProperty("html.disable", true);
        l.setFont(l.getFont().deriveFont(size < 14 ? Font.PLAIN : Font.BOLD, (float) size));
        l.setForeground(c);
        return l;
    }

    static JButton nut(String s, Color bg, Color fg) {
        JButton b = new JButton(s);
        b.setForeground(fg);
        b.setBackground(bg);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
        b.setMargin(new Insets(7, 10, 7, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JPanel cap(Component a, Component b) {
        JPanel p = hop(new BorderLayout(5, 0), 0);
        p.setOpaque(false);
        p.add(a);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    static String so(BigDecimal n) {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(n);
    }

    static String tien(BigDecimal n) {
        return so(n) + " đ";
    }

    static String ten(Nguoi n) {
        return n.id() == 0 ? n.ten() : n.ten() + " (#" + n.id() + ")";
    }

    static void nguoi(JComboBox<Nguoi> box, String prompt) {
        box.setRenderer(
                new DefaultListCellRenderer() {
                    public Component getListCellRendererComponent(
                            JList<?> l, Object v, int i, boolean s, boolean f) {
                        return super.getListCellRendererComponent(
                                l, v instanceof Nguoi n ? ten(n) : prompt, i, s, f);
                    }
                });
    }

    static JScrollPane cuon(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(null);
        s.getViewport().setBackground(Color.WHITE);
        s.getVerticalScrollBar().setUnitIncrement(24);
        return s;
    }

    private String key(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd');
    }

    public BanHangPanel() {
        super(new BorderLayout(12, 0));
        setBackground(NEN);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(trai);
        add(phai, BorderLayout.EAST);
        JPanel dau = hop(new BorderLayout(0, 9), 0);
        tim.putClientProperty(
                "JTextField.placeholderText", "Tìm sản phẩm hoặc quét mã vạch rồi nhấn Enter");
        tim.putClientProperty("JTextField.showClearButton", true);
        tim.setPreferredSize(new Dimension(110, 40));
        dau.add(cap(tim, tai), BorderLayout.NORTH);
        danhMuc.setBackground(Color.WHITE);
        JScrollPane dm = cuon(danhMuc);
        dm.setPreferredSize(new Dimension(100, 51));
        dm.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        dau.add(dm);
        trai.add(dau, BorderLayout.NORTH);
        luoi.setBackground(Color.WHITE);
        trai.add(cuon(luoi));
        JPanel nav = hop(new FlowLayout(FlowLayout.CENTER, 8, 0), 0);
        nav.add(truoc);
        nav.add(phan);
        nav.add(sau);
        trai.add(cap(bao, nav), BorderLayout.SOUTH);
        JPanel top = hop(new BorderLayout(0, 10), 0);
        top.add(cap(dem, xoa), BorderLayout.NORTH);
        nguoi(kh, "Khách lẻ");
        kh.setPreferredSize(new Dimension(130, 38));
        top.add(kh);
        phai.add(top, BorderLayout.NORTH);
        hang.setLayout(new BoxLayout(hang, BoxLayout.Y_AXIS));
        hang.setBackground(Color.WHITE);
        JPanel boc = hop(new BorderLayout(), 0);
        boc.add(hang, BorderLayout.NORTH);
        phai.add(cuon(boc));
        JPanel cuoi = hop(new BorderLayout(0, 9), 0);
        JPanel gia = hop(new GridLayout(2, 1, 0, 6), 0);
        gia.add(cap(chu("Tạm tính", 14, CHU), tam));
        gia.add(cap(chu("Giảm giá sản phẩm", 14, MO), giam));
        cuoi.add(gia, BorderLayout.NORTH);
        JPanel traTien = hop(new BorderLayout(), 10);
        traTien.setBackground(MINT);
        traTien.add(chu("Khách cần trả", 14, XANH));
        traTien.add(tong, BorderLayout.EAST);
        cuoi.add(traTien);
        tra.setFont(tra.getFont().deriveFont(17f));
        tra.setPreferredSize(new Dimension(160, 48));
        cuoi.add(tra, BorderLayout.SOUTH);
        phai.add(cuoi, BorderLayout.SOUTH);
        addComponentListener(
                new ComponentAdapter() {
                    public void componentResized(ComponentEvent e) {
                        int w = getWidth();
                        phai.setPreferredSize(new Dimension(Math.max(342, (int) (w * 0.43)), 200));
                        int cot = w >= 1080 ? 3 : w >= 720 ? 2 : 1;
                        if (soCot != cot) {
                            soCot = cot;
                            trang = 0;
                            veSP();
                        }
                        revalidate();
                    }
                });
        tim.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                loc();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                loc();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                loc();
                            }

                            void loc() {
                                trang = 0;
                                veSP();
                            }
                        });
        tim.addActionListener(e -> quet());
        tai.addActionListener(e -> taiDuLieu());
        truoc.addActionListener(
                e -> {
                    trang--;
                    veSP();
                });
        sau.addActionListener(
                e -> {
                    trang++;
                    veSP();
                });
        tra.addActionListener(e -> thanhToan());
        xoa.addActionListener(
                e -> {
                    if (ThongBaoDialog.showConfirmDialog(
                                    this,
                                    "Bỏ tất cả sản phẩm trong giỏ?",
                                    "Giỏ hàng",
                                    JOptionPane.YES_NO_OPTION)
                            == 0) {
                        gio.xoaHet();
                        veGio();
                    }
                });
        registerKeyboardAction(
                e -> thanhToan(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0),
                WHEN_IN_FOCUSED_WINDOW);
        registerKeyboardAction(
                e -> {
                    tim.requestFocusInWindow();
                    tim.selectAll();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0),
                WHEN_IN_FOCUSED_WINDOW);
        addHierarchyListener(
                e -> {
                    if (isShowing() && (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
                        taiDuLieu();
                });
        veGio();
    }

    private void loi(String s) {
        ThongBaoDialog.showMessageDialog(this, s, "Bán hàng", JOptionPane.WARNING_MESSAGE);
    }

    public void taiDuLieu() {
        if (ban) return;
        ban = true;
        bao.setText("Đang tải…");
        tra.setEnabled(false);
        tai.setEnabled(false);
        kh.setEnabled(false);
        new SwingWorker<DuLieu, Void>() {
            protected DuLieu doInBackground() throws Exception {
                return service.tai();
            }

            protected void done() {
                try {
                    data = get();
                    Nguoi cu = (Nguoi) kh.getSelectedItem();
                    kh.removeAllItems();
                    for (Nguoi n : data.kh()) kh.addItem(n);
                    if (cu != null && data.kh().contains(cu)) kh.setSelectedItem(cu);
                    if (maCho > 0) {
                        kh.setSelectedIndex(0);
                        for (Nguoi n : data.kh()) if (n.id() == maCho) kh.setSelectedItem(n);
                    }
                    nhom = "";
                    trang = 0;
                    tim.setText("");
                    veNhom();
                } catch (Exception e) {
                    data = null;
                    danhMuc.removeAll();
                    bao.setText("Lỗi tải dữ liệu");
                    loi((e.getCause() == null ? e : e.getCause()).getMessage());
                } finally {
                    ban = false;
                    tai.setEnabled(true);
                    kh.setEnabled(true);
                    veSP();
                    veGio();
                    tim.requestFocusInWindow();
                }
            }
        }.execute();
    }

    private void veNhom() {
        danhMuc.removeAll();
        Set<String> ds = new LinkedHashSet<>();
        ds.add("");
        for (SP sp : data.sp().values()) ds.add(sp.nhom());
        for (String s : ds) {
            boolean chon = s.equals(nhom);
            JButton b =
                    nut(s.isEmpty() ? "Tất cả" : s, chon ? XANH : NEN, chon ? Color.WHITE : CHU);
            b.addActionListener(
                    e -> {
                        nhom = s;
                        trang = 0;
                        veNhom();
                        veSP();
                    });
            danhMuc.add(b);
        }
        danhMuc.revalidate();
        danhMuc.repaint();
    }

    private void veSP() {
        luoi.removeAll();
        luoi.setLayout(new GridLayout(2, soCot, 9, 10));
        List<SP> ds = new ArrayList<>();
        String q = key(tim.getText().trim());
        if (data != null)
            for (SP s : data.sp().values()) {
                if (!nhom.isEmpty() && !nhom.equals(s.nhom())) continue;
                if (key(s.ten() + " " + s.ma() + " " + s.vach()).contains(q)) ds.add(s);
            }
        int size = 2 * soCot, last = Math.max(0, (ds.size() - 1) / size);
        trang = Math.max(0, Math.min(trang, last));
        for (int j = 0; j < size; j++) {
            int i = trang * size + j;
            luoi.add(i < ds.size() ? the(ds.get(i)) : hop(new BorderLayout(), 0));
        }
        truoc.setEnabled(trang > 0);
        sau.setEnabled(trang < last);
        phan.setText((trang + 1) + " / " + (last + 1));
        if (data != null) bao.setText(ds.size() + " sản phẩm");
        luoi.revalidate();
        luoi.repaint();
    }

    private JPanel anh(SP s, int size) {
        BufferedImage h = data.anh().get(s.id());
        JPanel p =
                new JPanel() {
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        if (h == null) return;
                        double k =
                                Math.min(
                                        (double) getWidth() / h.getWidth(),
                                        (double) getHeight() / h.getHeight());
                        int w = (int) (h.getWidth() * k), cao = (int) (h.getHeight() * k);
                        Graphics2D a = (Graphics2D) g.create();
                        a.setRenderingHint(
                                RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        a.drawImage(h, (getWidth() - w) / 2, (getHeight() - cao) / 2, w, cao, null);
                        a.dispose();
                    }
                };
        p.setLayout(new GridBagLayout());
        p.setBackground(h == null ? NEN : Color.WHITE);
        p.setPreferredSize(new Dimension(size, size == 80 ? 50 : size));
        if (h == null) {
            String vietTat = "";
            for (String x : s.ten().trim().split("\\s+"))
                if (!x.isEmpty() && vietTat.length() < 2) vietTat += x.substring(0, 1);
            p.add(chu(vietTat.toUpperCase(Locale.ROOT), size > 55 ? 27 : 14, XANH));
        }
        return p;
    }

    private JPanel the(SP s) {
        JPanel p = hop(new BorderLayout(0, 5), 9);
        p.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(0xdbe7e1)), p.getBorder()));
        boolean co = s.ton().signum() > 0;
        JPanel h = anh(s, 80);
        p.add(h);
        if (s.giam().signum() > 0) {
            JLabel badge = chu("−" + so(s.giam()) + "%", 13, Color.WHITE);
            badge.setOpaque(true);
            badge.setBackground(CAM);
            badge.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
            GridBagConstraints c = new GridBagConstraints();
            c.weightx = 1;
            c.weighty = 1;
            c.gridx = 0;
            c.gridy = 0;
            c.anchor = GridBagConstraints.NORTHEAST;
            h.add(badge, c);
        }
        JPanel bot = hop(new BorderLayout(0, 3), 0);
        JLabel name = chu(s.ten(), 15, co ? CHU : MO);
        name.setToolTipText(s.ten());
        bot.add(name, BorderLayout.NORTH);
        bot.add(chu(co ? "Còn " + so(s.ton()) + " " + s.dv() : "Hết hàng", 12, co ? MO : DO));
        JButton plus = nut("+", XANH, Color.WHITE);
        plus.setEnabled(co);
        plus.setMargin(new Insets(3, 7, 3, 7));
        plus.addActionListener(e -> them(s));
        JLabel gia = chu(tien(BanHang.tinh(s.gia(), s.giam())) + "/" + s.dv(), 14, co ? XANH : MO);
        gia.setToolTipText("Giá lô gần hết hạn nhất. Giỏ tính riêng từng lô.");
        bot.add(cap(gia, plus), BorderLayout.SOUTH);
        p.add(bot, BorderLayout.SOUTH);
        if (co) {
            MouseAdapter click =
                    new MouseAdapter() {
                        public void mouseClicked(MouseEvent e) {
                            if (SwingUtilities.isLeftMouseButton(e)) them(s);
                        }
                    };
            ganClick(p, click);
            p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        return p;
    }

    private void ganClick(Component c, MouseAdapter a) {
        if (c instanceof JButton) return;
        c.addMouseListener(a);
        if (c instanceof Container p) for (Component x : p.getComponents()) ganClick(x, a);
    }

    private void quet() {
        if (data == null || ban || tim.getText().isBlank()) return;
        String q = tim.getText().strip();
        for (SP s : data.sp().values())
            if (q.equalsIgnoreCase(s.vach())) {
                them(s);
                tim.setText("");
                tim.requestFocusInWindow();
                return;
            }
        for (SP s : data.sp().values())
            if (q.equalsIgnoreCase(s.ma())) {
                them(s);
                tim.setText("");
                tim.requestFocusInWindow();
                return;
            }
        tim.selectAll();
        loi("Không tìm thấy mã vạch hoặc mã sản phẩm.");
    }

    private void them(SP s) {
        if (ban || data == null) return;
        if (s.canLe()) nhap(s, true);
        else dat(s, gio.lay(s.id()).add(BigDecimal.ONE));
    }

    private void nhap(SP s, boolean them) {
        String v =
                ThongBaoDialog.showInputDialog(
                        this,
                        (them ? "Thêm " : "Sửa số lượng ") + s.ten() + " (" + s.dv() + ")",
                        them ? "1" : gio.lay(s.id()).toPlainString());
        if (v == null) return;
        String text = v.trim().replace(',', '.');
        if (!text.matches("[0-9]{1,9}([.][0-9]{1,3})?") || new BigDecimal(text).signum() <= 0) {
            loi("Nhập số lượng dương, ví dụ 1 hoặc 0,5.");
            return;
        }
        dat(s, new BigDecimal(text).add(them ? gio.lay(s.id()) : BigDecimal.ZERO));
    }

    private void dat(SP s, BigDecimal x) {
        if (ban || data == null) return;
        try {
            gio.dat(s, x);
            veGio();
            tim.requestFocusInWindow();
        } catch (IllegalArgumentException e) {
            loi(e.getMessage());
        }
    }

    private void veGio() {
        hang.removeAll();
        var items = gio.danhSach();
        dem.setText("Giỏ hàng (" + items.size() + ")");
        xoa.setEnabled(!items.isEmpty());
        boolean ok = data != null;
        List<Dong> all = new ArrayList<>();
        if (items.isEmpty()) hang.add(chu("Chọn sản phẩm hoặc quét mã vạch (F2)", 13, MO));
        for (var item : items.entrySet()) {
            int id = item.getKey();
            SP s = data == null ? null : data.sp().get(id);
            BigDecimal sl = item.getValue();
            JPanel row = hop(new BorderLayout(7, 5), 6);
            JButton del = nut("×", new Color(0xffeeee), DO);
            del.setMargin(new Insets(2, 7, 2, 7));
            del.addActionListener(
                    e -> {
                        gio.xoa(id);
                        veGio();
                    });
            JPanel noi = hop(new BorderLayout(0, 5), 0);
            noi.add(cap(chu(s == null ? "SP #" + id : s.ten(), 14, CHU), del), BorderLayout.NORTH);
            if (s != null) {
                row.add(anh(s, 43), BorderLayout.WEST);
                String note;
                String gia;
                try {
                    var ds = GioHang.chiaLo(s, sl);
                    all.addAll(ds);
                    note =
                            ds.size() > 1
                                    ? ds.size() + " lô • Xem giá khi thanh toán"
                                    : tien(BanHang.tinh(s.gia(), s.giam()))
                                            + "/"
                                            + s.dv()
                                            + (s.giam().signum() > 0
                                                    ? "  (−" + so(s.giam()) + "%)"
                                                    : "");
                    gia = tien(BanHang.tong(ds, false));
                } catch (IllegalArgumentException e) {
                    ok = false;
                    note = e.getMessage();
                    gia = "—";
                }
                noi.add(chu(note, 12, gia.equals("—") ? DO : MO));
                JPanel soLuong = hop(new FlowLayout(FlowLayout.LEFT, 2, 0), 0);
                JButton tru = nut("−", NEN, CHU),
                        num = nut(so(sl) + " " + s.dv(), NEN, CHU),
                        cong = nut("+", NEN, CHU);
                for (JButton b : new JButton[] {tru, num, cong}) {
                    b.setMargin(new Insets(4, 6, 4, 6));
                    soLuong.add(b);
                }
                num.setToolTipText("Nhấn để nhập số lượng");
                num.addActionListener(e -> nhap(s, false));
                tru.addActionListener(
                        e -> {
                            if (sl.compareTo(BigDecimal.ONE) <= 0) {
                                gio.xoa(id);
                                veGio();
                            } else dat(s, sl.subtract(BigDecimal.ONE));
                        });
                cong.addActionListener(e -> dat(s, sl.add(BigDecimal.ONE)));
                noi.add(cap(soLuong, chu(gia, 14, CHU)), BorderLayout.SOUTH);
            } else noi.add(chu("Không khả dụng • Hãy bỏ dòng hoặc tải lại", 12, DO));
            row.add(noi);
            hang.add(row);
            hang.add(new JSeparator());
        }
        BigDecimal a = BanHang.tong(all, true), b = BanHang.tong(all, false);
        tam.setText(ok ? tien(a) : "—");
        giam.setText(ok ? "− " + tien(a.subtract(b)) : "—");
        tong.setText(ok ? tien(b) : "—");
        tra.setEnabled(!ban && ok && !items.isEmpty());
        hang.revalidate();
        hang.repaint();
    }

    private void thanhToan() {
        if (!tra.isEnabled() || ban) return;
        if (data.nv().isEmpty()) {
            loi("Chưa có nhân viên đang hoạt động.");
            return;
        }
        Nguoi nguoi = (Nguoi) kh.getSelectedItem();
        if (nguoi == null) return;

        ban = true;
        tra.setEnabled(false);
        kh.setEnabled(false);
        new SwingWorker<Long, Void>() {
            private model.CaiDat cauHinh;

            protected Long doInBackground() throws Exception {
                cauHinh = CaiDatService.capNhat();
                return nguoi.id() == 0 ? 0L : dao.DiemDAO.soDu(nguoi.id());
            }

            protected void done() {
                ban = false;
                kh.setEnabled(true);
                veGio();
                if (!isShowing() || !tra.isEnabled()) return;
                try {
                    long du = get();
                    if (nguoi.id() == 0 || !cauHinh.batDiem()) {
                        moDon(nguoi, 0, cauHinh);
                        return;
                    }
                    BigDecimal gia = BanHang.tong(GioHang.tinh(data.sp(), gio.danhSach()), false);
                    int doi =
                            DiemThanhVienDialog.chon(
                                    BanHangPanel.this,
                                    nguoi,
                                    du,
                                    gia,
                                    maCho == nguoi.id() ? diemCho : 0,
                                    cauHinh);
                    if (doi < 0) return;
                    moDon(nguoi, doi, cauHinh);
                } catch (Exception ex) {
                    loi("Không xác nhận được điểm. Kiểm tra số điểm và kết nối.");
                }
            }
        }.execute();
    }

    private void moDon(Nguoi nguoi, int doi, model.CaiDat cauHinh) {
        KiemTraHoaDonDialog d =
                new KiemTraHoaDonDialog(this, service, data, gio.danhSach(), nguoi, doi, cauHinh);
        d.setVisible(true);
        if (d.daLuu) {
            maCho = diemCho = 0;
            gio.xoaHet();
            kh.setSelectedIndex(0);
        }
        if (d.daLuu || d.canTai) taiDuLieu();
    }
}
