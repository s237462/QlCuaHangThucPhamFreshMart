package view;

import static view.BanHangPanel.*;

import model.BanHang;
import model.BanHang.*;
import model.GioHang;

import service.BanHangService;
import service.CaiDatService;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import javax.swing.*;
import javax.swing.event.*;

@SuppressWarnings("serial")
public class KiemTraHoaDonDialog extends JDialog {
    private final BanHangService service;
    private final Map<Integer, BigDecimal> gio;
    private final List<Dong> ds;
    private final Nguoi kh;
    private final BigDecimal tong;
    private final int doi;
    private final model.CaiDat cauHinh;
    private final Form form;
    boolean daLuu, canTai;
    private boolean ban;

    KiemTraHoaDonDialog(
            BanHangPanel cha,
            BanHangService service,
            DuLieu data,
            Map<Integer, BigDecimal> gio,
            Nguoi kh,
            int doi,
            model.CaiDat cauHinh) {
        super(
                SwingUtilities.getWindowAncestor(cha),
                "FreshMart • Kiểm tra hóa đơn",
                ModalityType.APPLICATION_MODAL);
        this.cauHinh = cauHinh;
        this.doi = doi;
        this.service = service;
        this.gio = gio;
        this.kh = kh;
        ds = GioHang.tinh(data.sp(), gio);
        tong = BanHang.tong(ds, false).subtract(cauHinh.giam(doi));
        form = new Form(data, ds, kh, doi, cauHinh);
        form.huy.addActionListener(
                e -> {
                    if (!ban) dispose();
                });
        form.ok.addActionListener(e -> luu());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(
                new WindowAdapter() {
                    public void windowClosing(WindowEvent e) {
                        if (!ban) dispose();
                    }
                });
        JScrollPane sc = cuon(form);
        setContentPane(sc);
        getRootPane()
                .registerKeyboardAction(
                        e -> {
                            if (!ban) dispose();
                        },
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        Rectangle screen =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(
                Math.min(screen.width - 24, getWidth() + 8),
                Math.min(screen.height - 24, getHeight() + 6));
        setLocationRelativeTo(cha);
    }

    static class Form extends JPanel {
        final JComboBox<Nguoi> nv;
        final JComboBox<String> cach = new JComboBox<>(new String[] {"Tiền mặt", "Chuyển khoản"});
        final JTextField nhan = new JTextField();
        final JCheckBox ck = new JCheckBox("Đã nhận đủ tiền vào tài khoản");
        final JButton ok = nut("Xác nhận đã thu tiền", XANH, Color.WHITE),
                huy = nut("Quay lại", NEN, CHU);
        final JLabel thua = chu("", 14, XANH);
        final JPanel nhanh = hop(new GridLayout(1, 3, 6, 0), 0);
        final BigDecimal tong;
        final CardLayout cards = new CardLayout();
        final JPanel field = hop(cards, 0);
        boolean khoa;

        final int doi;
        final boolean thanhVien;
        final model.CaiDat cauHinh;

        Form(DuLieu data, List<Dong> ds, Nguoi kh, int doi) {
            this(data, ds, kh, doi, CaiDatService.hienTai());
        }

        Form(DuLieu data, List<Dong> ds, Nguoi kh, int doi, model.CaiDat cauHinh) {
            super(new BorderLayout(0, 14));
            tong = BanHang.tong(ds, false).subtract(cauHinh.giam(doi));
            this.cauHinh = cauHinh;
            this.doi = doi;
            thanhVien = kh.id() != 0 && cauHinh.batDiem();
            nv = new JComboBox<>(data.nv().toArray(new Nguoi[0]));
            nguoi(nv, "Chọn thu ngân");
            nv.setSelectedIndex(nv.getItemCount() == 1 ? 0 : -1);
            nv.setEnabled(false);
            setBackground(NEN);
            JPanel header = hop(new BorderLayout(12, 0), 18);
            header.setBackground(new Color(0x075642));
            JPanel title = hop(new BorderLayout(0, 4), 0);
            title.setOpaque(false);
            title.add(
                    chu("FRESHMART    /    BÁN HÀNG", 12, new Color(0xbcefd8)), BorderLayout.NORTH);
            title.add(chu("Kiểm tra hóa đơn", 22, Color.WHITE));
            header.add(title);
            JLabel customer = chu(ten(kh), 15, Color.WHITE);
            customer.setToolTipText(ten(kh));
            customer.setHorizontalAlignment(SwingConstants.RIGHT);
            JPanel right = hop(new BorderLayout(0, 5), 0);
            right.setOpaque(false);
            right.setPreferredSize(new Dimension(320, 48));
            JLabel label = chu("Khách hàng", 12, MINT);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            right.add(label, BorderLayout.NORTH);
            right.add(customer);
            header.add(right, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);

            JPanel main = hop(new BorderLayout(14, 0), 0);
            main.setOpaque(false);
            main.setBorder(BorderFactory.createEmptyBorder(0, 14, 14, 14));
            main.add(donHang(data, ds));
            main.add(thanhToan(), BorderLayout.EAST);
            add(main);
            capNhat();
        }

        JPanel donHang(DuLieu data, List<Dong> ds) {
            JPanel p = hop(new BorderLayout(0, 12), 16);
            int count = (int) ds.stream().map(Dong::sp).distinct().count();
            p.add(
                    cap(
                            chu("Chi tiết đơn hàng", 17, CHU),
                            chu(count + " mặt hàng  •  " + ds.size() + " lô", 13, MO)),
                    BorderLayout.NORTH);
            JPanel list = hop(new GridLayout(0, 1, 0, 0), 0);
            for (Dong d : ds) {
                JPanel row = hop(new BorderLayout(10, 0), 0);
                row.setBorder(
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xe2ece7)),
                                BorderFactory.createEmptyBorder(10, 0, 10, 0)));
                var image = data.anh().get(d.sp());
                JLabel icon = chu("SP", 14, XANH);
                icon.setHorizontalAlignment(SwingConstants.CENTER);
                icon.setPreferredSize(new Dimension(54, 54));
                if (image != null) {
                    double k = 52.0 / Math.max(image.getWidth(), image.getHeight());
                    icon.setText("");
                    icon.setIcon(
                            new ImageIcon(
                                    image.getScaledInstance(
                                            Math.max(1, (int) (image.getWidth() * k)),
                                            Math.max(1, (int) (image.getHeight() * k)),
                                            Image.SCALE_SMOOTH)));
                } else {
                    icon.setOpaque(true);
                    icon.setBackground(MINT);
                }
                row.add(icon, BorderLayout.WEST);
                JPanel text = hop(new GridLayout(3, 1, 0, 4), 0);
                JLabel name = chu(d.ten(), 15, CHU);
                name.setToolTipText(d.ten());
                text.add(cap(name, chu(tien(d.tien()), 15, CHU)));
                String sale = d.giam().signum() > 0 ? "Giảm " + so(d.giam()) + "%" : "";
                text.add(
                        cap(
                                chu(so(d.sl()) + " " + d.dv() + "  ×  " + tien(d.gia()), 13, CHU),
                                chu(sale, 13, CAM)));
                text.add(
                        chu(
                                String.format("LH%03d", d.lo())
                                        + "    •    HSD "
                                        + d.han().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                12,
                                MO));
                row.add(text);
                list.add(row);
            }
            JPanel box = hop(new BorderLayout(), 0);
            box.add(list, BorderLayout.NORTH);
            JScrollPane scroll = cuon(box);
            scroll.setPreferredSize(new Dimension(407, 244));
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            p.add(scroll);
            BigDecimal goc = BanHang.tong(ds, true), giam = goc.subtract(BanHang.tong(ds, false));
            JPanel sum = hop(new BorderLayout(0, 12), 0);
            JPanel lines = hop(new GridLayout(0, 1, 0, 8), 0);
            lines.add(cap(chu("Tạm tính", 14, MO), chu(tien(goc), 14, CHU)));
            lines.add(
                    cap(
                            chu("Giảm giá sản phẩm", 14, MO),
                            chu((giam.signum() > 0 ? "− " : "") + tien(giam), 14, XANH)));
            if (thanhVien)
                lines.add(
                        cap(
                                chu("Đổi " + doi + " điểm", 14, MO),
                                chu(
                                        "− "
                                                + tien(cauHinh.giam(doi))
                                                + "   •   Tích +"
                                                + cauHinh.tich(tong),
                                        14,
                                        XANH)));
            sum.add(lines, BorderLayout.NORTH);
            JPanel total = hop(new BorderLayout(), 13);
            total.setBackground(MINT);
            total.add(chu("Khách cần trả", 15, CHU));
            total.add(chu(tien(tong), 23, XANH), BorderLayout.EAST);
            sum.add(total);
            p.add(sum, BorderLayout.SOUTH);
            return p;
        }

        JPanel thanhToan() {
            JPanel p = hop(new BorderLayout(0, 13), 16);
            JPanel inputs = hop(new GridLayout(2, 1, 0, 12), 0);
            inputs.add(o("Thu ngân", nv));
            inputs.add(o("Phương thức thanh toán", cach));
            p.add(inputs, BorderLayout.NORTH);
            JPanel cash = hop(new BorderLayout(0, 8), 0);
            nhan.setHorizontalAlignment(JTextField.RIGHT);
            nhan.setFont(nhan.getFont().deriveFont(Font.BOLD, 17f));
            nhan.putClientProperty("JTextField.placeholderText", "Ví dụ 20000");
            cash.add(o("Tiền khách đưa (đ)", nhan), BorderLayout.NORTH);
            // Gợi ý hai mệnh giá lớn hơn hoặc bằng số cần thu.
            nhanh.add(goiY("Vừa đủ", tong));
            int n = 0;
            for (int x : new int[] {10000, 20000, 50000, 100000, 200000, 500000}) {
                BigDecimal v = BigDecimal.valueOf(x);
                if (v.compareTo(tong) > 0 && n < 2) {
                    nhanh.add(goiY(so(v), v));
                    n++;
                }
            }
            while (n < 2) {
                BigDecimal buoc = BigDecimal.valueOf(100000);
                BigDecimal v =
                        tong.divideToIntegralValue(buoc)
                                .add(BigDecimal.valueOf(n + 1))
                                .multiply(buoc);
                nhanh.add(goiY(so(v), v));
                n++;
            }
            cash.add(nhanh, BorderLayout.SOUTH);
            JPanel bank = hop(new GridLayout(3, 1), 0);
            bank.add(chu("Kiểm tra giao dịch trên ứng dụng", 13, MO));
            bank.add(chu("ngân hàng trước khi xác nhận.", 13, MO));
            ck.setOpaque(false);
            bank.add(ck);
            field.add(cash, "tm");
            field.add(bank, "ck");
            JPanel mid = hop(new BorderLayout(0, 10), 0);
            mid.add(field, BorderLayout.NORTH);
            mid.add(thua);
            p.add(mid);
            JPanel actions = hop(new GridLayout(2, 1, 0, 6), 0);
            ok.setPreferredSize(new Dimension(250, 40));
            actions.add(ok);
            actions.add(huy);
            p.add(actions, BorderLayout.SOUTH);
            cach.addActionListener(
                    e -> {
                        cards.show(field, cach.getSelectedIndex() == 0 ? "tm" : "ck");
                        ck.setSelected(false);
                        capNhat();
                    });
            nv.addActionListener(e -> capNhat());
            ck.addActionListener(e -> capNhat());
            nhan.getDocument()
                    .addDocumentListener(
                            new DocumentListener() {
                                public void insertUpdate(DocumentEvent e) {
                                    capNhat();
                                }

                                public void removeUpdate(DocumentEvent e) {
                                    capNhat();
                                }

                                public void changedUpdate(DocumentEvent e) {
                                    capNhat();
                                }
                            });
            p.setPreferredSize(new Dimension(334, p.getPreferredSize().height));
            return p;
        }

        JPanel o(String title, JComponent c) {
            JPanel p = hop(new BorderLayout(0, 5), 0);
            p.add(chu(title, 13, MO), BorderLayout.NORTH);
            c.setPreferredSize(new Dimension(245, 37));
            p.add(c);
            return p;
        }

        JButton goiY(String text, BigDecimal v) {
            JButton b = nut(text, NEN, XANH);
            b.setMargin(new Insets(6, 2, 6, 2));
            b.setToolTipText(tien(v));
            b.addActionListener(e -> nhan.setText(v.stripTrailingZeros().toPlainString()));
            return b;
        }

        BigDecimal soTien() {
            if (cach.getSelectedIndex() == 1) return ck.isSelected() ? tong : null;
            String s = nhan.getText().trim().replace(',', '.');
            return s.matches("[0-9]{1,20}([.][0-9]{1,2})?") ? new BigDecimal(s) : null;
        }

        void capNhat() {
            BigDecimal t = soTien();
            boolean du = t != null && t.compareTo(tong) >= 0;
            ok.setEnabled(!khoa && nv.getSelectedIndex() >= 0 && du);
            thua.setForeground(du ? XANH : MO);
            if (cach.getSelectedIndex() == 1)
                thua.setText(du ? "Đã xác nhận thủ công" : "Chờ xác nhận chuyển khoản");
            else if (nhan.getText().isBlank()) thua.setText("Tiền thừa     —");
            else if (t == null) {
                thua.setForeground(DO);
                thua.setText("Nhập số tiền liền nhau, ví dụ 50000.");
            } else if (!du) {
                thua.setForeground(DO);
                thua.setText("Còn thiếu    " + tien(tong.subtract(t)));
            } else thua.setText("Tiền thừa    " + tien(t.subtract(tong)));
        }

        void khoa() {
            khoa = true;
            for (Component c : new Component[] {nv, cach, nhan, ck, ok, huy}) c.setEnabled(false);
            for (Component c : nhanh.getComponents()) c.setEnabled(false);
            thua.setText("Đang lưu hóa đơn…");
        }
    }

    private void luu() {
        if (ban || daLuu || !form.ok.isEnabled()) return;
        Nguoi nguoi = (Nguoi) form.nv.getSelectedItem();
        String pt = (String) form.cach.getSelectedItem();
        BigDecimal t = form.soTien();
        ban = true;
        form.khoa();
        new SwingWorker<HoaDon, Void>() {
            protected HoaDon doInBackground() throws Exception {
                return service.luu(gio, ds, nguoi, kh, pt, t, doi, cauHinh);
            }

            protected void done() {
                HoaDon hd;
                try {
                    hd = get();
                } catch (Exception e) {
                    canTai = true;
                    ban = false;
                    Throwable loi = e.getCause() == null ? e : e.getCause();
                    ThongBaoDialog.showMessageDialog(
                            KiemTraHoaDonDialog.this,
                            loi.getMessage()
                                    + "\nKiểm tra lịch sử trước khi thử lại nếu mất kết nối.",
                            "Chưa xác nhận được hóa đơn",
                            JOptionPane.WARNING_MESSAGE);
                    dispose();
                    return;
                }
                daLuu = true;
                ban = false;
                String ma = String.format("HD%03d", hd.id());
                setTitle("Đã thanh toán • " + ma);
                PhieuIn phieu = new PhieuIn(hd, ds, nguoi, kh, pt, t, doi);
                JPanel p = phieu.manHinh(() -> dispose());
                setContentPane(cuon(p));
                pack();
                Rectangle area =
                        GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                setSize(
                        Math.min(area.width, getWidth() + 26),
                        Math.min(area.height, getHeight() + 14));
                setLocationRelativeTo(getOwner());
                revalidate();
                repaint();
                if (hd.cauHinh() != null && hd.cauHinh().inSauBan())
                    SwingUtilities.invokeLater(() -> phieu.inCaiDat(KiemTraHoaDonDialog.this));
            }
        }.execute();
    }
}
