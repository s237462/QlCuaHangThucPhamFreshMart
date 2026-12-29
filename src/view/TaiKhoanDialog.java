package view;

import static view.NhanVienPanel.*;

import model.TaiKhoan;

import service.TaiKhoanService;

import java.awt.*;
import java.awt.event.*;
import java.util.List;

import javax.swing.*;
import javax.swing.text.*;

@SuppressWarnings("serial")
public class TaiKhoanDialog extends JPanel {
    private final JTextField login = new JTextField(), number = new JTextField();
    private final JPasswordField code = new JPasswordField(),
            password = new JPasswordField(),
            again = new JPasswordField(),
            current = new JPasswordField();
    private final JLabel msg = text(" ", 13, RED), role = text("", 15, G);
    private final JComboBox<TaiKhoan> staff;
    private final boolean first, self;
    private final TaiKhoan target;
    private final TaiKhoanService service = new TaiKhoanService();
    private final JButton cancel = btn("Hủy", BG, D, this::close),
            save = btn("Tạo tài khoản", G, W, this::submit);
    private boolean busy, saved;

    static String error(Throwable t) {
        if (t instanceof java.sql.SQLException s) {
            if (s.getErrorCode() == 2627
                    || s.getErrorCode() == 2601
                    || "23505".equals(s.getSQLState()))
                return "Tên đăng nhập hoặc nhân viên đã có tài khoản.";
            if (s.getErrorCode() == 208)
                return "Kiểm tra CSDL. Lần đầu cần chạy KhoiTaoQuanLy.sql.";
            return "Không ghi được dữ liệu. Kiểm tra SQL Server.";
        }
        return t instanceof SecurityException || t instanceof IllegalArgumentException
                ? t.getMessage()
                : "Không thể thực hiện yêu cầu.";
    }

    static void setup(Component owner) {
        new TaiKhoanDialog(null, null, null).showModal(owner);
    }

    static boolean create(Component owner, List<TaiKhoan> staff, TaiKhoan n) {
        if (staff.isEmpty()) {
            ThongBaoDialog.showMessageDialog(
                    owner, "Không có nhân viên đang làm việc đủ điều kiện để cấp tài khoản.");
            return false;
        }
        return new TaiKhoanDialog(staff, n, null).showModal(owner);
    }

    static boolean password(Component owner, TaiKhoan n) {
        return new TaiKhoanDialog(List.of(), null, n).showModal(owner);
    }

    private boolean showModal(Component parent) {
        JDialog d =
                new JDialog(
                        SwingUtilities.getWindowAncestor(parent),
                        "FreshMart • Tài khoản",
                        Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        d.addWindowListener(
                new WindowAdapter() {
                    public void windowClosing(WindowEvent e) {
                        close();
                    }
                });
        d.getRootPane()
                .registerKeyboardAction(
                        e -> close(), KeyStroke.getKeyStroke("ESCAPE"), WHEN_IN_FOCUSED_WINDOW);
        d.getRootPane().setDefaultButton(save);
        d.setContentPane(scroll(this));
        d.pack();
        var r = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(
                Math.min(664, r.width - 16),
                Math.min(getPreferredSize().height + 62, r.height - 24));
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return saved;
    }

    private void close() {
        if (!busy) {
            for (var p : List.of(code, current, password, again)) p.setText("");
            SwingUtilities.getWindowAncestor(this).dispose();
        }
    }

    private void line(JComponent c, int h) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        c.setPreferredSize(new Dimension(550, h));
        c.setAlignmentX(LEFT_ALIGNMENT);
        add(c);
        add(Box.createVerticalStrut(9));
    }

    private void field(String s, JComponent c) {
        line(text(s, 14, D), 20);
        if (c instanceof JPasswordField pw) {
            char echo = pw.getEchoChar();
            var eye = new JButton("Hiện");
            eye.setForeground(G);
            eye.addActionListener(
                    e -> {
                        boolean hidden = pw.getEchoChar() != 0;
                        pw.setEchoChar(hidden ? (char) 0 : echo);
                        eye.setText(hidden ? "Ẩn" : "Hiện");
                    });
            pw.putClientProperty("JTextField.trailingComponent", eye);
        }
        line(c, 43);
    }

