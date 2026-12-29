package view;

import static view.NhanVienPanel.*;

import model.*;

import service.NhanVienService;

import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;

@SuppressWarnings("serial")
public class NhanVienDialog extends JPanel {
    private final JTextField ten = new JTextField(),
            sdt = new JTextField(),
            sinh = new JTextField(),
            vao = new JTextField(),
            email = new JTextField(),
            diaChi = new JTextField();
    private final JComboBox<ChucVu> role;
    private final JComboBox<String>
            gender = new JComboBox<>(new String[] {"", "Nam", "Nữ", "Khác"}),
            state = new JComboBox<>(new String[] {"Đang làm việc", "Đã nghỉ việc"});
    private final JLabel error = text(" ", 13, RED);
    private final NhanVien old;
    private boolean saving, saved;
    private final NhanVienService service;
    private final JButton save = btn("Lưu nhân viên", G, W, this::submit);
    private final JButton cancel = btn("Hủy", BG, D, this::close);

    static boolean mo(Component parent, NhanVien n, List<ChucVu> roles, NhanVienService service) {
        var ui = new NhanVienDialog(n, roles, service);
        JDialog d =
                new JDialog(
                        SwingUtilities.getWindowAncestor(parent),
                        "FreshMart • Nhân viên",
                        Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        d.addWindowListener(
                new WindowAdapter() {
                    public void windowClosing(WindowEvent e) {
                        ui.close();
                    }
                });
        d.getRootPane()
                .registerKeyboardAction(
                        e -> ui.close(), KeyStroke.getKeyStroke("ESCAPE"), WHEN_IN_FOCUSED_WINDOW);
        d.setContentPane(scroll(ui));
        d.pack();
        var screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(746, screen.width - 24), Math.min(740, screen.height - 24));
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return ui.saved;
    }

    private void close() {
        if (!saving) SwingUtilities.getWindowAncestor(this).dispose();
    }

    private JPanel field(String title, JComponent c) {
        var p = box(new BorderLayout(0, 7), null, 0);
        p.add(text(title, 14, D), BorderLayout.NORTH);
        c.setPreferredSize(new Dimension(246, 42));
        p.add(c);
        return p;
    }

    private void restrict(JTextField t, String pattern, String msg) {
        ((AbstractDocument) t.getDocument())
                .setDocumentFilter(
                        new DocumentFilter() {
                            public void insertString(
                                    FilterBypass b, int at, String s, AttributeSet a)
                                    throws BadLocationException {
                                replace(b, at, 0, s, a);
                            }

                            public void replace(
                                    FilterBypass b, int off, int len, String s, AttributeSet a)
                                    throws BadLocationException {
                                var doc = b.getDocument();
                                String next =
                                        new StringBuilder(doc.getText(0, doc.getLength()))
                                                .replace(off, off + len, s == null ? "" : s)
                                                .toString();
                                if (next.matches(pattern)) {
                                    super.replace(b, off, len, s, a);
                                    error.setText(" ");
                                } else error.setText(msg);
                            }
                        });
    }

