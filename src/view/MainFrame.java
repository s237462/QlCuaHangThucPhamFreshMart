package view;

import java.awt.*;

import javax.swing.*;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final util.Session session = util.Session.get();
    private boolean checking;
    private final Timer monitor = new Timer(30000, e -> verify());

    private void verify() {
        if (checking || !isShowing() || !util.Session.active(session)) return;
        checking = true;
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                try (var c = config.DBConnection.getConnection()) {
                    dao.TaiKhoanDAO.check(c, session, false);
                }
                return null;
            }

            protected void done() {
                checking = false;
                if (!util.Session.active(session) || !isDisplayable()) return;
                try {
                    get();
                } catch (Exception ex) {
                    finishSession();
                    ThongBaoDialog.showMessageDialog(
                            null,
                            "Không xác minh được phiên. Hãy kiểm tra kết nối và đăng nhập lại.");
                }
            }
        }.execute();
    }

    void finishSession() {
        if (!util.Session.active(session)) return;
        monitor.stop();
        util.Session.end(session);
        dispose();
        new LoginFrame().setVisible(true);
    }

    private Sidebar sidebar;
 private final KhoHangPanel khoTongQuan=new KhoHangPanel();
 private final HanSuDungPanel hanTongQuan=new HanSuDungPanel();
 private void diDen(String page,String filter){
 if(!util.Session.active(session)||!util.PhanQuyen.quanLy())return;
 if(page.equals("Kho hàng"))khoTongQuan.locTuTongQuan(filter);
 if(page.equals("Hạn sử dụng"))hanTongQuan.locTuTongQuan(filter);
 sidebar.moTrang(page);
 }
    private final BanHangPanel banHang = new BanHangPanel();

    private Header header;

    private JPanel contentPanel;

    private CardLayout cardLayout;

    private static final Color BACKGROUND = new Color(243, 246, 249);

    public MainFrame() {

        setTitle("FreshMart - Quản lý cửa hàng thực phẩm");

        setSize(1450, 900);

        setMinimumSize(new Dimension(1050, 650));

        setLocationRelativeTo(null);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        initComponents();

        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    // ================= KHỞI TẠO =================

    private void initComponents() {

        setLayout(new BorderLayout());

        header = new Header();

        cardLayout = new CardLayout();

        contentPanel = new JPanel(cardLayout);

        contentPanel.setBackground(BACKGROUND);

        initPages();

        sidebar = new Sidebar(this::showPage, this::logout);

        JPanel rightPanel = new JPanel(new BorderLayout());

        rightPanel.setBackground(BACKGROUND);

        rightPanel.add(header, BorderLayout.NORTH);

        rightPanel.add(contentPanel, BorderLayout.CENTER);

        add(sidebar, BorderLayout.WEST);

        add(rightPanel, BorderLayout.CENTER);

        showPage(util.PhanQuyen.quanLy() ? "Tổng quan" : "Bán hàng");
        monitor.start();
    }

    // ================= KHỞI TẠO CÁC TRANG =================

    private void initPages() {

        // Trang tổng quan
        if (util.PhanQuyen.quanLy()) contentPanel.add(new DashboardPanel(this::diDen), "Tổng quan");
        // Giao diện bán hàng POS
        contentPanel.add(banHang, "Bán hàng");
        // Quản lý thực phẩm
        contentPanel.add(new SanPhamPanel(), "Quản lý thực phẩm");

        // Quản lý danh mục
        if (util.PhanQuyen.quanLy()) contentPanel.add(new DanhMucPanel(), "Danh mục");

        // Quản lý đơn vị tính
        if (util.PhanQuyen.quanLy()) contentPanel.add(new DonViTinhPanel(), "Đơn vị tính");
        // Quản lý nhà cung cấp
        if (util.PhanQuyen.quanLy()) contentPanel.add(new NhaCungCapPanel(), "Nhà cung cấp");
        // Quản lý nhập hàng
        if (util.PhanQuyen.quanLy()) contentPanel.add(new QuanLyNhapHangPanel(), "Nhập hàng");
        // Quản lý kho hàng
        contentPanel.add(khoTongQuan, "Kho hàng");
        // Quản lý hạn sử dụng
        contentPanel.add(hanTongQuan, "Hạn sử dụng");
        // Quản lý hủy thực phẩm
        if (util.PhanQuyen.quanLy()) contentPanel.add(new HuyThucPhamPanel(), "Hủy thực phẩm");
        // Quản lý hóa đơn
        contentPanel.add(new HoaDonPanel(), "Hóa đơn");

        contentPanel.add(
                new KhachHangPanel(
                        (ma, diem) -> {
                            banHang.chonDoi(ma, diem);
                            sidebar.moBanHang();
                        }),
                "Khách hàng");

        contentPanel.add(new KhuyenMaiPanel(), "Khuyến mãi");
        if (!util.PhanQuyen.quanLy()) return;
        contentPanel.add(new TaiKhoanPanel(), "Tài khoản");
        contentPanel.add(new NhanVienPanel(), "Nhân viên");

        // Các chức năng chưa xây dựng
        contentPanel.add(new ThongKePanel(), "Thống kê");
        contentPanel.add(new TroLyAIPanel(), "Trợ lý AI");
        contentPanel.add(new CaiDatPanel(), "Cài đặt");
    }

    // ================= CHUYỂN TRANG =================

    private void showPage(String pageName) {

        if (!util.Session.active(session) || !util.PhanQuyen.mo(pageName)) return;
        cardLayout.show(contentPanel, pageName);

        header.setTitle(pageName);
        if ("Trợ lý AI".equals(pageName)) {
            for (Component component : contentPanel.getComponents())
                if (component instanceof TroLyAIPanel ai) ai.onOpen();
        }

        contentPanel.revalidate();

        contentPanel.repaint();
    }

    // ================= TRANG TẠM =================

    private JPanel createPlaceholder(String title) {

        JPanel panel = new JPanel(new GridBagLayout());

        panel.setBackground(BACKGROUND);

        JLabel label = new JLabel(title + " - Đang phát triển");

        label.setFont(new Font("Segoe UI", Font.BOLD, 24));

        label.setForeground(new Color(100, 116, 139));

        panel.add(label);

        return panel;
    }

    // ================= ĐĂNG XUẤT =================

    private void logout() {

        int confirm =
                ThongBaoDialog.showConfirmDialog(
                        this,
                        "Bạn có chắc chắn muốn đăng xuất không?",
                        "Xác nhận đăng xuất",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {

            monitor.stop();
            setEnabled(false);
            new SwingWorker<Void, Void>() {
                protected Void doInBackground() throws Exception {
                    new dao.TaiKhoanDAO().logout(session);
                    return null;
                }

                protected void done() {
                    finishSession();
                }
            }.execute();
        }
    }
}
