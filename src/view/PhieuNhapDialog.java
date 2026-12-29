package view;

import static view.QuanLyNhapHangPanel.*;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.text.*;
import model.PhieuNhap.*;
import util.Session;

@SuppressWarnings("serial")
public class PhieuNhapDialog extends RoundedPanel {
  private final QuanLyNhapHangPanel cha;
  private final Session session = Session.get();
  private final List<Muc> products;
  private final JComboBox<Muc> ncc, nv, sp = new JComboBox<>();
  private final JTextField sl = new JTextField(),
      gia = new JTextField(),
      ma = new JTextField(),
      nsx = new JTextField(),
      hsd = new JTextField(),
      note = new JTextField(),
      timSp = new JTextField();
  private final ArrayList<Lo> ds = new ArrayList<>();
  private final JTable bang;
  private final JLabel tong = label("0 đ", 24, true, GREEN),
      count = label("0 lô", 13, false, MUTED),
      error = label(" ", 13, false, RED),
      editorTitle = label("Thêm lô hàng", 19, true, INK),
      rowTotal = label("0 đ", 15, true, GREEN);
  private final JButton them = button("+ Thêm lô", GREEN, WHITE),
      clear = button("Xóa nhập", WHITE, INK),
      sua = button("Sửa lô", MINT, GREEN),
      xoa = button("Xóa lô", WHITE, RED),
      luu = button("Xác nhận nhập hàng", GREEN, WHITE),
      huy = button("Hủy phiếu", WHITE, INK);
  private boolean dangLuu, changingEditor;
  private int editing = -1;
  private JDialog dialog;

  static JTable bangLo() {
    JTable t =
        bang(
            "Thực phẩm / đơn vị",
            "Số lượng",
            "Giá nhập",
            "Mã lô NSX",
            "Ngày SX",
            "Hạn dùng",
            "Thành tiền");
    int[] size = {220, 86, 115, 105, 100, 112, 145};
    for (int i = 0; i < size.length; i++)
      t.getColumnModel().getColumn(i).setPreferredWidth(size[i]);
    return t;
  }

  static void themDong(JTable t, Lo x) {
    ((DefaultTableModel) t.getModel())
        .addRow(
            new Object[] {
              x.sanPham().ten(),
              x.soLuong().stripTrailingZeros().toPlainString(),
              tien(x.gia()),
              value(x.maLo()),
              x.sanXuat() == null ? "—" : NGAY.format(x.sanXuat()),
              x.han() == null ? "—" : NGAY.format(x.han()),
              tien(x.thanhTien())
            });
  }

