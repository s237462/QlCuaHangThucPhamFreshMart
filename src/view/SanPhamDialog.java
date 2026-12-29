package view;

import static view.SanPhamPanel.*;

import model.*;

import service.SanPhamService;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.*;

@SuppressWarnings("serial")
public class SanPhamDialog extends RoundedPanel {
    private final SanPham original;
    private final List<SanPham> danhSach;
    private final List<DanhMuc> groups;
    private final List<DonViTinh> units;
    private final boolean themMoi;
    private boolean daLuu, busy, boAnh;
    private JDialog cuaSo;
    private Consumer<SanPham> saveAction;

    private final JTextField txtMa = new JTextField(),
            txtTen = new JTextField(),
            txtMaVach = new JTextField(),
            txtGia = new JTextField(),
            ton = new JTextField();
    private final JComboBox<String> cboDanhMuc = new JComboBox<>(), cboDonVi = new JComboBox<>();
    private final JTextArea txtMoTa = new JTextArea(3, 20);
    private final JCheckBox dangBan = new JCheckBox("Đang kinh doanh");
    private final Photo xemAnh = new Photo(null);
    private final JLabel error = label(" ", 13, false, RED),
            imageText = label(" ", 13, false, MUTED);
    private BufferedImage anh;
    private final JButton chonAnh = button("Chọn ảnh", WHITE, GREEN),
            xoaAnh = button("Xóa ảnh", WHITE, RED),
            huy = button("Hủy", WHITE, INK),
            close = button("×", WHITE, MUTED),
            luu = button("Lưu thực phẩm", GREEN, WHITE);

    SanPhamDialog(
            SanPham sp,
            List<SanPham> danhSach,
            List<DanhMuc> nhom,
            List<DonViTinh> donVi,
            boolean themMoi) {
        super(24);
        this.original = sp;
        this.danhSach = danhSach;
        this.groups = nhom;
        this.units = donVi;
        this.themMoi = themMoi;
        for (DanhMuc d : groups) cboDanhMuc.addItem(d.getTenDanhMuc());
        for (DonViTinh d : units) cboDonVi.addItem(d.getTenDonViTinh());
        setBackground(WHITE);
        setBorder(new EmptyBorder(27, 30, 25, 30));
        setLayout(new BorderLayout(0, 16));
        setPreferredSize(new Dimension(1000, 740));
        JPanel title = transparent(new BorderLayout(12, 12));
        JPanel text = transparent(new BorderLayout(0, 5));
        text.add(
                label(themMoi ? "Thêm thực phẩm" : "Chỉnh sửa thực phẩm", 25, true, INK),
                BorderLayout.NORTH);
        text.add(
                label(
                        themMoi
                                ? "Mã thực phẩm tự động khi lưu"
                                : sp.code() + " · " + sp.getTenSanPham(),
                        14,
                        false,
                        MUTED));
        title.add(text);
        close.setPreferredSize(new Dimension(36, 36));
        close.setFont(font(24, false));
        close.putClientProperty("JButton.buttonType", "toolBarButton");
        JPanel corner = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        corner.add(close);
        title.add(corner, BorderLayout.EAST);
        title.add(line(), BorderLayout.SOUTH);
        add(title, BorderLayout.NORTH);

        JPanel body = transparent(new BorderLayout(24, 0));
        body.add(taoKhungAnh(), BorderLayout.WEST);
        body.add(taoThongTin());
        add(body);
        add(taoThanhNut(), BorderLayout.SOUTH);
        chonAnh.addActionListener(e -> moAnh());
        xoaAnh.addActionListener(
                e -> {
                    anh = null;
                    boAnh = true;
                    hienThiAnh();
                });
        close.addActionListener(e -> cancel());
        huy.addActionListener(e -> cancel());
        luu.addActionListener(e -> submit());
        hienThiDuLieu();
        restrict(
                txtGia,
                s -> s.matches("[0-9]{0,16}([.,][0-9]{0,2})?"),
                "Giá chỉ nhận số, tối đa 2 số thập phân.");
        restrict(
                ton,
                s -> s.matches("[0-9]{0,9}([.,][0-9]{0,3})?"),
                "Mức tồn chỉ nhận số, tối đa 3 số thập phân.");
    }

