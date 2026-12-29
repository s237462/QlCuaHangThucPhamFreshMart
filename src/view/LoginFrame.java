package view;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.util.Arrays;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    // ================= MÀU SẮC =================

    private static final Color PRIMARY = new Color(22, 163, 74);
    private static final Color DARK_GREEN = new Color(21, 128, 61);
    private static final Color TEXT = new Color(30, 41, 59);
    private static final Color GRAY = new Color(100, 116, 139);
    private static final Color ERROR = new Color(220, 38, 38);

    // ================= THÀNH PHẦN =================

    private JTextField txtUsername;
    private JPasswordField txtPassword;

    private JButton btnLogin;
    private JButton btnShowPassword;

    private JLabel lblMessage;

    // ================= CONSTRUCTOR =================

    public LoginFrame() {

        setTitle("FreshMart - Đăng nhập");
        setSize(1050, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        initComponents();
    }

    // ================= KHỞI TẠO GIAO DIỆN =================

    private void initComponents() {

        JPanel mainPanel = new JPanel(new GridLayout(1, 2));

        mainPanel.add(createLeftPanel());
        mainPanel.add(createRightPanel());

        setContentPane(mainPanel);

        getRootPane().setDefaultButton(btnLogin);
    }

    // ================= GIAO DIỆN BÊN TRÁI =================

    private JPanel createLeftPanel() {

        JPanel panel = new JPanel() {

            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {

                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                // Nền chuyển màu Gradient
                GradientPaint gradient = new GradientPaint(
                        0, 0,
                        new Color(5, 105, 65),
                        getWidth(), getHeight(),
                        new Color(22, 163, 74)
                );

                g2.setPaint(gradient);

                g2.fillRect(0, 0, getWidth(), getHeight());

                // Họa tiết trang trí
                g2.setColor(new Color(255, 255, 255, 18));

                g2.fillOval(-130, -120, 350, 350);

                g2.fillOval(
                        getWidth() - 200,
                        getHeight() - 200,
                        350, 350
                );

                g2.fillOval(370, 60, 80, 80);
                g2.fillOval(50, 450, 55, 55);

                g2.setColor(new Color(255, 255, 255, 12));

                g2.fillOval(300, 400, 130, 130);

                g2.dispose();
            }
        };

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setBorder(new EmptyBorder(50, 30, 40, 30));

        // Logo
        JPanel logo = createLogo();

        // Tên thương hiệu
        JLabel lblBrand = new JLabel("FreshMart");

        lblBrand.setFont(
                new Font("Segoe UI", Font.BOLD, 50)
        );

        lblBrand.setForeground(Color.WHITE);
        lblBrand.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Slogan
        JLabel lblSlogan = new JLabel(
                "Tươi mỗi ngày - Khỏe mỗi nhà"
        );

        lblSlogan.setFont(
                new Font("Segoe UI", Font.PLAIN, 21)
        );

        lblSlogan.setForeground(new Color(220, 252, 231));
        lblSlogan.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Đường kẻ trang trí
        JPanel line = new JPanel();

        line.setMaximumSize(new Dimension(70, 3));
        line.setBackground(new Color(187, 247, 208));
        line.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Mô tả hệ thống
        JLabel lblDescription = new JLabel(
                "Hệ thống quản lý cửa hàng thực phẩm"
        );

        lblDescription.setFont(
                new Font("Segoe UI", Font.PLAIN, 16)
        );

        lblDescription.setForeground(Color.WHITE);
        lblDescription.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Nội dung phía dưới
        JLabel lblFooter = new JLabel(
                "FRESHMART MANAGEMENT SYSTEM"
        );

        lblFooter.setFont(
                new Font("Segoe UI", Font.BOLD, 12)
        );

        lblFooter.setForeground(new Color(209, 250, 229));
        lblFooter.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Sắp xếp giao diện
        panel.add(Box.createVerticalGlue());

        panel.add(logo);
        panel.add(Box.createVerticalStrut(22));

        panel.add(lblBrand);
        panel.add(Box.createVerticalStrut(12));

        panel.add(lblSlogan);
        panel.add(Box.createVerticalStrut(25));

        panel.add(line);
        panel.add(Box.createVerticalStrut(25));

        panel.add(lblDescription);

        panel.add(Box.createVerticalGlue());

        panel.add(lblFooter);

        return panel;
    }

    // ================= VẼ LOGO =================

    private JPanel createLogo() {

        JPanel logo = new JPanel() {

            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {

                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                // Nền trắng bo góc
                g2.setColor(Color.WHITE);

                g2.fillRoundRect(
                        5, 5, 120, 120, 40, 40
                );

                // Vẽ chiếc lá
                g2.setColor(PRIMARY);

                Path2D leaf = new Path2D.Double();

                leaf.moveTo(35, 90);
                leaf.curveTo(15, 40, 65, 25, 101, 29);
                leaf.curveTo(105, 70, 80, 110, 35, 90);
                leaf.closePath();

                g2.fill(leaf);

                // Gân lá
                g2.setColor(Color.WHITE);

                g2.setStroke(new BasicStroke(
                        4,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND
                ));

                g2.drawLine(37, 89, 82, 47);
                g2.drawLine(55, 72, 54, 52);
                g2.drawLine(65, 63, 83, 65);

                // Cuống lá
                g2.setColor(PRIMARY);

                g2.drawLine(27, 101, 38, 89);

                g2.dispose();
            }
        };

        logo.setOpaque(false);

        logo.setPreferredSize(new Dimension(130, 130));
        logo.setMaximumSize(new Dimension(130, 130));

        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        return logo;
    }

    // ================= GIAO DIỆN BÊN PHẢI =================

    private JPanel createRightPanel() {

        JPanel panel = new JPanel();

        panel.setBackground(Color.WHITE);

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setBorder(new EmptyBorder(35, 65, 30, 65));

        // ===== THƯƠNG HIỆU =====

        JLabel lblBrand = new JLabel("FRESHMART");

        lblBrand.setFont(
                new Font("Segoe UI", Font.BOLD, 14)
        );

        lblBrand.setForeground(PRIMARY);
        lblBrand.setAlignmentX(Component.LEFT_ALIGNMENT);

        // ===== TIÊU ĐỀ =====

        JLabel lblTitle = new JLabel("Đăng nhập");

        lblTitle.setFont(
                new Font("Segoe UI", Font.BOLD, 36)
        );

        lblTitle.setForeground(TEXT);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        // ===== MÔ TẢ =====

        JLabel lblSubtitle = new JLabel(
                "Chào mừng bạn trở lại hệ thống!"
        );

        lblSubtitle.setFont(
                new Font("Segoe UI", Font.PLAIN, 15)
        );

        lblSubtitle.setForeground(GRAY);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        // ===== TÊN ĐĂNG NHẬP =====

        JLabel lblUsername = createLabel("Tên đăng nhập");

        txtUsername = new JTextField();

        txtUsername.setFont(
                new Font("Segoe UI", Font.PLAIN, 15)
        );

        txtUsername.setPreferredSize(new Dimension(380, 50));

        txtUsername.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 50)
        );

        txtUsername.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtUsername.putClientProperty(
                "JTextField.placeholderText",
                "Nhập tên đăng nhập"
        );

        txtUsername.putClientProperty(
                "JTextField.padding",
                new Insets(0, 10, 0, 10)
        );

        // ===== MẬT KHẨU =====

        JLabel lblPassword = createLabel("Mật khẩu");

        txtPassword = new JPasswordField();

        txtPassword.setFont(
                new Font("Segoe UI", Font.PLAIN, 15)
        );

        txtPassword.setPreferredSize(new Dimension(380, 50));

        txtPassword.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 50)
        );

        txtPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtPassword.putClientProperty(
                "JTextField.placeholderText",
                "Nhập mật khẩu"
        );

        txtPassword.putClientProperty(
                "JTextField.padding",
                new Insets(0, 10, 0, 5)
        );

        // ===== ICON CON MẮT =====

        btnShowPassword = new JButton();

        btnShowPassword.setIcon(new EyeIcon(false, GRAY));

        btnShowPassword.setRolloverIcon(
                new EyeIcon(false, PRIMARY)
        );

        btnShowPassword.setPreferredSize(
                new Dimension(42, 42)
        );

        btnShowPassword.setMargin(
                new Insets(0, 0, 0, 0)
        );

        btnShowPassword.setContentAreaFilled(false);
        btnShowPassword.setBorderPainted(false);
        btnShowPassword.setFocusPainted(false);
        btnShowPassword.setOpaque(false);
        btnShowPassword.setRolloverEnabled(true);

        btnShowPassword.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );

        btnShowPassword.setToolTipText("Hiện mật khẩu");

        btnShowPassword.getAccessibleContext()
                .setAccessibleName("Hiện mật khẩu");

        char defaultEcho = txtPassword.getEchoChar();

        btnShowPassword.addActionListener(e -> {

            boolean isHidden = txtPassword.getEchoChar() != 0;

            if (isHidden) {

                // Hiển thị mật khẩu
                txtPassword.setEchoChar((char) 0);

                btnShowPassword.setIcon(
                        new EyeIcon(true, GRAY)
                );

                btnShowPassword.setRolloverIcon(
                        new EyeIcon(true, PRIMARY)
                );

                btnShowPassword.setToolTipText(
                        "Ẩn mật khẩu"
                );

                btnShowPassword.getAccessibleContext()
                        .setAccessibleName("Ẩn mật khẩu");

            } else {

                // Ẩn mật khẩu
                txtPassword.setEchoChar(defaultEcho);

                btnShowPassword.setIcon(
                        new EyeIcon(false, GRAY)
                );

                btnShowPassword.setRolloverIcon(
                        new EyeIcon(false, PRIMARY)
                );

                btnShowPassword.setToolTipText(
                        "Hiện mật khẩu"
                );

                btnShowPassword.getAccessibleContext()
                        .setAccessibleName("Hiện mật khẩu");
            }

            txtPassword.requestFocusInWindow();
        });

        // Đặt icon bên trong ô mật khẩu
        txtPassword.putClientProperty(
                "JTextField.trailingComponent",
                btnShowPassword
        );

        // ===== THÔNG BÁO LỖI =====

        lblMessage = new JLabel(" ");

        lblMessage.setFont(
                new Font("Segoe UI", Font.PLAIN, 13)
        );

        lblMessage.setForeground(ERROR);

        lblMessage.setAlignmentX(Component.LEFT_ALIGNMENT);

        // ===== NÚT ĐĂNG NHẬP =====

        btnLogin = new JButton("Đăng nhập");

        btnLogin.setFont(
                new Font("Segoe UI", Font.BOLD, 17)
        );

        btnLogin.setForeground(Color.WHITE);
        btnLogin.setBackground(PRIMARY);
        btnLogin.setFocusPainted(false);

        btnLogin.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );

        btnLogin.setPreferredSize(new Dimension(380, 52));

        btnLogin.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 52)
        );

        btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Hiệu ứng hover
        btnLogin.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {

                btnLogin.setBackground(DARK_GREEN);
            }

            @Override
            public void mouseExited(MouseEvent e) {

                btnLogin.setBackground(PRIMARY);
            }
        });

        // Sự kiện đăng nhập
        btnLogin.addActionListener(e -> xuLyDangNhap());

        // ===== PHIÊN BẢN =====

        JLabel lblVersion = new JLabel(
                "© 2026 FreshMart  •  Phiên bản 1.0"
        );

        lblVersion.setFont(
                new Font("Segoe UI", Font.PLAIN, 12)
        );

        lblVersion.setForeground(GRAY);
        lblVersion.setAlignmentX(Component.LEFT_ALIGNMENT);

        // ===== SẮP XẾP GIAO DIỆN =====

        panel.add(Box.createVerticalGlue());

        panel.add(lblBrand);
        panel.add(Box.createVerticalStrut(12));

        panel.add(lblTitle);
        panel.add(Box.createVerticalStrut(8));

        panel.add(lblSubtitle);
        panel.add(Box.createVerticalStrut(35));

        panel.add(lblUsername);
        panel.add(Box.createVerticalStrut(8));

        panel.add(txtUsername);
        panel.add(Box.createVerticalStrut(20));

        panel.add(lblPassword);
        panel.add(Box.createVerticalStrut(8));

        panel.add(txtPassword);
        panel.add(Box.createVerticalStrut(10));

        panel.add(lblMessage);
        panel.add(Box.createVerticalStrut(12));

        panel.add(btnLogin);
        panel.add(Box.createVerticalStrut(6));
        JButton setup=new JButton("Khởi tạo quản lý lần đầu");
        setup.setForeground(DARK_GREEN);setup.setBorderPainted(false);setup.setContentAreaFilled(false);
        setup.setAlignmentX(Component.LEFT_ALIGNMENT);
        setup.addActionListener(e->{if(btnLogin.isEnabled())TaiKhoanDialog.setup(this);});
        panel.add(setup);
        panel.add(Box.createVerticalStrut(4));

        panel.add(lblVersion);

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    // ================= TẠO LABEL DÙNG CHUNG =================

    private JLabel createLabel(String text) {

        JLabel label = new JLabel(text);

        label.setFont(
                new Font("Segoe UI", Font.BOLD, 15)
        );

        label.setForeground(TEXT);

        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        return label;
    }

    // ================= XỬ LÝ ĐĂNG NHẬP =================

    private void xuLyDangNhap() {
        if(!btnLogin.isEnabled())return;
        String username=txtUsername.getText().strip();
        char[] pass=txtPassword.getPassword();
        txtPassword.setText("");
        btnLogin.setEnabled(false);lblMessage.setText("Đang kiểm tra…");
        new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws Exception{
                new service.TaiKhoanService().login(username,pass);return null;
            }
            protected void done(){
                btnLogin.setEnabled(true);
                try{get();}
                catch(Exception ex){
                    Throwable t=ex.getCause();
                    
                    lblMessage.setText(t instanceof java.sql.SQLException?"Không kết nối được CSDL. Kiểm tra SQL Server.":t instanceof SecurityException||t instanceof IllegalArgumentException?t.getMessage():"Không thể đăng nhập.");
                    txtPassword.requestFocusInWindow();return;
                }
                try{new MainFrame().setVisible(true);dispose();}
                catch(RuntimeException ex){util.Session.end(util.Session.get());lblMessage.setText("Không mở được trang chính.");ex.printStackTrace();}
            }
        }.execute();
    }

    // ================= VẼ ICON CON MẮT =================

    private static class EyeIcon implements Icon {

        private final boolean crossed;
        private final Color color;

        public EyeIcon(boolean crossed, Color color) {

            this.crossed = crossed;
            this.color = color;
        }

        @Override
        public int getIconWidth() {

            return 22;
        }

        @Override
        public int getIconHeight() {

            return 22;
        }

        @Override
        public void paintIcon(
                Component c, Graphics g, int x, int y) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.translate(x, y);

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(color);

            g2.setStroke(new BasicStroke(
                    1.8f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            // Vẽ viền mắt
            Path2D eye = new Path2D.Double();

            eye.moveTo(1, 11);

            eye.curveTo(6, 3, 16, 3, 21, 11);

            eye.curveTo(16, 19, 6, 19, 1, 11);

            eye.closePath();

            g2.draw(eye);

            // Vẽ con ngươi
            g2.drawOval(8, 8, 6, 6);

            // Vẽ đường gạch chéo
            if (crossed) {

                g2.setStroke(new BasicStroke(
                        2.2f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND
                ));

                g2.drawLine(3, 3, 19, 19);
            }

            g2.dispose();
        }
    }
}