  public PhieuNhapDialog(QuanLyNhapHangPanel parent, DuLieu d) {
    super(24);
    cha = parent;
    products = List.copyOf(d.sanPham());
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được lập phiếu nhập.");
    ncc = new JComboBox<>(d.nhaCungCap().toArray(new Muc[0]));
    nv = new JComboBox<>(d.nhanVien().toArray(new Muc[0]));
    ncc.setSelectedIndex(-1);
    nv.setSelectedIndex(-1);
    for (int i = 0; i < nv.getItemCount(); i++)
      if (nv.getItemAt(i).ma() == Session.user().nv()) nv.setSelectedIndex(i);
    renderMuc(ncc, "Chọn nhà cung cấp", false);
    renderMuc(nv, "Chọn nhân viên", false);
    renderMuc(sp, "Chọn thực phẩm", true);
    bang = bang("Thực phẩm / đơn vị", "Số lượng", "Giá nhập", "Hạn dùng", "Thành tiền");
    bang.setRowHeight(48);
    int[] widths = {220, 82, 114, 110, 135};
    for (int i = 0; i < widths.length; i++)
      bang.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    setBackground(WHITE);
    setBorder(new EmptyBorder(15, 24, 15, 24));
    setLayout(new BorderLayout(0, 10));
    setPreferredSize(new Dimension(1250, 760));
    JPanel upper = transparent(new BorderLayout(0, 8));
    JPanel top = transparent(new BorderLayout(8, 0));
    JPanel words = transparent(new BorderLayout(0, 4));
    words.add(label("Tạo phiếu nhập", 25, true, INK), BorderLayout.NORTH);
    words.add(
        label("Mã phiếu tự động khi lưu · Ngày nhập được ghi khi xác nhận", 13, false, MUTED));
    top.add(words);
    upper.add(top, BorderLayout.NORTH);
    JPanel meta = card(12, BG, new GridLayout(1, 3, 14, 0), 9);
    meta.add(input("Nhà cung cấp *", ncc));
    meta.add(input("Người lập phiếu *", nv));
    meta.add(input("Ghi chú", note));
    note.putClientProperty("JTextField.placeholderText", "Không bắt buộc");
    upper.add(meta);
    add(upper, BorderLayout.NORTH);
    JPanel main = transparent(new BorderLayout(16, 0));
    main.add(editor(), BorderLayout.WEST);
    main.add(draft());
    add(main);
    add(footer(), BorderLayout.SOUTH);
    restrict(
        sl, s -> s.matches("[0-9]{0,9}([.,][0-9]{0,3})?"), "Số lượng chỉ nhận số, tối đa 3 số lẻ.");
    restrict(
        gia,
        s -> s.matches("[0-9]{0,16}([.,][0-9]{0,2})?"),
        "Giá nhập chỉ nhận số, tối đa 2 số lẻ.");
    for (JTextField f : new JTextField[] {nsx, hsd})
      restrict(f, s -> s.matches("[0-9/]{0,10}"), "Ngày nhập theo dd/MM/yyyy.");
    timSp.getDocument().addDocumentListener(listener(() -> filterProducts(0)));
    sl.getDocument().addDocumentListener(listener(this::estimate));
    gia.getDocument().addDocumentListener(listener(this::estimate));
    them.addActionListener(e -> themLo());
    clear.addActionListener(e -> clearEditor());
    sua.addActionListener(e -> editLo());
    xoa.addActionListener(e -> removeLo());
    luu.addActionListener(e -> xacNhan());
    huy.addActionListener(e -> cancel());
    bang.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) updateButtons();
            });
    bang.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && bang.rowAtPoint(e.getPoint()) >= 0) editLo();
          }
        });
    filterProducts(0);
    renderRows(-1);
    estimate();
  }

  private DocumentListener listener(Runnable r) {
    return new DocumentListener() {
      public void insertUpdate(DocumentEvent e) {
        r.run();
      }

      public void removeUpdate(DocumentEvent e) {
        r.run();
      }

      public void changedUpdate(DocumentEvent e) {
        r.run();
      }
    };
  }

  private JPanel input(String title, JComponent input) {
    input.setPreferredSize(new Dimension(100, 32));
    input.setFont(font(14, false));
    JPanel p = transparent(new BorderLayout(0, 3));
    p.add(label(title, 13, true, INK), BorderLayout.NORTH);
    p.add(input);
    return p;
  }

  private JPanel editor() {
    JPanel p = card(12, new Color(0xf6f9f7), new BorderLayout(0, 7), 10);
    p.setPreferredSize(new Dimension(385, 0));
    p.add(editorTitle, BorderLayout.NORTH);
    JPanel fields = transparent(new GridBagLayout());
    GridBagConstraints g = new GridBagConstraints();
    g.gridx = 0;
    g.gridy = 0;
    g.weightx = 1;
    g.fill = GridBagConstraints.HORIZONTAL;
    g.anchor = GridBagConstraints.NORTHWEST;
    g.insets = new Insets(0, 0, 3, 0);
    timSp.putClientProperty("JTextField.placeholderText", "Tìm mã hoặc tên thực phẩm…");
    timSp.putClientProperty("JTextField.showClearButton", true);
    timSp.setPreferredSize(new Dimension(150, 32));
    fields.add(timSp, g);
    g.gridy++;
    fields.add(input("Thực phẩm *", sp), g);
    sl.putClientProperty("JTextField.placeholderText", "VD: 12,5");
    gia.putClientProperty("JTextField.placeholderText", "VD: 15000");
    JPanel qty = transparent(new GridLayout(1, 2, 9, 0));
    qty.add(input("Số lượng *", sl));
    qty.add(input("Giá nhập (đ) *", gia));
    g.gridy++;
    fields.add(qty, g);
    ma.putClientProperty("JTextField.placeholderText", "Không bắt buộc");
    g.gridy++;
    fields.add(input("Mã lô của nhà sản xuất", ma), g);
    nsx.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
    hsd.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
    JPanel days = transparent(new GridLayout(1, 2, 9, 0));
    days.add(input("Ngày sản xuất", nsx));
    days.add(input("Hạn sử dụng *", hsd));
    g.gridy++;
    fields.add(days, g);
    JPanel estimate = transparent(new BorderLayout(6, 0));
    estimate.add(label("Thành tiền lô", 13, false, MUTED));
    estimate.add(rowTotal, BorderLayout.EAST);
    g.gridy++;
    fields.add(estimate, g);
    g.gridy++;
    g.weighty = 1;
    fields.add(Box.createVerticalGlue(), g);
    JScrollPane sc = new JScrollPane(fields);
    sc.setBorder(null);
    sc.setOpaque(false);
    sc.getViewport().setOpaque(false);
    sc.getVerticalScrollBar().setUnitIncrement(16);
    p.add(sc);
    JPanel buttons = transparent(new BorderLayout(8, 0));
    clear.setPreferredSize(new Dimension(115, 40));
    them.setPreferredSize(new Dimension(160, 40));
    buttons.add(clear, BorderLayout.WEST);
    buttons.add(them);
    p.add(buttons, BorderLayout.SOUTH);
    return p;
  }

  private JPanel draft() {
    JPanel p = card(12, WHITE, new BorderLayout(0, 10), 12);
    p.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE), new EmptyBorder(12, 12, 12, 12)));
    JPanel header = transparent(new BorderLayout(8, 0));
    header.add(label("Danh sách lô nhập", 19, true, INK));
    header.add(count, BorderLayout.EAST);
    p.add(header, BorderLayout.NORTH);
    // Mã lô và ngày SX vẫn giữ trong bản nháp; di chuột hoặc Sửa lô để xem/sửa.
    DefaultTableCellRenderer base =
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            putClientProperty("html.disable", true);
            setForeground(c == 0 || c == 4 ? GREEN : INK);
            setBackground(sel ? MINT : WHITE);
            setFont(font(13, c == 0 || c == 4));
            setHorizontalAlignment(c == 4 ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 8, 0, 8)));
            if (r >= 0 && r < ds.size()) {
              Lo x = ds.get(r);
              setToolTipText(
                  x.sanPham().ten()
                      + " · Mã lô: "
                      + value(x.maLo())
                      + " · NSX: "
                      + (x.sanXuat() == null ? "—" : NGAY.format(x.sanXuat()))
                      + " · HSD: "
                      + NGAY.format(x.han()));
            }
            return this;
          }
        };
    bang.setDefaultRenderer(Object.class, base);
    p.add(tableScroll(bang));
    JPanel actions = transparent(new BorderLayout());
    JLabel hint = label("Nhấp đúp hoặc chọn Sửa lô để chỉnh thông tin.", 12, false, MUTED);
    actions.add(hint);
    JPanel buttons = transparent(new FlowLayout(FlowLayout.RIGHT, 7, 0));
    sua.setPreferredSize(new Dimension(85, 35));
    xoa.setPreferredSize(new Dimension(85, 35));
    buttons.add(sua);
    buttons.add(xoa);
    actions.add(buttons, BorderLayout.EAST);
    p.add(actions, BorderLayout.SOUTH);
    return p;
  }

  private JPanel footer() {
    JPanel p = transparent(new BorderLayout(0, 5));
    p.add(error, BorderLayout.NORTH);
    JPanel foot = transparent(new BorderLayout(10, 0));
    foot.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(8, 0, 0, 0)));
    JPanel money = transparent(new BorderLayout(0, 2));
    money.add(label("Tổng giá trị nhập", 13, false, MUTED), BorderLayout.NORTH);
    money.add(tong);
    foot.add(money, BorderLayout.WEST);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    huy.setPreferredSize(new Dimension(120, 45));
    luu.setPreferredSize(new Dimension(200, 45));
    actions.add(huy);
    actions.add(luu);
    foot.add(actions, BorderLayout.EAST);
    p.add(foot);
    return p;
  }

  private void filterProducts(int selected) {
    if (changingEditor) return;
    String q = norm(timSp.getText());
    sp.removeAllItems();
    int pick = -1;
    for (Muc s : products)
      if (norm(String.format("SP%03d", s.ma()) + " " + s.ten()).contains(q)) {
        sp.addItem(s);
        if (s.ma() == selected) pick = sp.getItemCount() - 1;
      }
    sp.setSelectedIndex(pick);
  }

  private void restrict(JTextField f, Predicate<String> accepts, String msg) {
    ((AbstractDocument) f.getDocument())
        .setDocumentFilter(
            new DocumentFilter() {
              @Override
              public void insertString(FilterBypass b, int off, String s, AttributeSet a)
                  throws BadLocationException {
                replace(b, off, 0, s, a);
              }

              @Override
              public void replace(FilterBypass b, int off, int len, String s, AttributeSet a)
                  throws BadLocationException {
                String before = b.getDocument().getText(0, b.getDocument().getLength());
                String next =
                    before.substring(0, off) + (s == null ? "" : s) + before.substring(off + len);
                if (accepts.test(next)) {
                  b.replace(off, len, s, a);
                  clearError();
                } else showError(msg, f);
              }
            });
  }

  private void clearError() {
    error.setText(" ");
    error.setToolTipText(null);
    error.setForeground(RED);
    for (JComponent c : new JComponent[] {ncc, nv, sp, sl, gia, ma, nsx, hsd, note})
      c.putClientProperty("JComponent.outline", null);
  }

  private void showError(String text, JComponent c) {
    error.setForeground(RED);
    error.setText(text == null ? "Không thể thực hiện thao tác." : text);
    error.setToolTipText(error.getText());
    if (c != null) {
      c.putClientProperty("JComponent.outline", "error");
      c.requestFocusInWindow();
    }
  }

  private BigDecimal number(JTextField f, int intDigits, int fraction) {
    String s = f.getText().strip().replace(',', '.');
    if (!s.matches("[0-9]{1," + intDigits + "}([.][0-9]{1," + fraction + "})?"))
      throw new NumberFormatException();
    return new BigDecimal(s);
  }

  private void estimate() {
    try {
      rowTotal.setText(
          tien(
              number(sl, 9, 3)
                  .multiply(number(gia, 16, 2))
                  .setScale(2, java.math.RoundingMode.HALF_UP)));
    } catch (NumberFormatException e) {
      rowTotal.setText("0 đ");
    }
    rowTotal.setToolTipText(rowTotal.getText());
  }

  private Lo validated() {
    clearError();
    Muc s = (Muc) sp.getSelectedItem();
    if (s == null) {
      showError("Chọn thực phẩm.", sp);
      return null;
    }
    BigDecimal qty, price;
    try {
      qty = number(sl, 9, 3);
      if (qty.signum() <= 0) throw new NumberFormatException();
    } catch (NumberFormatException e) {
      showError("Số lượng phải dương, tối đa 9 số nguyên và 3 số lẻ.", sl);
      return null;
    }
    try {
      price = number(gia, 16, 2);
    } catch (NumberFormatException e) {
      showError("Giá nhập từ 0 trở lên, tối đa 16 số nguyên và 2 số lẻ.", gia);
      return null;
    }
    LocalDate production, expiration;
    try {
      production = ngay(nsx);
    } catch (DateTimeException e) {
      showError("Ngày sản xuất không hợp lệ.", nsx);
      return null;
    }
    try {
      expiration = ngay(hsd);
    } catch (DateTimeException e) {
      showError("Hạn sử dụng không hợp lệ.", hsd);
      return null;
    }
    if (production != null && production.isAfter(LocalDate.now())) {
      showError("Ngày sản xuất không được ở tương lai.", nsx);
      return null;
    }
    if (expiration == null || expiration.isBefore(LocalDate.now())) {
      showError("Hạn sử dụng phải từ ngày hôm nay trở đi.", hsd);
      return null;
    }
    if (ma.getText().strip().length() > 60) {
      showError("Mã lô tối đa 60 ký tự.", ma);
      return null;
    }
    Lo x = new Lo(s, qty, price, ma.getText().strip(), production, expiration);
    try {
      cha.service.kiemTra(x);
      return x;
    } catch (IllegalArgumentException e) {
      showError(e.getMessage(), null);
      return null;
    }
  }

  private void themLo() {
    if (dangLuu) return;
    Lo x = validated();
    if (x == null) return;
    int selected;
    if (editing >= 0 && editing < ds.size()) {
      ds.set(editing, x);
      selected = editing;
    } else {
      ds.add(x);
      selected = ds.size() - 1;
    }
    clearEditor();
    renderRows(selected);
  }

  private void clearEditor() {
    if (dangLuu) return;
    editing = -1;
    changingEditor = true;
    timSp.setText("");
    changingEditor = false;
    filterProducts(0);
    for (JTextField f : new JTextField[] {sl, gia, ma, nsx, hsd}) f.setText("");
    editorTitle.setText("Thêm lô hàng");
    them.setText("+ Thêm lô");
    clearError();
    estimate();
    updateButtons();
  }

  private void editLo() {
    int i = bang.getSelectedRow();
    if (dangLuu || i < 0 || i >= ds.size()) return;
    if (editing == i) return;
    if (pending()) {
      showError("Hãy thêm hoặc xóa nội dung đang nhập trước khi sửa lô khác.", null);
      return;
    }
    Lo x = ds.get(i);
    editing = i;
    changingEditor = true;
    timSp.setText("");
    changingEditor = false;
    filterProducts(x.sanPham().ma());
    sl.setText(x.soLuong().stripTrailingZeros().toPlainString());
    gia.setText(x.gia().stripTrailingZeros().toPlainString());
    ma.setText(x.maLo());
    nsx.setText(x.sanXuat() == null ? "" : NGAY.format(x.sanXuat()));
    hsd.setText(NGAY.format(x.han()));
    editorTitle.setText("Sửa lô " + (i + 1));
    them.setText("Lưu lô");
    clearError();
    estimate();
    updateButtons();
  }

  private void removeLo() {
    int i = bang.getSelectedRow();
    if (dangLuu || i < 0 || i >= ds.size()) return;
    if (editing == i) clearEditor();
    else if (editing > i) {
      editing--;
      editorTitle.setText("Sửa lô " + (editing + 1));
    }
    ds.remove(i);
    renderRows(Math.min(i, ds.size() - 1));
  }

  private void renderRows(int selected) {
    DefaultTableModel m = (DefaultTableModel) bang.getModel();
    m.setRowCount(0);
    BigDecimal t = BigDecimal.ZERO;
    for (Lo x : ds) {
      t = t.add(x.thanhTien());
      m.addRow(
          new Object[] {
            x.sanPham().ten(),
            x.soLuong().stripTrailingZeros().toPlainString(),
            tien(x.gia()),
            NGAY.format(x.han()),
            tien(x.thanhTien())
          });
    }
    count.setText(ds.size() + " lô");
    tong.setText(tien(t));
    tong.setToolTipText(tong.getText());
    if (selected >= 0 && selected < ds.size()) {
      bang.setRowSelectionInterval(selected, selected);
      bang.scrollRectToVisible(bang.getCellRect(selected, 0, true));
    }
    updateButtons();
  }

  private boolean pending() {
    return editing >= 0
        || sp.getSelectedIndex() >= 0
        || !(sl.getText() + gia.getText() + ma.getText() + nsx.getText() + hsd.getText()).isBlank();
  }

  private void updateButtons() {
    boolean active = !dangLuu;
    int i = bang.getSelectedRow();
    sua.setEnabled(active && i >= 0);
    xoa.setEnabled(active && i >= 0);
    luu.setEnabled(active && !ds.isEmpty());
  }

  private boolean validateReceipt() {
    clearError();
    if (ncc.getSelectedItem() == null) {
      showError("Chọn nhà cung cấp.", ncc);
      return false;
    }
    if (nv.getSelectedItem() == null) {
      showError("Chọn người lập phiếu.", nv);
      return false;
    }
    if (note.getText().strip().length() > 255) {
      showError("Ghi chú tối đa 255 ký tự.", note);
      return false;
    }
    if (ds.isEmpty()) {
      showError("Thêm ít nhất một lô vào phiếu.", null);
      return false;
    }
    if (pending()) {
      showError("Còn lô đang nhập hoặc sửa. Lưu lô hoặc xóa nội dung đang nhập trước.", null);
      return false;
    }
    return true;
  }

  private void xacNhan() {
    if (dangLuu || !Session.active(session) || !validateReceipt()) return;
    if (ThongBaoDialog.showConfirmDialog(
            this,
            "Nhập "
                + ds.size()
                + " lô từ "
                + ((Muc) ncc.getSelectedItem()).ten()
                + " với tổng tiền "
                + tong.getText()
                + "?",
            "Xác nhận nhập kho",
            JOptionPane.YES_NO_OPTION)
        != JOptionPane.YES_OPTION) return;
    saveReceipt();
  }

  private void setBusy(boolean on) {
    dangLuu = on;
    for (JComponent c :
        new JComponent[] {ncc, nv, note, timSp, sp, sl, gia, ma, nsx, hsd, them, clear, huy, bang})
      c.setEnabled(!on);
    if (on) {
      error.setForeground(MUTED);
      error.setText("Đang lưu phiếu nhập…");
    } else error.setForeground(RED);
    updateButtons();
  }

  private void saveReceipt() {
    if (dangLuu || !Session.active(session) || !validateReceipt()) return;
    Muc supplier = (Muc) ncc.getSelectedItem(), employee = (Muc) nv.getSelectedItem();
    String notes = note.getText().strip();
    List<Lo> copy = List.copyOf(ds);
    setBusy(true);
    new SwingWorker<Integer, Void>() {
      protected Integer doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        return cha.service.luu(supplier, employee, notes, copy);
      }

      protected void done() {
        try {
          int id = get();
          if (dialog != null) dialog.dispose();
          cha.afterSaved(id);
        } catch (Exception e) {
          setBusy(false);
          Throwable x = e.getCause() == null ? e : e.getCause();
          showError(x.getMessage(), null);
        }
      }
    }.execute();
  }

  private void cancel() {
    if (dangLuu) return;
    if (ds.isEmpty() && !pending() && note.getText().isBlank()
        || ThongBaoDialog.showConfirmDialog(
                this, "Bỏ phiếu nhập chưa lưu?", "Xác nhận", JOptionPane.YES_NO_OPTION)
            == JOptionPane.YES_OPTION) {
      if (dialog != null) dialog.dispose();
    }
  }

  public void mo() {
    dialog = makeDialog(cha, "Tạo phiếu nhập", this);
    dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    dialog.addWindowListener(
        new WindowAdapter() {
          public void windowClosing(WindowEvent e) {
            cancel();
          }
        });
    dialog
        .getRootPane()
        .registerKeyboardAction(
            e -> cancel(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    showModal(cha, dialog);
  }
}