    void onSave(Consumer<SanPham> action) {
        saveAction = action;
    }

    public boolean mo(Component cha) {
        Window owner = SwingUtilities.getWindowAncestor(cha);
        cuaSo =
                new JDialog(
                        owner,
                        themMoi ? "Thêm thực phẩm" : "Chỉnh sửa thực phẩm",
                        Dialog.ModalityType.APPLICATION_MODAL);
        cuaSo.setUndecorated(true);
        cuaSo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JScrollPane sc = new JScrollPane(this);
        sc.setBorder(null);
        sc.getVerticalScrollBar().setUnitIncrement(20);
        sc.getViewport().setBackground(WHITE);
        cuaSo.setContentPane(sc);
        cuaSo.getRootPane().setDefaultButton(luu);
        cuaSo.getRootPane()
                .registerKeyboardAction(
                        e -> cancel(),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        cuaSo.addWindowListener(
                new WindowAdapter() {
                    public void windowClosing(WindowEvent e) {
                        cancel();
                    }

                    public void windowOpened(WindowEvent e) {
                        txtTen.requestFocusInWindow();
                    }
                });
        Rectangle screen =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        cuaSo.setSize(Math.min(1000, screen.width - 30), Math.min(740, screen.height - 30));
        cuaSo.setLocationRelativeTo(cha);
        try {
            if (cuaSo.getGraphicsConfiguration()
                    .getDevice()
                    .isWindowTranslucencySupported(
                            GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT))
                cuaSo.setShape(
                        new java.awt.geom.RoundRectangle2D.Double(
                                0, 0, cuaSo.getWidth(), cuaSo.getHeight(), 24, 24));
        } catch (UnsupportedOperationException ignored) {
        }
        RootPaneContainer host = owner instanceof RootPaneContainer r ? r : null;
        Component before = host == null ? null : host.getGlassPane();
        boolean wasVisible = before != null && before.isVisible();
        JPanel shade =
                new JPanel() {
                    protected void paintComponent(Graphics g) {
                        g.setColor(new Color(5, 34, 28, 108));
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                };
        shade.setOpaque(false);
        try {
            if (host != null) {
                host.setGlassPane(shade);
                shade.setVisible(true);
            }
            cuaSo.setVisible(true);
        } finally {
            if (host != null && host.getGlassPane() == shade) {
                host.setGlassPane(before);
                before.setVisible(wasVisible);
            }
            cuaSo.dispose();
        }
        return daLuu;
    }

    private JPanel taoKhungAnh() {
        JPanel left = transparent(new BorderLayout(0, 12));
        left.setPreferredSize(new Dimension(300, 0));
        left.add(label("Ảnh sản phẩm", 19, true, INK), BorderLayout.NORTH);
        JPanel center = transparent(new BorderLayout(0, 12));
        JPanel frame = card(12, WHITE, new BorderLayout(), 12);
        frame.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(LINE), new EmptyBorder(10, 10, 10, 10)));
        frame.setPreferredSize(new Dimension(300, 235));
        frame.add(xemAnh);
        center.add(frame, BorderLayout.NORTH);
        JPanel tools = transparent(new BorderLayout(0, 10));
        JPanel pair = transparent(new GridLayout(1, 2, 8, 0));
        chonAnh.setPreferredSize(new Dimension(120, 42));
        xoaAnh.setPreferredSize(new Dimension(120, 42));
        pair.add(chonAnh);
        pair.add(xoaAnh);
        tools.add(pair, BorderLayout.NORTH);
        imageText.setHorizontalAlignment(SwingConstants.CENTER);
        tools.add(imageText);
        center.add(tools, BorderLayout.CENTER);
        left.add(center);
        JPanel state = card(12, BG, new BorderLayout(0, 5), 14);
        dangBan.setOpaque(false);
        dangBan.setFont(font(15, true));
        dangBan.setForeground(INK);
        state.add(dangBan, BorderLayout.NORTH);
        JLabel hint = label("Cho phép bán tại quầy", 12, false, MUTED);
        hint.setBorder(new EmptyBorder(0, 25, 0, 0));
        state.add(hint);
        left.add(state, BorderLayout.SOUTH);
        return left;
    }

