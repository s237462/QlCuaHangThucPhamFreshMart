package view;

import java.awt.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class Header extends JPanel {

    private static final long serialVersionUID = 1L;

    private JLabel lblTitle;
    private JLabel lblTime;
    private JLabel lblName;
    private JLabel lblRole;

    private Timer timer;

    public Header() {

        setLayout(new BorderLayout());

        setBackground(Color.WHITE);

        setPreferredSize(new Dimension(0, 85));

        setBorder(new EmptyBorder(12, 28, 12, 28));

        initComponents();
    }

    private void initComponents() {

        // Tiêu đề trang
        lblTitle = new JLabel("Tổng quan");

        lblTitle.setFont(
                new Font("Segoe UI", Font.BOLD, 25)
        );

        lblTitle.setForeground(
                new Color(30, 41, 59)
        );

        add(lblTitle, BorderLayout.WEST);

        // Thông tin bên phải
        JPanel rightPanel = new JPanel();

        rightPanel.setOpaque(false);

        rightPanel.setLayout(
                new BoxLayout(rightPanel, BoxLayout.X_AXIS)
        );

        // Ngày giờ
        lblTime = new JLabel();

        lblTime.setFont(
                new Font("Segoe UI", Font.PLAIN, 14)
        );

        lblTime.setForeground(
                new Color(100, 116, 139)
        );

        updateTime();

        timer = new Timer(1000, e -> updateTime());

        // Đường phân cách
        JSeparator separator =
                new JSeparator(SwingConstants.VERTICAL);

        separator.setMaximumSize(
                new Dimension(2, 35)
        );

        // Avatar
        RoundedPanel avatar = new RoundedPanel(44);

        avatar.setLayout(new BorderLayout());

        avatar.setBackground(
                new Color(220, 252, 231)
        );

        avatar.setPreferredSize(new Dimension(44, 44));
        avatar.setMaximumSize(new Dimension(44, 44));
        avatar.setMinimumSize(new Dimension(44, 44));

        JLabel lblAvatar = new JLabel(
                util.Session.user().chuCai(), SwingConstants.CENTER
        );

        lblAvatar.setFont(
                new Font("Segoe UI", Font.BOLD, 15)
        );

        lblAvatar.setForeground(
                new Color(21, 128, 61)
        );

        avatar.add(lblAvatar);

        // Thông tin người dùng
        JPanel userPanel = new JPanel();

        userPanel.setOpaque(false);

        userPanel.setLayout(
                new BoxLayout(userPanel, BoxLayout.Y_AXIS)
        );

        lblName = new JLabel(util.Session.user().hoTen());

        lblName.setFont(
                new Font("Segoe UI", Font.BOLD, 15)
        );

        lblName.setForeground(
                new Color(30, 41, 59)
        );

        lblRole = new JLabel(util.Session.user().vaiTro());

        lblRole.setFont(
                new Font("Segoe UI", Font.PLAIN, 13)
        );

        lblRole.setForeground(
                new Color(100, 116, 139)
        );

        userPanel.add(lblName);
        userPanel.add(Box.createVerticalStrut(3));
        userPanel.add(lblRole);

        JButton change=new JButton("Đổi mật khẩu");
        change.addActionListener(e->DoiMatKhauDialog.mo(this,util.Session.user()));
        rightPanel.add(change);rightPanel.add(Box.createHorizontalStrut(18));
        rightPanel.add(lblTime);
        rightPanel.add(Box.createHorizontalStrut(25));

        rightPanel.add(separator);
        rightPanel.add(Box.createHorizontalStrut(25));

        rightPanel.add(avatar);
        rightPanel.add(Box.createHorizontalStrut(12));

        rightPanel.add(userPanel);

        add(rightPanel, BorderLayout.EAST);
    }

    // Thay đổi tiêu đề
    public void setTitle(String title) {

        lblTitle.setText(title);
    }

    // Cập nhật thông tin nhân viên
    public void setUserInfo(String name, String role) {

        lblName.setText(name);
        lblRole.setText(role);
    }

    // Cập nhật ngày giờ
    private void updateTime() {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy  |  HH:mm:ss"
                );

        lblTime.setText(
                LocalDateTime.now().format(formatter)
        );
    }

    @Override
    public void addNotify() {

        super.addNotify();

        if (timer != null) {
            timer.start();
        }
    }

    @Override
    public void removeNotify() {

        if (timer != null) {
            timer.stop();
        }

        super.removeNotify();
    }
}