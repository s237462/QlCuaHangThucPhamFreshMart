package view;

import model.DanhMuc;

import service.DanhMucService;

import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

@SuppressWarnings("serial")
public class DanhMucPanel extends JPanel implements ActionListener, DocumentListener {
    private static final Color XANH = new Color(0x087857);
    private static final Color CHU = new Color(0x193c34);
    private static final Color PHU = new Color(0x607671);
    private static final Color NEN = new Color(0xf0f5f3);
    private static final Color VIEN = new Color(0xdfe9e4);
    private static final Color CHON = new Color(0xe3f6ed);
    private static final Color DO = new Color(0xb04443);
    private static final Color TRANG = Color.WHITE;

    private final DanhMucService service = new DanhMucService();
    private final util.Session session = util.Session.get();
    private ArrayList<DanhMuc> danhSach = new ArrayList<>();
    private final ArrayList<DanhMuc> ketQua = new ArrayList<>();
    private DanhMuc dangChon;
    private boolean dangXuLy;

    private final JTextField tim = new JTextField();
    private final JComboBox<String> loc =
            new JComboBox<>(new String[] {"Tất cả trạng thái", "Hoạt động", "Ngừng hoạt động"});
    private final JButton taiLai = new JButton("Tải lại");
    private final JButton them = new JButton("+ Thêm danh mục");
    private final JLabel dem = nhan("Hiển thị 0 / 0 danh mục", 13, PHU, false);
    private final JLabel tieuDe = nhan("Thêm danh mục", 20, CHU, true);
    private final JLabel tomTat = nhan("Mã tự động khi lưu", 14, PHU, false);
    private final JTextField ten = new JTextField();
    private final JTextArea moTa = new JTextArea(4, 18);
    private final JLabel trangThai = nhan("Hoạt động", 14, XANH, true);
    private final JButton luu = new JButton("Lưu danh mục");
    private final JButton xoa = new JButton("Xóa");
    private final JButton doi = new JButton("Ngừng hoạt động");
    private final JButton moi = new JButton("Hủy");
    private final JLabel ghiChuXoa = nhan("Chọn danh mục để thao tác.", 13, PHU, false);
    private final JLabel thongBao = nhan(" ", 13, PHU, false);

    private final DefaultTableModel model =
            new DefaultTableModel(
                    new String[] {"Mã DM", "Tên danh mục", "Sản phẩm", "Trạng thái"}, 0) {
                @Override
                public boolean isCellEditable(int dong, int cot) {
                    return false;
                }
            };
    private final JTable bang = new JTable(model);

    public DanhMucPanel() {
        if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được mở Danh mục.");
        setLayout(new BorderLayout());
        setBackground(NEN);
        JPanel giua = new JPanel(new BorderLayout(16, 0));
        giua.setOpaque(false);
        giua.add(taoBang(), BorderLayout.CENTER);
        giua.add(taoForm(), BorderLayout.EAST);
        JPanel noiDung = new NoiDung();
        noiDung.setLayout(new BorderLayout(0, 8));
        noiDung.setBackground(NEN);
        noiDung.setBorder(new EmptyBorder(20, 20, 12, 20));
        noiDung.add(giua);

        JScrollPane cuonTrang = new JScrollPane(noiDung);
        cuonTrang.setBorder(null);
        cuonTrang.getViewport().setBackground(NEN);
        cuonTrang.getVerticalScrollBar().setUnitIncrement(24);
        cuonTrang.getHorizontalScrollBar().setUnitIncrement(24);
        add(cuonTrang);
        thongBao.setBorder(new EmptyBorder(0, 20, 10, 20));
        add(thongBao, BorderLayout.SOUTH);

        tim.getDocument().addDocumentListener(this);
        loc.addActionListener(this);
        for (JButton b : new JButton[] {taiLai, luu, doi, xoa, moi, them}) {
            b.addActionListener(this);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        bang.getSelectionModel()
                .addListSelectionListener(
                        e -> {
                            if (!e.getValueIsAdjusting() && bang.getSelectedRow() >= 0) {
                                int dong = bang.convertRowIndexToModel(bang.getSelectedRow());
                                if (dong < ketQua.size()) hienThi(ketQua.get(dong));
                            }
                        });
        hienThi(null);

        // Chỉ kết nối khi trang hiện ra. Không tải dữ liệu trên luồng giao diện.
        addHierarchyListener(
                e -> {
                    if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                        taiDuLieu();
                });
    }

    // Giữ kích thước tối thiểu cho bảng và form; màn hình nhỏ có thể cuộn ngang/dọc.
    private static final class NoiDung extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(1000, 706);
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) {
            return 24;
        }