    NhanVienDialog(NhanVien n, List<ChucVu> roles, NhanVienService service) {
        old = n;
        this.service = service;
        role = new JComboBox<>(roles.toArray(ChucVu[]::new));
        role.setSelectedIndex(-1);
        setLayout(new BorderLayout(0, 21));
        setBackground(W);
        setBorder(new EmptyBorder(25, 30, 24, 30));
        var title = box(new GridLayout(2, 1, 0, 6), null, 0);
        title.add(text(n == null ? "Thêm nhân viên" : "Chỉnh sửa nhân viên", 23, D));
        title.add(text(n == null ? "Mã nhân viên được tạo tự động khi lưu." : n.ma(), 14, M));
        add(title, BorderLayout.NORTH);
        var fields = box(new GridLayout(4, 2, 20, 17), null, 0);
        fields.add(field("Họ và tên *", ten));
        fields.add(field("Chức vụ *", role));
        fields.add(field("Giới tính", gender));
        fields.add(field("Ngày sinh", sinh));
        fields.add(field("Ngày vào làm *", vao));
        fields.add(field("Số điện thoại", sdt));
        fields.add(field("Email", email));
        fields.add(field("Địa chỉ", diaChi));
        add(fields);
        sinh.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
        vao.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
        vao.setText(DATE.format(n == null ? LocalDate.now() : n.vaoLam()));
        if (n != null) {
            ten.setText(n.ten());
            role.setSelectedItem(n.chucVu());
            if (!List.of("", "Nam", "Nữ", "Khác").contains(n.gioiTinh()))
                gender.addItem(n.gioiTinh());
            gender.setSelectedItem(n.gioiTinh());
            sinh.setText(n.sinh() == null ? "" : DATE.format(n.sinh()));
            sdt.setText(n.sdt());
            email.setText(n.email());
            diaChi.setText(n.diaChi());
            state.setSelectedIndex(n.dangLam() ? 0 : 1);
        }
        restrict(ten, "[\\p{L}\\p{M} .’'-]{0,100}", "Tên tối đa 100 ký tự, không nhập số.");
        restrict(sdt, "[0-9]{0,15}", "Số điện thoại chỉ nhận chữ số, tối đa 15 số.");
        for (var t : List.of(sinh, vao))
            restrict(t, "[0-9/]{0,10}", "Ngày dùng định dạng dd/MM/yyyy.");
        var bottom = box(new BorderLayout(0, 12), null, 0);
        var statePanel = box(new BorderLayout(), BG, 12);
        statePanel.add(text("Trạng thái", 15, D));
        statePanel.add(state, BorderLayout.EAST);
        bottom.add(statePanel, BorderLayout.NORTH);
        bottom.add(error);
        var actions = box(new GridLayout(1, 2, 12, 0), null, 0);
        actions.add(cancel);
        actions.add(save);
        bottom.add(actions, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    private void lock(boolean v) {
        saving = v;
        for (JComponent c :
                new JComponent[] {
                    ten, role, gender, sinh, vao, sdt, email, diaChi, state, save, cancel
                }) c.setEnabled(!v);
    }

    private void submit() {
        if (saving) return;
        try {
            var v =
                    new NhanVien(
                            old == null ? 0 : old.id(),
                            ten.getText().strip().replaceAll(" +", " "),
                            (String) gender.getSelectedItem(),
                            sinh.getText().isBlank() ? null : LocalDate.parse(sinh.getText(), DATE),
                            LocalDate.parse(vao.getText(), DATE),
                            sdt.getText(),
                            email.getText().strip(),
                            diaChi.getText().strip(),
                            (ChucVu) role.getSelectedItem(),
                            state.getSelectedIndex() == 0,
                            old == null ? null : old.taiKhoan());
            NhanVienService.kiemTra(v);
            if (old != null
                    && old.dangLam() != v.dangLam()
                    && ThongBaoDialog.showConfirmDialog(
                                    this,
                                    v.dangLam()
                                            ? "Khôi phục làm việc? Tài khoản bị khóa sẽ không tự"
                                                  + " mở."
                                            : "Cho nghỉ việc và khóa tài khoản nếu có?",
                                    "Xác nhận",
                                    JOptionPane.YES_NO_OPTION)
                            != JOptionPane.YES_OPTION) return;
            lock(true);
            error.setText(" ");
            new SwingWorker<Void, Void>() {
                protected Void doInBackground() throws Exception {
                    service.luu(v);
                    return null;
                }

                protected void done() {
                    lock(false);
                    try {
                        get();
                        saved = true;
                        close();
                    } catch (Exception ex) {
                        String msg = error(ex.getCause() == null ? ex : ex.getCause());
                        error.setText(msg);
                        error.setToolTipText(msg);
                    }
                }
            }.execute();
        } catch (DateTimeException e) {
            error.setText("Kiểm tra ngày sinh và ngày vào làm theo dd/MM/yyyy.");
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
        }
    }

    static int hoSo(Component parent, NhanVien v) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog =
                new JDialog(owner, "Hồ sơ nhân viên", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        int[] action = {0};
        IntConsumer done =
                i -> {
                    action[0] = i;
                    dialog.dispose();
                };
        JPanel shaded =
                new JPanel(new BorderLayout()) {
                    protected void paintComponent(Graphics g) {
                        g.setColor(new Color(10, 34, 26, 105));
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                };
        shaded.setOpaque(false);
        Rectangle bounds = owner.getBounds();
        if (owner instanceof JFrame frame) {
            var cp = frame.getContentPane();
            bounds = new Rectangle(cp.getLocationOnScreen(), cp.getSize());
        }
        boolean overlay =
                owner.getGraphicsConfiguration()
                        .getDevice()
                        .isWindowTranslucencySupported(
                                GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        if (overlay)
            try {
                dialog.setBackground(new Color(0, 0, 0, 0));
            } catch (UnsupportedOperationException ex) {
                overlay = false;
            }
        int width = Math.min(560, bounds.width);
        if (!overlay)
            bounds = new Rectangle(bounds.x + bounds.width - width, bounds.y, width, bounds.height);
        shaded.addMouseListener(
                new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        if (e.getX() < shaded.getWidth() - width) done.accept(0);
                    }
                });
        var content = profile(v, done);
        content.setPreferredSize(new Dimension(width, bounds.height));
        shaded.add(content, BorderLayout.EAST);
        dialog.setContentPane(shaded);
        dialog.setBounds(bounds);
        dialog.getRootPane()
                .registerKeyboardAction(
                        e -> done.accept(0),
                        KeyStroke.getKeyStroke("ESCAPE"),
                        WHEN_IN_FOCUSED_WINDOW);
        dialog.setVisible(true);
        return action[0];
    }

    static JPanel profile(NhanVien v, IntConsumer done) {
        var panel = box(new BorderLayout(0, 18), W, 28);
        panel.add(
                row(text("Hồ sơ nhân viên", 23, D), btn("×", BG, D, () -> done.accept(0))),
                BorderLayout.NORTH);
        var info = box(new BorderLayout(15, 0), W, 4);
        info.add(new JLabel(avatar(v, 68)), BorderLayout.WEST);
        var who = box(new GridLayout(2, 1), null, 0);
        JLabel title = text(v.ten(), 19, D);
        title.setToolTipText(v.ten());
        who.add(title);
        who.add(text(v.ma() + "  •  " + v.chucVu().ten(), 14, M));
        info.add(who);
        info.add(
                text(v.dangLam() ? "● Đang làm" : "● Đã nghỉ", 14, v.dangLam() ? G : M),
                BorderLayout.EAST);
        var lines = box(new GridLayout(10, 1), W, 0);
        lines.setPreferredSize(new Dimension(420, 540));
        String[] keys = {
            "Giới tính",
            "Ngày sinh",
            "Điện thoại",
            "Email",
            "Địa chỉ",
            "Chức vụ",
            "Ngày vào làm",
            "Tài khoản"
        };
        String[] vals = {
            v.gioiTinh(),
            v.sinh() == null ? "" : DATE.format(v.sinh()),
            v.sdt(),
            v.email(),
            v.diaChi(),
            v.chucVu().ten(),
            DATE.format(v.vaoLam()),
            v.tinhTrangTK()
        };
        for (int i = 0; i < keys.length; i++) {
            if (i == 0 || i == 5)
                lines.add(text(i == 0 ? "Thông tin cá nhân" : "Công việc", 18, G));
            var line = box(new BorderLayout(), W, 0);
            line.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BG));
            var key = text(keys[i], 14, M);
            key.setPreferredSize(new Dimension(165, 36));
            line.add(key, BorderLayout.WEST);
            var label = text(vals[i].isBlank() ? "—" : vals[i], 15, D);
            label.setToolTipText(vals[i]);
            line.add(label);
            lines.add(line);
        }
        var body = box(new BorderLayout(0, 15), W, 0);
        body.add(info, BorderLayout.NORTH);
        body.add(lines);
        var wrap = box(new BorderLayout(), W, 0);
        wrap.add(body, BorderLayout.NORTH);
        panel.add(scroll(wrap));
        var buttons = box(new GridLayout(1, 3, 9, 0), null, 0);
        buttons.add(btn("Xóa", new Color(0xfdeceb), RED, () -> done.accept(3)));
        buttons.add(
                btn(
                        v.dangLam() ? "Cho nghỉ việc" : "Khôi phục",
                        new Color(0xfff2db),
                        new Color(0x905415),
                        () -> done.accept(2)));
        buttons.add(btn("Chỉnh sửa", G, W, () -> done.accept(1)));
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }
}