    TaiKhoanDialog(List<TaiKhoan> list, TaiKhoan selected, TaiKhoan target) {
        first = list == null;
        this.target = target;
        self = target != null && target.id() == util.Session.user().id();
        staff = new JComboBox<>(first ? new TaiKhoan[0] : list.toArray(TaiKhoan[]::new));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(W);
        setBorder(new javax.swing.border.EmptyBorder(24, 31, 14, 31));
        String title =
                first
                        ? "Khởi tạo quản lý"
                        : target == null
                                ? "Tạo tài khoản"
                                : self ? "Đổi mật khẩu" : "Đặt lại mật khẩu";
        save.setText(title);
        line(text(title, 24, D), 38);
        line(
                text(
                        first
                                ? "Chạy KhoiTaoQuanLy.sql trong SSMS để lấy mã dùng một lần."
                                : target == null
                                        ? "Chỉ hiển thị nhân viên đang làm việc và chưa có tài"
                                              + " khoản."
                                        : target + "  •  " + target.ten(),
                        14,
                        M),
                24);
        if (first) {
            field("Mã khởi tạo từ SQL Server *", code);
            field("Mã nhân viên quản lý * (ví dụ 1)", number);
        } else if (target == null) {
            field("Nhân viên *", staff);
            if (selected != null) staff.setSelectedItem(selected);
            staff.addActionListener(e -> update());
            update();
        }
        if (target == null) {
            ((AbstractDocument) login.getDocument())
                    .setDocumentFilter(
                            new DocumentFilter() {
                                public void insertString(
                                        FilterBypass b, int off, String s, AttributeSet a)
                                        throws BadLocationException {
                                    replace(b, off, 0, s, a);
                                }

                                public void replace(
                                        FilterBypass b,
                                        int off,
                                        int length,
                                        String s,
                                        AttributeSet a)
                                        throws BadLocationException {
                                    var d = b.getDocument();
                                    String next =
                                            new StringBuilder(d.getText(0, d.getLength()))
                                                    .replace(off, off + length, s == null ? "" : s)
                                                    .toString();
                                    if (next.matches("[A-Za-z0-9_.@-]{0,50}")) {
                                        super.replace(b, off, length, s, a);
                                        msg.setText(" ");
                                    } else
                                        msg.setText(
                                                "Chỉ dùng chữ không dấu, số và _ . @ - (tối đa 50"
                                                    + " ký tự).");
                                }
                            });
            field("Tên đăng nhập *", login);
        }
        if (self) field("Mật khẩu hiện tại *", current);
        field("Mật khẩu mới * (ít nhất 8 ký tự)", password);
        field("Nhập lại mật khẩu mới *", again);
        if (!first && target == null) {
            var p = box(new BorderLayout(), BG, 12);
            p.add(role);
            line(p, 51);
        }
        line(msg, 27);
        var actions = box(new GridLayout(1, 2, 12, 0), null, 0);
        actions.add(cancel);
        actions.add(save);
        line(actions, 47);
    }

    private void update() {
        var n = (TaiKhoan) staff.getSelectedItem();
        if (n != null) role.setText("Quyền theo hồ sơ   •   " + n.vaiTro());
    }

    private void submit() {
        if (busy) return;
        int id = 0;
        if (first)
            try {
                id = Integer.parseInt(number.getText().strip().replaceFirst("(?i)^NV", ""));
            } catch (NumberFormatException ex) {
                msg.setText("Nhập mã nhân viên quản lý hợp lệ.");
                return;
            }
        else if (target == null) {
            if (staff.getSelectedItem() == null) return;
            id = ((TaiKhoan) staff.getSelectedItem()).nv();
        }
        int nv = id;
        String name = login.getText(), token = first ? new String(code.getPassword()) : null;
        char[] p = password.getPassword(),
                repeat = again.getPassword(),
                old = self ? current.getPassword() : null;
        busy = true;
        save.setEnabled(false);
        cancel.setEnabled(false);
        msg.setText("Đang xử lý…");
        for (JComponent c : List.of(login, number, staff, current, password, again, code))
            c.setEnabled(false);
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                if (target == null) service.create(nv, name, p, repeat, token);
                else service.password(target.id(), old, p, repeat);
                return null;
            }

            protected void done() {
                busy = false;
                save.setEnabled(true);
                cancel.setEnabled(true);
                for (JComponent c : List.of(login, number, staff, current, password, again, code))
                    c.setEnabled(true);
                try {
                    get();
                    saved = true;
                    if (first)
                        ThongBaoDialog.showMessageDialog(
                                TaiKhoanDialog.this,
                                "Đã tạo quản lý. Hãy đăng nhập bằng tài khoản vừa tạo.");
                    close();
                } catch (Exception ex) {
                    msg.setText(error(ex.getCause()));
                    msg.setToolTipText(msg.getText());
                }
            }
        }.execute();
    }
}