        public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) {
            return Math.max(24, (huong == SwingConstants.VERTICAL ? r.height : r.width) - 24);
        }

        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
        }

        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
        }
    }

    private static Font font(int size, boolean bold) {
        Font f = UIManager.getFont("Label.font");
        return (f == null ? new Font("Dialog", Font.PLAIN, size) : f)
                .deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
    }

    private static JLabel nhan(String text, int size, Color color, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, bold));
        l.setForeground(color);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JPanel khung() {
        JPanel p = new RoundedPanel(20);
        p.setLayout(new BorderLayout(0, 16));
        p.setBackground(TRANG);
        p.setBorder(new EmptyBorder(20, 20, 18, 20));
        return p;
    }

    private static JPanel hang(int gap) {
        JPanel p = new JPanel(new BorderLayout(gap, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private static void nut(JButton b, boolean chinh, Color chu) {
        b.setFont(font(14, true));
        b.setForeground(chinh ? TRANG : chu);
        b.setBackground(chinh ? XANH : TRANG);
        b.putClientProperty("FlatLaf.style", "arc: 12; margin: 6,12,6,12");
        b.setPreferredSize(new Dimension(b.getPreferredSize().width, 44));
    }

    private JPanel taoBang() {
        JPanel p = khung();
        JPanel dau = new JPanel(new GridLayout(2, 1, 16, 18));
        dau.setOpaque(false);
        JPanel tieuDeBang = hang(8);
        tieuDeBang.add(nhan("Danh sách danh mục", 20, CHU, true));
        nut(them, true, TRANG);
        tieuDeBang.add(them, BorderLayout.EAST);
        dau.add(tieuDeBang);

        JPanel congCu = hang(10);
        tim.putClientProperty("JTextField.placeholderText", "Tìm mã hoặc tên danh mục…");
        tim.putClientProperty("JTextField.showClearButton", true);
        tim.setPreferredSize(new Dimension(130, 44));
        tim.setFont(font(14, false));
        loc.setFont(font(14, false));
        loc.setPreferredSize(new Dimension(170, 44));
        nut(taiLai, false, XANH);
        JPanel phai = hang(8);
        phai.add(loc);
        phai.add(taiLai, BorderLayout.EAST);
        congCu.add(tim);
        congCu.add(phai, BorderLayout.EAST);
        dau.add(congCu);
        p.add(dau, BorderLayout.NORTH);

        bang.setFont(font(15, false));
        bang.setRowHeight(60);
        bang.setShowGrid(false);
        bang.setIntercellSpacing(new Dimension(0, 0));
        bang.setBackground(TRANG);
        bang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bang.setSelectionBackground(CHON);
        bang.setSelectionForeground(CHU);
        bang.getTableHeader().setReorderingAllowed(false);
        bang.getTableHeader().setPreferredSize(new Dimension(0, 44));
        bang.getTableHeader().setBackground(NEN);
        bang.getTableHeader().setForeground(CHU);
        bang.getTableHeader().setFont(font(13, true));
        bang.getTableHeader()
                .setDefaultRenderer(
                        new DefaultTableCellRenderer() {
                            @Override
                            public Component getTableCellRendererComponent(
                                    JTable t,
                                    Object v,
                                    boolean sel,
                                    boolean focus,
                                    int row,
                                    int col) {
                                super.getTableCellRendererComponent(t, v, false, false, row, col);
                                setBackground(new Color(0xedf5f1));
                                setForeground(CHU);
                                setFont(font(13, true));
                                setHorizontalAlignment(col == 0 || col == 1 ? LEFT : CENTER);
                                setBorder(new EmptyBorder(0, 12, 0, 8));
                                return this;
                            }
                        });
        int[] rong = {90, 225, 95, 164};
        int[] toiThieu = {75, 130, 83, 150};
        for (int i = 0; i < 4; i++) {
            TableColumn cot = bang.getColumnModel().getColumn(i);
            cot.setPreferredWidth(rong[i]);
            cot.setMinWidth(toiThieu[i]);
        }
        bang.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean chon, boolean focus, int dong, int cot) {
                        super.getTableCellRendererComponent(t, v, chon, focus, dong, cot);
                        setHorizontalAlignment(cot == 0 || cot == 1 ? LEFT : CENTER);
                        setFont(font(15, cot == 1));
                        setForeground(cot == 0 ? PHU : CHU);
                        setBackground(chon ? CHON : TRANG);
                        setBorder(
                                BorderFactory.createCompoundBorder(
                                        BorderFactory.createMatteBorder(
                                                0,
                                                0,
                                                1,
                                                chon && cot == 0 ? 3 : 0,
                                                chon && cot == 0 ? XANH : VIEN),
                                        new EmptyBorder(0, 12, 0, 8)));
                        // Kẻ thanh xanh ở cạnh trái dòng đang chọn.
                        if (chon && cot == 0) {
                            setBorder(
                                    BorderFactory.createCompoundBorder(
                                            BorderFactory.createMatteBorder(0, 3, 0, 0, XANH),
                                            new EmptyBorder(0, 9, 0, 8)));
                        }
                        setToolTipText(String.valueOf(v));
                        return this;
                    }
                });
        bang.getColumnModel().getColumn(3).setCellRenderer(new TrangThaiRenderer());
        JScrollPane cuon = new JScrollPane(bang);
        cuon.setColumnHeaderView(bang.getTableHeader());
        cuon.setBorder(null);
        cuon.getViewport().setBackground(TRANG);
        bang.setFillsViewportHeight(true);
        p.add(cuon);
        p.add(dem, BorderLayout.SOUTH);
        return p;
    }

    private static final class TrangThaiRenderer extends DefaultTableCellRenderer {
        private boolean bat;
        private boolean chon;

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean focus, int dong, int cot) {
            super.getTableCellRendererComponent(t, v, sel, false, dong, cot);
            bat = "Hoạt động".equals(v);
            chon = sel;
            setToolTipText(String.valueOf(v));
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(chon ? CHON : TRANG);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(VIEN);
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            int w = Math.min(getWidth() - 12, 158);
            int h = 30, x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g.setColor(bat ? new Color(0xd3f3e3) : new Color(0xeaf0ee));
            g.fillRoundRect(x, y, w, h, h, h);
            g.setColor(bat ? XANH : PHU);
            g.setFont(font(13, true));
            FontMetrics fm = g.getFontMetrics();
            String s = getText();
            g.drawString(
                    s,
                    (getWidth() - fm.stringWidth(s)) / 2,
                    y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    private JPanel taoForm() {
        JPanel p = khung();
        p.setPreferredSize(new Dimension(398, 0));
        JPanel cot = new JPanel();
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        cot.add(tieuDe);
        cot.add(Box.createVerticalStrut(13));
        cot.add(tomTat);
        phanCach(cot, 22);

        ten.putClientProperty("JTextField.placeholderText", "Ví dụ: Rau củ");
        ten.setFont(font(15, false));
        moTa.setFont(font(14, false));
        moTa.setLineWrap(true);
        moTa.setWrapStyleWord(true);
        moTa.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane ghi = new JScrollPane(moTa);
        themTruong(cot, "Tên danh mục *", ten, 46);
        cot.add(Box.createVerticalStrut(22));
        themTruong(cot, "Mô tả", ghi, 124);

        cot.add(Box.createVerticalStrut(24));
        nut(moi, false, CHU);
        nut(luu, true, TRANG);
        JPanel nutLuu = hang(10);
        moi.setPreferredSize(new Dimension(92, 46));
        nutLuu.add(moi, BorderLayout.WEST);
        nutLuu.add(luu);
        nutLuu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        cot.add(nutLuu);
        phanCach(cot, 26);

        JPanel tt = hang(10);
        tt.add(nhan("Trạng thái", 14, CHU, true), BorderLayout.WEST);
        tt.add(trangThai, BorderLayout.EAST);
        tt.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        cot.add(tt);
        cot.add(Box.createVerticalStrut(14));
        nut(doi, false, CHU);
        nut(xoa, false, DO);
        JPanel thaoTac = hang(10);
        xoa.setPreferredSize(new Dimension(98, 44));
        thaoTac.add(doi);
        thaoTac.add(xoa, BorderLayout.EAST);
        thaoTac.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        cot.add(thaoTac);
        cot.add(Box.createVerticalStrut(16));
        cot.add(ghiChuXoa);
        p.add(cot, BorderLayout.NORTH);
        return p;
    }

    private void phanCach(JPanel p, int cach) {
        p.add(Box.createVerticalStrut(cach));
        JPanel sep = new JPanel();
        sep.setBackground(VIEN);
        sep.setPreferredSize(new Dimension(1, 1));
        sep.setAlignmentX(LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        p.add(sep);
        p.add(Box.createVerticalStrut(cach));
    }

    private void themTruong(JPanel p, String tenTruong, JComponent o, int cao) {
        JLabel nh = nhan(tenTruong, 14, CHU, true);
        if (o == ten) nh.setLabelFor(ten);
        if (o instanceof JScrollPane) nh.setLabelFor(moTa);
        p.add(nh);
        p.add(Box.createVerticalStrut(8));
        o.setAlignmentX(LEFT_ALIGNMENT);
        o.setMaximumSize(new Dimension(Integer.MAX_VALUE, cao));
        o.setPreferredSize(new Dimension(300, cao));
        p.add(o);
    }

    private void hienThi(DanhMuc dm) {
        dangChon = dm;
        tieuDe.setText(dm == null ? "Thêm danh mục" : "Chỉnh sửa danh mục");
        tomTat.setText(
                dm == null
                        ? "Mã tự động khi lưu"
                        : dm.getMaHienThi() + "  ·  " + dm.getSoSanPham() + " sản phẩm");
        ten.setText(dm == null ? "" : dm.getTenDanhMuc());
        moTa.setText(dm == null ? "" : dm.getMoTa());
        moTa.setCaretPosition(0);
        luu.setText(dm == null ? "Lưu danh mục" : "Lưu thay đổi");
        boolean bat = dm == null || dm.isTrangThai();
        trangThai.setText(bat ? "Hoạt động" : "Ngừng hoạt động");
        trangThai.setForeground(bat ? XANH : PHU);
        doi.setText(bat ? "Ngừng hoạt động" : "Khôi phục");
        trangThai.setToolTipText(dm == null ? "Danh mục mới mặc định hoạt động." : null);
        xoa.setToolTipText(
                dm != null && dm.getSoSanPham() > 0
                        ? "Không thể xóa danh mục đang có sản phẩm."
                        : null);
        ghiChuXoa.setText(
                dm == null
                        ? "Chọn danh mục để thao tác."
                        : "Chỉ xóa được danh mục chưa có sản phẩm.");
        capNhatNut();
    }

    private void capNhatNut() {
        boolean daChon = dangChon != null;
        xoa.setEnabled(!dangXuLy && daChon && dangChon.getSoSanPham() == 0);
        doi.setEnabled(!dangXuLy && daChon);
    }

    private static String chuanHoa(String text) {
        String s = text.toLowerCase(Locale.ROOT).replace('đ', 'd');
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    private void locBang() {
        bang.clearSelection();
        model.setRowCount(0);
        ketQua.clear();
        String q = chuanHoa(tim.getText().strip());
        int kieu = loc.getSelectedIndex();
        for (DanhMuc dm : danhSach) {
            String text = dm.getMaHienThi() + " " + dm.getTenDanhMuc();
            if (!chuanHoa(text).contains(q)) continue;
            if (kieu == 1 && !dm.isTrangThai()) continue;
            if (kieu == 2 && dm.isTrangThai()) continue;
            ketQua.add(dm);
            model.addRow(
                    new Object[] {
                        dm.getMaHienThi(),
                        dm.getTenDanhMuc(),
                        dm.getSoSanPham(),
                        dm.isTrangThai() ? "Hoạt động" : "Ngừng hoạt động"
                    });
        }
        dem.setText("Hiển thị " + ketQua.size() + " / " + danhSach.size() + " danh mục");
        hienThi(null);
    }

    public void insertUpdate(DocumentEvent e) {
        locBang();
    }

    public void removeUpdate(DocumentEvent e) {
        locBang();
    }

    public void changedUpdate(DocumentEvent e) {
        locBang();
    }

    private void bao(String msg, Color color) {
        thongBao.setForeground(color);
        thongBao.setText(msg);
        thongBao.setToolTipText(msg);
    }

    private boolean duLieuHopLe() {
        String name = ten.getText().strip();
        if (name.isBlank() || name.length() > 100) {
            bao(
                    name.isBlank()
                            ? "Vui lòng nhập tên danh mục."
                            : "Tên danh mục tối đa 100 ký tự.",
                    DO);
            ten.requestFocusInWindow();
            return false;
        }
        if (moTa.getText().length() > 255) {
            bao("Mô tả tối đa 255 ký tự.", DO);
            moTa.requestFocusInWindow();
            return false;
        }
        return true;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (dangXuLy || !util.Session.active(session)) return;
        Object nut = e.getSource();
        if (nut == loc) {
            locBang();
        } else if (nut == them) {
            bang.clearSelection();
            hienThi(null);
            bao(" ", PHU);
            ten.requestFocusInWindow();
        } else if (nut == moi) {
            hienThi(dangChon);
            bao("Đã hủy thay đổi chưa lưu.", PHU);
        } else if (nut == taiLai) {
            taiDuLieu();
        } else if (nut == luu) {
            if (!duLieuHopLe()) return;
            DanhMuc dm = new DanhMuc();
            if (dangChon != null) dm.setMaDanhMuc(dangChon.getMaDanhMuc());
            dm.setTenDanhMuc(ten.getText());
            dm.setMoTa(moTa.getText());
            thucHien("Lưu", dm);
        } else if (nut == xoa && dangChon != null) {
            if (dangChon.getSoSanPham() > 0) {
                bao("Không thể xóa khi đang có sản phẩm sử dụng danh mục.", DO);
                return;
            }
            String hoi =
                    "Xóa vĩnh viễn danh mục "
                            + dangChon.getMaHienThi()
                            + " – "
                            + dangChon.getTenDanhMuc()
                            + "?\nThao tác này không thể hoàn tác.";
            String[] luaChon = {"Hủy", "Xóa vĩnh viễn"};
            int chon =
                    ThongBaoDialog.showOptionDialog(
                            this,
                            hoi,
                            "Xác nhận xóa",
                            JOptionPane.DEFAULT_OPTION,
                            JOptionPane.WARNING_MESSAGE,
                            null,
                            luaChon,
                            luaChon[0]);
            if (chon == 1) thucHien("Xóa", dangChon);
        } else if (nut == doi && dangChon != null) {
            String hoi =
                    doi.getText()
                            + " danh mục "
                            + dangChon.getTenDanhMuc()
                            + "?\nTrạng thái các sản phẩm bên trong vẫn giữ nguyên.";
            if (ThongBaoDialog.showConfirmDialog(this, hoi, "Xác nhận", JOptionPane.YES_NO_OPTION)
                    == JOptionPane.YES_OPTION) thucHien("Đổi trạng thái", dangChon);
        }
    }

    public void taiDuLieu() {
        thucHien("Tải", null);
    }

    private void khoaForm(boolean khoa) {
        dangXuLy = khoa;
        for (JComponent o : new JComponent[] {bang, tim, loc, ten, moTa, taiLai, moi, luu, them})
            o.setEnabled(!khoa);
        capNhatNut();
    }

    private void thucHien(final String viec, final DanhMuc dm) {
        if (dangXuLy || !util.Session.active(session)) return;
        khoaForm(true);
        bao("Đang xử lý…", PHU);
        new SwingWorker<ArrayList<DanhMuc>, Void>() {
            private boolean daGhi;

            @Override
            protected ArrayList<DanhMuc> doInBackground() throws SQLException {
                if ("Lưu".equals(viec)) {
                    service.luu(dm);
                    daGhi = true;
                } else if ("Xóa".equals(viec)) {
                    service.xoa(dm);
                    daGhi = true;
                } else if ("Đổi trạng thái".equals(viec)) {
                    service.doiTrangThai(dm);
                    daGhi = true;
                }
                return service.layDanhSach();
            }

            @Override
            protected void done() {
                if (!util.Session.active(session)) return;
                try {
                    danhSach = get();
                    tim.setText("");
                    loc.setSelectedIndex(0);
                    locBang();
                    // Giữ lại danh mục vừa sửa/đổi trạng thái để thấy kết quả.
                    if (dm != null && !"Xóa".equals(viec) && dm.getMaDanhMuc() > 0) {
                        for (int i = 0; i < ketQua.size(); i++) {
                            if (ketQua.get(i).getMaDanhMuc() == dm.getMaDanhMuc()) {
                                bang.setRowSelectionInterval(i, i);
                                bang.scrollRectToVisible(bang.getCellRect(i, 0, true));
                                break;
                            }
                        }
                    }
                    bao(
                            switch (viec) {
                                case "Lưu" -> "Đã lưu danh mục.";
                                case "Xóa" -> "Đã xóa danh mục.";
                                case "Đổi trạng thái" -> "Đã cập nhật trạng thái.";
                                default -> "Đã tải danh sách danh mục.";
                            },
                            XANH);
                } catch (Exception ex) {
                    Throwable loi = ex.getCause() == null ? ex : ex.getCause();
                    String tin = loi.getMessage();
                    if (loi instanceof SQLException sql) {
                        if (sql.getErrorCode() == 547)
                            tin = "Không thể xóa vì có dữ liệu liên quan.";
                        if (sql.getErrorCode() == 2627 || sql.getErrorCode() == 2601)
                            tin = "Tên danh mục đã tồn tại.";
                    }
                    if (daGhi) {
                        tin = "Đã ghi dữ liệu nhưng chưa đọc lại được. Nhấn Tải lại.";
                        danhSach.clear();
                        locBang();
                    }
                    bao(tin == null ? "Không thể hoàn tất thao tác. Hãy thử lại." : tin, DO);
                } finally {
                    khoaForm(false);
                }
            }
        }.execute();
    }
}