    private JPanel field(String title, JComponent input) {
        JPanel p = transparent(new BorderLayout(0, 6));
        JLabel l = label(title, 14, true, INK);
        l.setLabelFor(input);
        p.add(l, BorderLayout.NORTH);
        p.add(input);
        return p;
    }

    private JPanel taoThongTin() {
        JPanel p = transparent(new BorderLayout(0, 10));
        p.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 1, 0, 0, LINE),
                        new EmptyBorder(0, 23, 0, 0)));
        p.add(label("Thông tin sản phẩm", 19, true, INK), BorderLayout.NORTH);
        txtMa.setEditable(false);
        txtMa.setBackground(BG);
        txtTen.putClientProperty("JTextField.placeholderText", "Ví dụ: Cà rốt Đà Lạt");
        txtMaVach.putClientProperty("JTextField.placeholderText", "Không bắt buộc");
        txtGia.putClientProperty("JTextField.placeholderText", "Ví dụ: 25000");
        for (JComponent c :
                new JComponent[] {txtMa, txtTen, txtMaVach, txtGia, ton, cboDanhMuc, cboDonVi}) {
            c.setFont(font(15, false));
            c.setPreferredSize(new Dimension(220, 41));
        }
        JPanel fields = transparent(new BorderLayout(0, 10));
        fields.add(field("Tên thực phẩm *", txtTen), BorderLayout.NORTH);
        JPanel grid = transparent(new GridLayout(3, 2, 14, 10));
        grid.add(field("Mã sản phẩm", txtMa));
        grid.add(field("Mã vạch", txtMaVach));
        grid.add(field("Danh mục *", cboDanhMuc));
        grid.add(field("Đơn vị tính *", cboDonVi));
        grid.add(field("Giá bán (đồng) *", txtGia));
        grid.add(field("Mức tồn tối thiểu", ton));
        fields.add(grid);
        p.add(fields);
        txtMoTa.setFont(font(15, false));
        txtMoTa.setLineWrap(true);
        txtMoTa.setWrapStyleWord(true);
        txtMoTa.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(txtMoTa);
        scroll.setPreferredSize(new Dimension(300, 78));
        p.add(field("Mô tả", scroll), BorderLayout.SOUTH);
        return p;
    }

    private JPanel taoThanhNut() {
        JPanel p = transparent(new BorderLayout(0, 8));
        p.add(error, BorderLayout.NORTH);
        JPanel bar = transparent(new BorderLayout());
        bar.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                        new EmptyBorder(12, 0, 0, 0)));
        bar.add(label("* Thông tin bắt buộc", 13, false, MUTED));
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        huy.setPreferredSize(new Dimension(120, 45));
        luu.setPreferredSize(new Dimension(180, 45));
        luu.setText(themMoi ? "Lưu thực phẩm" : "Lưu thay đổi");
        actions.add(huy);
        actions.add(luu);
        bar.add(actions, BorderLayout.EAST);
        p.add(bar);
        return p;
    }

    private void hienThiDuLieu() {
        txtMa.setText(original.code());
        txtTen.setText(original.getTenSanPham());
        txtMaVach.setText(original.getMaVach());
        txtGia.setText(themMoi ? "" : original.getGiaBan().stripTrailingZeros().toPlainString());
        ton.setText(original.getMucTonToiThieu().stripTrailingZeros().toPlainString());
        if (!groups.isEmpty()) cboDanhMuc.setSelectedIndex(0);
        if (!units.isEmpty()) cboDonVi.setSelectedIndex(0);
        for (int i = 0; i < groups.size(); i++)
            if (groups.get(i).getMaDanhMuc() == original.getMaDanhMuc())
                cboDanhMuc.setSelectedIndex(i);
        for (int i = 0; i < units.size(); i++)
            if (units.get(i).getMaDonViTinh() == original.getMaDonViTinh())
                cboDonVi.setSelectedIndex(i);
        txtMoTa.setText(original.getMoTa());
        dangBan.setSelected(original.getTrangThai());
        anh = original.getAnh();
        boAnh = false;
        hienThiAnh();
    }

    private void hienThiAnh() {
        xemAnh.setImage(anh);
        xoaAnh.setEnabled(!busy && anh != null);
        chonAnh.setText(anh == null ? "Chọn ảnh" : "Đổi ảnh");
        imageText.setText("JPG, PNG · tối đa 5 MB");
        imageText.setToolTipText("Kích thước ảnh tối đa 4096 × 4096 pixel.");
        xemAnh.setToolTipText(anh == null ? "Chưa chọn ảnh" : "Ảnh sản phẩm");
    }

    static BufferedImage readImage(File file) throws IOException {
        if (!file.isFile() || file.length() > 5L * 1024 * 1024)
            throw new IOException("Ảnh vượt quá 5 MB hoặc không tồn tại.");
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (!name.matches(".*[.](png|jpg|jpeg)")) throw new IOException("Chỉ hỗ trợ ảnh JPG, PNG.");
        try (ImageInputStream stream = ImageIO.createImageInputStream(file)) {
            if (stream == null) throw new IOException("Không đọc được ảnh.");
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IOException("Không đọc được ảnh.");
            ImageReader r = readers.next();
            try {
                r.setInput(stream, true, true);
                String format = r.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("png") && !format.equals("jpeg") && !format.equals("jpg"))
                    throw new IOException("Chỉ hỗ trợ ảnh JPG, PNG.");
                if (r.getWidth(0) > 4096 || r.getHeight(0) > 4096)
                    throw new IOException("Ảnh tối đa 4096 × 4096 pixel.");
                BufferedImage result = r.read(0);
                if (result == null) throw new IOException("Không đọc được ảnh.");
                return result;
            } finally {
                r.dispose();
            }
        }
    }

    private void moAnh() {
        if (busy) return;
        JFileChooser f = new JFileChooser();
        f.setAcceptAllFileFilterUsed(false);
        f.setFileFilter(new FileNameExtensionFilter("Ảnh JPG, PNG", "jpg", "jpeg", "png"));
        if (f.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            anh = readImage(f.getSelectedFile());
            boAnh = false;
            clearError();
            hienThiAnh();
        } catch (IOException e) {
            showError(e.getMessage(), chonAnh);
        }
    }

    private void restrict(JTextField field, Predicate<String> accepts, String warning) {
        ((AbstractDocument) field.getDocument())
                .setDocumentFilter(
                        new DocumentFilter() {
                            @Override
                            public void insertString(
                                    FilterBypass b, int offset, String text, AttributeSet a)
                                    throws BadLocationException {
                                replace(b, offset, 0, text, a);
                            }

                            @Override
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
                                } else showError(warning, field);
                            }
                        });
    }

    private void clearError() {
        error.setText(" ");
        error.setToolTipText(null);
        for (JComponent c :
                new JComponent[] {
                    txtTen, txtMaVach, txtGia, ton, cboDanhMuc, cboDonVi, txtMoTa, chonAnh
                }) c.putClientProperty("JComponent.outline", null);
    }

    void showError(String msg, JComponent c) {
        error.setForeground(RED);
        error.setText(msg == null ? "Không thể lưu thực phẩm." : msg);
        error.setToolTipText(msg);
        if (c != null) {
            c.putClientProperty("JComponent.outline", "error");
            c.requestFocusInWindow();
        }
    }

    private SanPham validated() {
        clearError();
        String name = txtTen.getText().strip(),
                barcode = txtMaVach.getText().strip(),
                desc = txtMoTa.getText().strip();
        if (name.isEmpty() || name.length() > 150) {
            showError("Tên thực phẩm cần từ 1 đến 150 ký tự.", txtTen);
            return null;
        }
        if (barcode.length() > 50) {
            showError("Mã vạch tối đa 50 ký tự.", txtMaVach);
            return null;
        }
        if (!barcode.matches("[ -~]*")) {
            showError("Mã vạch chỉ nhận ký tự Latin không dấu, số và ký hiệu ASCII.", txtMaVach);
            return null;
        }
        // Mã vạch nội bộ có thể dùng chữ (ví dụ SP001 trong SQL hiện có).
        for (SanPham s : danhSach)
            if (s.getMaSanPham() != original.getMaSanPham()
                    && !barcode.isEmpty()
                    && barcode.equalsIgnoreCase(s.getMaVach())) {
                showError("Mã vạch đã được dùng cho " + s.getTenSanPham() + ".", txtMaVach);
                return null;
            }
        BigDecimal price, min;
        try {
            String s = txtGia.getText().strip().replace(',', '.');
            if (!s.matches("[0-9]{1,16}([.][0-9]{1,2})?")) throw new NumberFormatException();
            price = new BigDecimal(s);
            if (price.signum() <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Nhập giá bán dương, tối đa 16 chữ số nguyên và 2 số lẻ.", txtGia);
            return null;
        }
        try {
            String s = ton.getText().strip().replace(',', '.');
            if (!s.matches("[0-9]{1,9}([.][0-9]{1,3})?")) throw new NumberFormatException();
            min = new BigDecimal(s);
            if (min.signum() < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Tồn tối thiểu từ 0, tối đa 9 chữ số nguyên và 3 số lẻ.", ton);
            return null;
        }
        if (cboDanhMuc.getSelectedIndex() < 0) {
            showError("Chọn danh mục.", cboDanhMuc);
            return null;
        }
        if (cboDonVi.getSelectedIndex() < 0) {
            showError("Chọn đơn vị tính.", cboDonVi);
            return null;
        }
        if (desc.length() > 500) {
            showError("Mô tả tối đa 500 ký tự.", txtMoTa);
            return null;
        }
        SanPham d = new SanPham(original);
        d.setTenSanPham(name);
        d.setMaVach(barcode);
        d.setGiaBan(price);
        d.setMaDanhMuc(groups.get(cboDanhMuc.getSelectedIndex()).getMaDanhMuc());
        d.setMaDonViTinh(units.get(cboDonVi.getSelectedIndex()).getMaDonViTinh());
        d.setMucTonToiThieu(min);
        d.setMoTa(desc);
        d.setTrangThai(dangBan.isSelected());
        d.setAnh(anh);
        if (boAnh && anh == null) d.setHinhAnh(SanPhamService.NO_IMAGE);
        return d;
    }

    private void submit() {
        if (busy || saveAction == null) return;
        SanPham d = validated();
        if (d != null) saveAction.accept(d);
    }

    void setBusy(boolean value) {
        busy = value;
        for (JComponent c :
                new JComponent[] {
                    txtTen,
                    txtMaVach,
                    txtGia,
                    ton,
                    cboDanhMuc,
                    cboDonVi,
                    txtMoTa,
                    dangBan,
                    chonAnh,
                    huy,
                    close,
                    luu
                }) c.setEnabled(!value);
        xoaAnh.setEnabled(!value && anh != null);
        if (value) {
            error.setForeground(MUTED);
            error.setText("Đang lưu…");
        } else error.setForeground(RED);
    }

    void saved() {
        daLuu = true;
        if (cuaSo != null) cuaSo.dispose();
    }

    private void cancel() {
        if (!busy && cuaSo != null) cuaSo.dispose();
    }
}
