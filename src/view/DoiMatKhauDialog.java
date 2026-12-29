package view;

import model.TaiKhoan;

import java.awt.*;

import javax.swing.*;

public final class DoiMatKhauDialog {
    public static boolean mo(Component owner, TaiKhoan n) {
        boolean self = n.id() == util.Session.user().id();
        if (!TaiKhoanDialog.password(owner, n)) return false;
        Window w = SwingUtilities.getWindowAncestor(owner);
        if (self && w instanceof MainFrame frame) {
            frame.finishSession();
            ThongBaoDialog.showMessageDialog(null, "Đã đổi mật khẩu. Hãy đăng nhập lại.");
        } else ThongBaoDialog.showMessageDialog(owner, "Đã đặt lại mật khẩu.");
        return true;
    }
}
