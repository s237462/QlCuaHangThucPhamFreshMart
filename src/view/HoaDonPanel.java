package view;

import static view.QuanLyNhapHangPanel.*;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import model.BanHang;
import model.BanHang.Dong;
import model.DonDaBan;
import service.HoaDonService;
import util.PhanQuyen;
import util.Session;

@SuppressWarnings("serial")
public class HoaDonPanel extends JPanel {
  static final String[] COT = {
    "Mã HĐ", "Ngày lập", "Khách hàng", "Thu ngân", "Phương thức", "Tổng tiền", "Trạng thái"
  };
  static final String ALL_PT = "Tất cả phương thức", ALL_TT = "Tất cả trạng thái";
  private final Session session = Session.get();
  private final boolean manager = PhanQuyen.quanLy();
  private final HoaDonService service = new HoaDonService();
  private final JTextField tim = new JTextField(), tu = new JTextField(), den = new JTextField();
  private final JComboBox<String> pt = new JComboBox<>(new String[] {ALL_PT}),
      tt = new JComboBox<>(new String[] {ALL_TT, "Đã thanh toán", "Đã hủy"});
  private final JButton tai = button("Tải lại", WHITE, GREEN),
      xuat = button("Xuất Excel", WHITE, GREEN),
      ap = button("Lọc ngày", GREEN, WHITE),
      nay = button("Hôm nay", WHITE, GREEN),
      bo = button("Bỏ lọc", WHITE, INK),
      xem = button("Xem chi tiết", GREEN, WHITE),
      inNhanh = button("Xem bản in / PDF", WHITE, GREEN);
  private final JLabel period = label("Chưa tải dữ liệu", 14, false, MUTED),
      dem = label("—", 24, true, INK),
      paid = label("—", 24, true, GREEN),
      cancelled = label("—", 24, true, RED),
      total = label("—", 24, true, GREEN),
      rowsInfo = label("Chưa tải dữ liệu", 13, false, MUTED),
      tin = label(" ", 13, false, MUTED);
  private final JPanel previewBody = transparent(new BorderLayout(0, 6));
  private DonDaBan previewed;
  private String previewMessage = "";
  private boolean rebuilding;
  private final JTable bang =
      table(
          COT,
          new Class<?>[] {
            String.class,
            LocalDateTime.class,
            String.class,
            String.class,
            String.class,
            BigDecimal.class,
            String.class
          },
          new int[] {76, 146, 142, 142, 123, 118, 129},
          6,
          5);
  private List<DonDaBan> ds = List.of();
  private final List<DonDaBan> loc = new ArrayList<>();
  private boolean busy, changing, loaded;
  private LocalDate loadedFrom, loadedTo;

  public HoaDonPanel() {
    super(new BorderLayout());
    if (!PhanQuyen.mo("Hóa đơn")) throw new SecurityException("Không có quyền xem hóa đơn.");
    setBackground(BG);
    JPanel page = new Page();
    page.setLayout(new BorderLayout(0, 12));
    page.setOpaque(false);
    page.setBorder(new EmptyBorder(18, 20, 12, 20));
    JScrollPane outer = new JScrollPane(page);
    outer.setBorder(null);
    outer.getViewport().setBackground(BG);
    outer.getVerticalScrollBar().setUnitIncrement(24);
    add(outer);

    JPanel top = transparent(new BorderLayout(0, 9));
    JPanel head = transparent(new BorderLayout(12, 0)), title = transparent(new BorderLayout(0, 4));
    title.add(label("Quản lý hóa đơn", 25, true, INK), BorderLayout.NORTH);
    title.add(period);
    head.add(title);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    fixed(tai, 100, 42);
    fixed(xuat, 134, 42);
    actions.add(tai);
    if (manager) actions.add(xuat);
    head.add(actions, BorderLayout.EAST);
    top.add(head, BorderLayout.NORTH);

    // Một dải tổng hợp, phản ánh đúng bộ lọc; nhân viên không xem tổng tiền thực thu.
    JPanel summary = card(12, WHITE, new GridLayout(1, manager ? 4 : 3, 0, 0), 8);
    summary.add(summaryMetric("Hóa đơn", dem, false));
    summary.add(summaryMetric("Đã thanh toán", paid, true));
    summary.add(summaryMetric("Đã hủy", cancelled, true));
    if (manager) summary.add(summaryMetric("Tổng thực thu", total, true));
    top.add(summary, BorderLayout.CENTER);

    JPanel filters = card(12, WHITE, new GridLayout(2, 1, 0, 5), 9);
    JPanel f1 = transparent(new BorderLayout(12, 0));
    tim.putClientProperty("JTextField.placeholderText", "Mã hóa đơn, khách hàng, thu ngân, thực phẩm…");
    tim.putClientProperty("JTextField.showClearButton", true);
    fixed(tim, 180, 34);
    f1.add(field("Tìm kiếm", tim));
    JPanel opts = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    fixed(pt, 184, 34);
    fixed(tt, 168, 34);
    opts.add(field("Phương thức thanh toán", pt));
    opts.add(field("Trạng thái", tt));
    f1.add(opts, BorderLayout.EAST);
    filters.add(f1);
    JPanel f2 = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
    for (JTextField t : List.of(tu, den)) {
      fixed(t, 136, 34);
      t.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
    }
    fixed(ap, 104, 34);
    fixed(nay, 110, 34);
    fixed(bo, 96, 34);
    f2.add(field("Từ ngày", tu));
    f2.add(field("Đến ngày", den));
    f2.add(field(" ", ap));
    f2.add(field(" ", nay));
    f2.add(field(" ", bo));
    filters.add(f2);
    top.add(filters, BorderLayout.SOUTH);
    page.add(top, BorderLayout.NORTH);

    JPanel list = card(12, WHITE, new BorderLayout(0, 10), 12);
    JPanel listHead = transparent(new BorderLayout(8, 0));
    listHead.add(label("Danh sách hóa đơn", 17, true, INK));
    listHead.add(rowsInfo, BorderLayout.EAST);
    list.add(listHead, BorderLayout.NORTH);
    list.add(scroll(bang));
    tin.setBorder(new EmptyBorder(1, 2, 0, 0));
    list.add(tin, BorderLayout.SOUTH);
    JPanel preview = card(12, WHITE, new BorderLayout(0, 7), 12);
    preview.add(label("Xem nhanh hóa đơn", 17, true, INK), BorderLayout.NORTH);
    preview.add(previewBody);
    JPanel previewActions = transparent(new GridLayout(2, 1, 0, 6));
    fixed(xem, 124, 35);
    fixed(inNhanh, 124, 34);
    previewActions.add(xem);
    previewActions.add(inNhanh);
    preview.add(previewActions, BorderLayout.SOUTH);
    page.add(new ResponsiveBody(list, preview));
    setRange(false);
    bang.setAutoCreateRowSorter(true);
    bang.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting() && !rebuilding) buttons();
            });
    bang.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && bang.rowAtPoint(e.getPoint()) >= 0) chiTiet();
          }
        });
    xem.addActionListener(e -> chiTiet());
    inNhanh.addActionListener(e -> {
      DonDaBan d = chosen();
      if (!busy && dateMatches() && Session.active(session)
          && d != null && d.daThu() && !d.ds().isEmpty()) openPrint(this, d);
    });
    tai.addActionListener(e -> tai());
    ap.addActionListener(e -> tai());
    nay.addActionListener(
        e -> {
          setRange(true);
          tai();
        });
    bo.addActionListener(
        e -> {
          changing = true;
          try {
            tim.setText("");
            pt.setSelectedIndex(0);
            tt.setSelectedIndex(0);
            setRange(false);
          } finally {
            changing = false;
          }
          tai();
        });
    tim.getDocument().addDocumentListener(listener(this::hien));
    pt.addActionListener(e -> hien());
    tt.addActionListener(e -> hien());
    for (JTextField t : List.of(tu, den)) {
      t.addActionListener(e -> tai());
      t.getDocument().addDocumentListener(listener(this::datesChanged));
    }
    xuat.addActionListener(e -> excel());
    addHierarchyListener(
        e -> {
          if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) tai();
        });
    buttons();
  }

  private static JPanel summaryMetric(String title, JLabel value, boolean divider) {
    JPanel p = transparent(new BorderLayout(0, 3));
    p.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createMatteBorder(0, divider ? 1 : 0, 0, 0, LINE),
        new EmptyBorder(1, 15, 1, 14)));
    p.add(label(title, 13, false, MUTED), BorderLayout.NORTH);
    p.add(value, BorderLayout.CENTER);
    return p;
  }

  private static JPanel infoLine(String name, String value) {
    JPanel p = transparent(new BorderLayout(8, 0));
    p.add(label(name, 12, false, MUTED), BorderLayout.WEST);
    JLabel v = label(value, 13, true, INK);
    v.setHorizontalAlignment(SwingConstants.RIGHT);
    v.setToolTipText(value);
    p.add(v);
    return p;
  }

  private void updatePreview(DonDaBan d) {
    String empty = !loaded ? (busy ? "Đang tải hóa đơn…" : "Chưa tải được hóa đơn.")
        : !dateMatches() ? "Bấm Lọc ngày để cập nhật."
        : !Session.active(session) ? "Phiên đăng nhập đã kết thúc."
        : loc.isEmpty() ? "Không có hóa đơn phù hợp."
        : "Chọn một hóa đơn trong danh sách.";
    if (d == previewed && (d != null || empty.equals(previewMessage))) return;
    previewed = d;
    previewMessage = empty;
    previewBody.removeAll();
    if (d == null) {
      JPanel emptyBox = transparent(new GridBagLayout());
      JLabel hint = label(empty, 13, false, MUTED);
      hint.setHorizontalAlignment(SwingConstants.CENTER);
      emptyBox.add(hint);
      previewBody.add(emptyBox);
    } else {
      JPanel meta = transparent(new BorderLayout(0, 6));
      JPanel id = transparent(new BorderLayout(4, 3));
      id.add(label(d.ma(), 20, true, INK), BorderLayout.NORTH);
      id.add(label(GIO.format(d.hd().ngay()), 12, false, MUTED));
      JLabel state = label(d.trangThai(), 12, true, d.daThu() ? GREEN : RED);
      JPanel badge = card(9, d.daThu() ? MINT : new Color(0xfbeceb), new GridBagLayout(), 7);
      badge.add(state);
      JPanel badgeWrap = transparent(new GridBagLayout());
      badgeWrap.add(badge);
      id.add(badgeWrap, BorderLayout.EAST);
      meta.add(id, BorderLayout.NORTH);
      JPanel info = card(8, BG, new GridLayout(3, 1, 0, 4), 8);
      info.add(infoLine("Khách hàng", d.kh().ten()));
      info.add(infoLine("Thu ngân", d.nv().ten()));
      info.add(infoLine("Thanh toán", d.pt()));
      meta.add(info);
      previewBody.add(meta, BorderLayout.NORTH);

      JPanel items = transparent(new BorderLayout(0, 6));
      JPanel count = transparent(new BorderLayout(4, 0));
      count.setBorder(new EmptyBorder(3, 0, 0, 0));
      count.add(label("Thực phẩm", 14, true, INK));
      count.add(label(d.ds().size() + " dòng", 12, false, MUTED), BorderLayout.EAST);
      items.add(count, BorderLayout.NORTH);
      JTable small = table(
          new String[] {"Tên / SL", "Thành tiền"},
          new Class<?>[] {String.class, BigDecimal.class},
          new int[] {143, 112}, -1, 1);
      small.setRowHeight(29);
      small.getTableHeader().setPreferredSize(new Dimension(0, 28));
      small.setRowSelectionAllowed(false);
      for (Dong x : d.ds()) {
        model(small).addRow(new Object[] {
            x.ten() + " × " + fmt(x.sl()) + " " + x.dv(), x.tien()});
      }
      JScrollPane itemScroll = scroll(small);
      itemScroll.setMinimumSize(new Dimension(100, 45));
      if (d.ds().isEmpty()) {
        items.add(label("Không có chi tiết sản phẩm.", 12, false, MUTED));
      } else {
        items.add(itemScroll);
      }
      previewBody.add(items);
      JPanel sum = card(8, d.daThu() ? MINT : BG, new BorderLayout(0, 3), 10);
      sum.setBorder(new EmptyBorder(7, 10, 7, 10));
      sum.add(label(d.daThu() ? "Đã thanh toán" : "Giá trị đơn hủy", 12, true, d.daThu() ? GREEN : RED),
          BorderLayout.NORTH);
      JLabel money = label(tien(d.tong()), 21, true, d.daThu() ? GREEN : RED);
      money.setToolTipText(money.getText());
      sum.add(money);
      previewBody.add(sum, BorderLayout.SOUTH);
    }
    previewBody.revalidate();
    previewBody.repaint();
  }

  // Khi cửa sổ hẹp, khung xem nhanh nằm dưới bảng và trang cuộn dọc.
  private static final class ResponsiveBody extends JPanel {
    private final JPanel list, preview;
    private static final int GAP = 12, SIDE = 324;
    ResponsiveBody(JPanel list, JPanel preview) {
      super(null);
      this.list = list;
      this.preview = preview;
      setOpaque(false);
      add(list);
      add(preview);
    }
    static boolean wide(int width) { return width >= 1160; }
    @Override public void doLayout() {
      int w = getWidth(), h = getHeight();
      if (wide(w)) {
        list.setBounds(0, 0, w - GAP - SIDE, h);
        preview.setBounds(w - SIDE, 0, SIDE, h);
      } else {
        int listHeight = Math.max(270, h - 429 - GAP);
        list.setBounds(0, 0, w, listHeight);
        preview.setBounds(0, listHeight + GAP, w, Math.max(0, h - listHeight - GAP));
      }
    }
  }

  private void setRange(boolean today) {
    LocalDate d = LocalDate.now();
    tu.setText(NGAY.format(today ? d : d.minusDays(29)));
    den.setText(NGAY.format(d));
  }

  private boolean dateMatches() {
    return loaded
        && Objects.equals(tu.getText().strip(), NGAY.format(loadedFrom))
        && Objects.equals(den.getText().strip(), NGAY.format(loadedTo));
  }

  private void datesChanged() {
    if (changing || busy || !loaded) return;
    if (!dateMatches()) message("Ngày đã thay đổi. Bấm Lọc ngày để tải hóa đơn.", GOLD);
    else message("Nhấp đúp một hóa đơn để xem chi tiết.", MUTED);
    buttons();
  }

  private void message(String s, Color c) {
    tin.setText(s);
    tin.setForeground(c);
    tin.setToolTipText(s);
  }

  private static void fixed(JComponent c, int w, int h) {
    c.setPreferredSize(new Dimension(w, h));
    if (c instanceof JButton b) b.setMargin(new Insets(3, 8, 3, 8));
  }

  private static DocumentListener listener(Runnable r) {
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

  private void buttons() {
    boolean ready = !busy && Session.active(session);
    for (JComponent c : List.of(tai, ap, nay, bo, tim, tu, den, pt, tt)) c.setEnabled(ready);
    bang.setEnabled(ready && loaded);
    DonDaBan d = ready && dateMatches() && !rebuilding ? chosen() : null;
    xem.setEnabled(d != null);
    inNhanh.setEnabled(d != null && d.daThu() && !d.ds().isEmpty());
    xuat.setEnabled(ready && manager && dateMatches() && !loc.isEmpty());
    if (!rebuilding) updatePreview(loaded && dateMatches() && Session.active(session) ? chosen() : null);
  }

  public void tai() {
    if (busy || !Session.active(session)) return;
    final LocalDate a, b;
    try {
      a = ngay(tu);
      b = ngay(den);
      HoaDonService.kiemTra(a, b);
    } catch (RuntimeException e) {
      if (e instanceof DateTimeException) message("Ngày không hợp lệ. Nhập dd/MM/yyyy.", RED);
      else message(e.getMessage(), RED);
      buttons();
      return;
    }
    busy = true;
    loaded = false;
    ds = List.of();
    loc.clear();
    bang.clearSelection();
    ((InvoiceTableModel) model(bang)).replaceRows(List.of());
    count();
    period.setText("Đang tải " + NGAY.format(a) + " – " + NGAY.format(b));
    message("Đang tải hóa đơn…", MUTED);
    buttons();
    new SwingWorker<List<DonDaBan>, Void>() {
      protected List<DonDaBan> doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        return service.tai(a, b);
      }

      protected void done() {
        try {
          if (!Session.active(session)) return;
          ds = get();
          changing = true;
          String old = Objects.toString(pt.getSelectedItem(), ALL_PT);
          pt.removeAllItems();
          pt.addItem(ALL_PT);
          ds.stream()
              .map(DonDaBan::pt)
              .filter(Objects::nonNull)
              .distinct()
              .sorted()
              .forEach(pt::addItem);
          pt.setSelectedItem(old);
          if (pt.getSelectedIndex() < 0) pt.setSelectedIndex(0);
          loadedFrom = a;
          loadedTo = b;
          loaded = true;
          period.setText(
              NGAY.format(a)
                  + " – "
                  + NGAY.format(b)
                  + "  ·  "
                  + ds.size()
                  + " hóa đơn trong khoảng ngày");
        } catch (Exception ex) {
          ds = List.of();
          period.setText("Không tải được dữ liệu");
          message(
              "Không tải được hóa đơn: "
                  + (ex.getCause() == null ? ex : ex.getCause()).getMessage(),
              RED);
        } finally {
          busy = false;
          changing = false;
          if (loaded) hien();
          else buttons();
        }
      }
    }.execute();
  }

  void hien() {
    if (changing || busy) return;
    int id = chosen() == null ? -1 : chosen().hd().id();
    rebuilding = true;
    bang.clearSelection();
    List<Object[]> rows = new ArrayList<>();
    loc.clear();
    if (!Session.active(session)) {
      loaded = false;
      ds = List.of();
    }
    String key = norm(tim.getText());
    for (DonDaBan d : ds) {
      if (tt.getSelectedIndex() > 0 && !Objects.equals(d.trangThai(), tt.getSelectedItem()))
        continue;
      if (pt.getSelectedIndex() > 0 && !Objects.equals(d.pt(), pt.getSelectedItem())) continue;
      String base = norm(d.ma() + " " + d.kh().ten() + " " + d.nv().ten());
      if (!base.contains(key)
          && d.ds().stream()
              .noneMatch(
                  x ->
                      norm(x.ten() + " " + String.format("SP%03d LH%03d", x.sp(), x.lo()))
                          .contains(key))) continue;
      loc.add(d);
      rows.add(new Object[] {
          d.ma(), d.hd().ngay(), d.kh().ten(), d.nv().ten(), d.pt(), d.tong(), d.trangThai()
      });
    }
    ((InvoiceTableModel) model(bang)).replaceRows(rows);
    if (id > 0)
      for (int i = 0; i < loc.size(); i++)
        if (loc.get(i).hd().id() == id) {
          int v = bang.convertRowIndexToView(i);
          bang.setRowSelectionInterval(v, v);
          break;
        }
    if (bang.getSelectedRow() < 0 && bang.getRowCount() > 0) bang.setRowSelectionInterval(0, 0);
    rebuilding = false;
    count();
    if (loaded)
      message(
          !dateMatches()
              ? "Ngày đã thay đổi. Bấm Lọc ngày để tải hóa đơn."
              : loc.isEmpty()
                  ? "Không có hóa đơn phù hợp."
                  : "Nhấp đúp một hóa đơn để xem chi tiết.",
          !dateMatches() ? GOLD : MUTED);
    buttons();
  }

  private void count() {
    long p = loc.stream().filter(DonDaBan::daThu).count(),
        c = loc.stream().filter(d -> "Đã hủy".equals(d.trangThai())).count();
    dem.setText(loaded ? String.valueOf(loc.size()) : "—");
    paid.setText(loaded ? String.valueOf(p) : "—");
    cancelled.setText(loaded ? String.valueOf(c) : "—");
    rowsInfo.setText(loaded ? loc.size() + " / " + ds.size() + " hóa đơn" : "Chưa tải dữ liệu");
    total.setText(loaded
        ? tien(loc.stream()
            .filter(DonDaBan::daThu)
            .map(DonDaBan::tong)
            .reduce(BigDecimal.ZERO, BigDecimal::add))
        : "—");
    total.setToolTipText(total.getText());
  }

  private DonDaBan chosen() {
    int v = bang.getSelectedRow();
    if (v < 0 || v >= bang.getRowCount()
        || (bang.getRowSorter() != null && v >= bang.getRowSorter().getViewRowCount())) return null;
    int i = bang.convertRowIndexToModel(v);
    return i >= 0 && i < loc.size() ? loc.get(i) : null;
  }

  private void chiTiet() {
    DonDaBan d = chosen();
    if (busy || !dateMatches() || d == null || !Session.active(session)) return;
    JPanel content = detailContent(d);
    JDialog win = makeDialog(this, "Chi tiết " + d.ma(), content);
    ((JButton) content.getClientProperty("close")).addActionListener(e -> win.dispose());
    ((JButton) content.getClientProperty("print"))
        .addActionListener(
            e -> {
              if (Session.active(session) && d.daThu() && !d.ds().isEmpty()) openPrint(content, d);
            });
    win.getRootPane()
        .registerKeyboardAction(
            e -> win.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    showModal(this, win);
  }

  private void openPrint(Component parent, DonDaBan d) {
    try {
      JDialog[] holder = new JDialog[1];
      JPanel receipt = new PhieuIn(d).manHinh(() -> holder[0].dispose());
      receipt.setPreferredSize(new Dimension(870, 660));
      holder[0] = makeDialog(parent, "In lại " + d.ma(), receipt);
      showModal(parent, holder[0]);
    } catch (RuntimeException ex) {
      ThongBaoDialog.showMessageDialog(this, "Không mở được bản in: " + ex.getMessage());
    }
  }

  static JPanel metric(String name, String val, Color colour) {
    JPanel p = transparent(new BorderLayout(0, 4));
    p.add(label(name, 13, false, MUTED), BorderLayout.NORTH);
    JLabel l = label(val, 15, true, colour);
    l.setToolTipText(val);
    p.add(l);
    return p;
  }

  static JPanel detailContent(DonDaBan d) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 12), 22);
    root.setPreferredSize(new Dimension(1120, 720));
    JPanel upper = transparent(new BorderLayout(0, 12));
    JPanel head = transparent(new BorderLayout(10, 0));
    JPanel title = transparent(new BorderLayout(0, 5));
    title.add(label("Chi tiết hóa đơn " + d.ma(), 24, true, INK), BorderLayout.NORTH);
    title.add(label(GIO.format(d.hd().ngay()), 14, false, MUTED));
    head.add(title);
    JPanel state = card(10, d.daThu() ? MINT : new Color(0xfbeceb), new BorderLayout(), 10);
    state.add(label(d.trangThai(), 14, true, d.daThu() ? GREEN : RED));
    JPanel badge = transparent(new GridBagLayout());
    badge.add(state);
    head.add(badge, BorderLayout.EAST);
    upper.add(head, BorderLayout.NORTH);
    JPanel meta = card(12, BG, new GridLayout(1, 3, 12, 0), 14);
    meta.add(metric("Khách hàng", d.kh().ten(), INK));
    meta.add(metric("Thu ngân", d.nv().ten(), INK));
    meta.add(metric("Phương thức", d.pt(), INK));
    upper.add(meta);
    root.add(upper, BorderLayout.NORTH);
    JPanel items = transparent(new BorderLayout(0, 8));
    items.add(
        label("Chi tiết thực phẩm  ·  " + d.ds().size() + " dòng", 18, true, INK),
        BorderLayout.NORTH);
    JTable b =
        table(
            new String[] {"Mã lô", "Thực phẩm", "ĐVT", "SL", "Đơn giá", "Giảm (%)", "Thành tiền"},
            new Class<?>[] {
              String.class,
              String.class,
              String.class,
              BigDecimal.class,
              BigDecimal.class,
              BigDecimal.class,
              BigDecimal.class
            },
            new int[] {88, 218, 64, 77, 112, 90, 135},
            -1,
            4,
            6);
    b.setRowHeight(38);
    for (Dong x : d.ds())
      model(b)
          .addRow(
              new Object[] {
                String.format("LH%03d", x.lo()),
                x.ten(),
                x.dv(),
                x.sl(),
                x.gia(),
                x.giam(),
                x.tien()
              });
    items.add(scroll(b));
    if (d.ds().isEmpty())
      items.add(
          label("Hóa đơn chưa có chi tiết. Không thể in.", 13, true, RED), BorderLayout.SOUTH);
    root.add(items);
    JPanel lower = transparent(new BorderLayout(16, 10));
    lower.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    JPanel left = transparent(new BorderLayout(0, 8));
    JPanel points = card(12, BG, new GridLayout(0, 1, 0, 6), 12);
    if (d.daThu() && d.kh().id() > 0) {
      points.add(label("Điểm thành viên", 14, true, INK));
      points.add(
          label(
              "Điểm đã tích: +" + d.hd().diemNhan() + "  ·  Điểm đã đổi: " + d.hd().diemDoi(),
              14,
              false,
              GREEN));
    } else {
      points.add(label(d.daThu() ? "Khách lẻ" : "Hóa đơn đã hủy", 14, true, INK));
      points.add(
          label(
              d.daThu() ? "Không có điểm thành viên." : "Không tính vào tổng tiền đã thu.",
              13,
              false,
              MUTED));
    }
    left.add(points, BorderLayout.NORTH);
    JLabel note =
        label(
            d.daThu()
                ? "Bản in lại giữ nguyên số tiền đã ghi trên hóa đơn."
                : "Không cho in lại hóa đơn đã hủy.",
            12,
            false,
            MUTED);
    left.add(note, BorderLayout.SOUTH);
    lower.add(left);
    BigDecimal gross = BanHang.tong(d.ds(), true), net = BanHang.tong(d.ds(), false);
    JPanel sum = transparent(new BorderLayout(0, 6));
    sum.setPreferredSize(new Dimension(350, 135));
    JPanel rows = transparent(new GridLayout(3, 1, 0, 6));
    rows.add(amount("Tạm tính", gross, false, INK));
    rows.add(amount("Giảm giá sản phẩm", gross.subtract(net).negate(), false, INK));
    rows.add(amount("Giảm giá hóa đơn / điểm", d.giam().negate(), false, INK));
    JPanel highlight = card(8, d.daThu() ? MINT : BG, new BorderLayout(), 9);
    highlight.add(
        amount(
            d.daThu() ? "Đã thanh toán" : "Giá trị đơn hủy",
            d.tong(),
            true,
            d.daThu() ? GREEN : RED));
    sum.add(rows, BorderLayout.CENTER);
    highlight.setPreferredSize(new Dimension(350, 44));
    sum.add(highlight, BorderLayout.SOUTH);
    lower.add(sum, BorderLayout.EAST);
    JPanel bottom = transparent(new BorderLayout(0, 10));
    bottom.add(lower);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    JButton close = button("Đóng", WHITE, INK), print = button("Xem bản in / PDF", GREEN, WHITE);
    fixed(close, 105, 43);
    fixed(print, 185, 43);
    print.setEnabled(d.daThu() && !d.ds().isEmpty());
    actions.add(close);
    actions.add(print);
    bottom.add(actions, BorderLayout.SOUTH);
    root.add(bottom, BorderLayout.SOUTH);
    root.putClientProperty("close", close);
    root.putClientProperty("print", print);
    return root;
  }

  private static JPanel amount(String name, BigDecimal val, boolean bold, Color color) {
    JPanel p = transparent(new BorderLayout(10, 0));
    p.add(label(name, bold ? 14 : 13, bold, bold ? color : MUTED));
    JLabel l = label(tien(val), bold ? 19 : 14, true, color);
    p.add(l, BorderLayout.EAST);
    return p;
  }

  private List<DonDaBan> exportRows() {
    List<DonDaBan> rows = new ArrayList<>();
    for (int i = 0; i < bang.getRowCount(); i++) rows.add(loc.get(bang.convertRowIndexToModel(i)));
    return rows;
  }

  private void excel() {
    if (!manager || busy || !dateMatches() || loc.isEmpty() || !Session.active(session)) return;
    JFileChooser fc = new JFileChooser();
    fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
    fc.setSelectedFile(new File("HoaDon.xlsx"));
    if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File f = fc.getSelectedFile();
    if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) f = new File(f + ".xlsx");
    if (f.exists()
        && ThongBaoDialog.showConfirmDialog(
                this, "Ghi đè tệp đã có?", "Xuất Excel", JOptionPane.YES_NO_OPTION)
            != JOptionPane.YES_OPTION) return;
    final File target = f;
    List<DonDaBan> rows = exportRows();
    busy = true;
    buttons();
    message("Đang xuất Excel…", MUTED);
    new SwingWorker<Void, Void>() {
      protected Void doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        service.xuat(target, rows);
        return null;
      }

      protected void done() {
        busy = false;
        buttons();
        if (!Session.active(session)) return;
        try {
          get();
          message("Đã xuất " + rows.size() + " hóa đơn: " + target.getName(), GREEN);
        } catch (Exception e) {
          message(
              "Không xuất được: " + (e.getCause() == null ? e : e.getCause()).getMessage(), RED);
        }
      }
    }.execute();
  }

  static String fmt(Object v) {
    if (v instanceof LocalDate d) return NGAY.format(d);
    if (v instanceof LocalDateTime d) return GIO.format(d);
    if (v instanceof BigDecimal n) {
      var nf = java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
      nf.setMaximumFractionDigits(3);
      return nf.format(n);
    }
    return v == null || v.toString().isBlank() ? "—" : v.toString();
  }

  static DefaultTableModel model(JTable t) {
    return (DefaultTableModel) t.getModel();
  }

  private static final class InvoiceTableModel extends DefaultTableModel {
    private final Class<?>[] types;
    InvoiceTableModel(String[] headers, Class<?>[] types) {
      super(headers, 0);
      this.types = types.clone();
    }
    @Override public boolean isCellEditable(int r, int c) { return false; }
    @Override public Class<?> getColumnClass(int c) { return types[c]; }
    void replaceRows(List<Object[]> rows) {
      // Cập nhật cả bảng trong một sự kiện, tránh xung đột giữa sorter và selection.
      dataVector.clear();
      for (Object[] row : rows) {
        dataVector.add(convertToVector(row));
      }
      fireTableDataChanged();
    }
  }

  static JTable table(
      String[] headers, Class<?>[] types, int[] widths, int statusCol, int... moneyCols) {
    JTable t = new JTable(new InvoiceTableModel(headers, types));
    t.setRowHeight(42);
    t.setShowGrid(false);
    t.setIntercellSpacing(new Dimension(0, 0));
    t.setFillsViewportHeight(true);
    t.setFont(font(14, false));
    t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    t.setBackground(WHITE);
    t.setSelectionBackground(MINT);
    t.setSelectionForeground(INK);
    t.getTableHeader().setReorderingAllowed(false);
    t.getTableHeader().setPreferredSize(new Dimension(0, 42));
    TableCellRenderer old = t.getTableHeader().getDefaultRenderer();
    t.getTableHeader()
        .setDefaultRenderer(
            (tb, v, s, f, r, c) -> {
              Component comp = old.getTableCellRendererComponent(tb, v, s, f, r, c);
              if (comp instanceof JLabel l) {
                l.setOpaque(true);
                l.setBackground(new Color(0xedf5f1));
                l.setForeground(INK);
                l.setFont(font(13, true));
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                l.setHorizontalAlignment(SwingConstants.LEFT);
              }
              return comp;
            });
    for (int i = 0; i < widths.length; i++) {
      TableColumn c = t.getColumnModel().getColumn(i);
      c.setPreferredWidth(widths[i]);
      c.setMinWidth(Math.max(50, widths[i] - (i == statusCol ? 2 : 12)));
    }
    Set<Integer> money = new HashSet<>();
    for (int c : moneyCols) money.add(c);
    DefaultTableCellRenderer r =
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable tb, Object v, boolean sel, boolean focus, int row, int col) {
            int c = tb.convertColumnIndexToModel(col);
            String text = money.contains(c) && v instanceof BigDecimal n ? tien(n) : fmt(v);
            super.getTableCellRendererComponent(tb, text, sel, false, row, col);
            putClientProperty("html.disable", true);
            setBackground(sel ? new Color(0xd8efe3) : WHITE);
            setFont(font(13, c == 0 || c == statusCol || money.contains(c)));
            setForeground(
                c == statusCol
                    ? ("Đã thanh toán".equals(text) ? GREEN : RED)
                    : c == 0 ? GREEN : money.contains(c) ? GREEN : INK);
            if (statusCol >= 0
                && money.contains(c)
                && "Đã hủy"
                    .equals(tb.getModel().getValueAt(tb.convertRowIndexToModel(row), statusCol)))
              setForeground(MUTED);
            setHorizontalAlignment(v instanceof Number ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 7, 0, 7)));
            setToolTipText(text);
            return this;
          }
        };
    for (Class<?> c : types) t.setDefaultRenderer(c, r);
    if (statusCol >= 0) t.getColumnModel().getColumn(statusCol).setCellRenderer(new StatusRenderer());
    return t;
  }

  private static final class StatusRenderer extends JLabel implements TableCellRenderer {
    private Color rowColor, badgeColor, textColor;
    StatusRenderer() { setOpaque(false); }
    @Override public Component getTableCellRendererComponent(
        JTable table, Object value, boolean selected, boolean focus, int row, int column) {
      setText(fmt(value));
      setToolTipText(getText());
      setFont(font(11, true));
      rowColor = selected ? new Color(0xd8efe3) : WHITE;
      boolean paid = "Đã thanh toán".equals(getText());
      boolean cancelled = "Đã hủy".equals(getText());
      badgeColor = paid ? new Color(0xdcefe5) : cancelled ? new Color(0xfbeceb) : BG;
      textColor = paid ? GREEN : cancelled ? RED : MUTED;
      return this;
    }
    @Override protected void paintComponent(Graphics g) {
      Graphics2D a = (Graphics2D) g.create();
      try {
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        a.setColor(rowColor);
        a.fillRect(0, 0, getWidth(), getHeight());
        a.setFont(getFont());
        FontMetrics fm = a.getFontMetrics();
        int w = Math.min(getWidth() - 10, fm.stringWidth(getText()) + 18);
        int h = Math.min(26, getHeight() - 6);
        int x = 5, y = (getHeight() - h) / 2;
        a.setColor(badgeColor);
        if (w > 0 && h > 0) a.fillRoundRect(x, y, w, h, 13, 13);
        a.setColor(textColor);
        a.clipRect(x, y, Math.max(0, w), Math.max(0, h));
        a.drawString(getText(), x + 9, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
      } finally { a.dispose(); }
      g.setColor(LINE);
      g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
    }
  }

  static JScrollPane scroll(JTable t) {
    JScrollPane s =
        new JScrollPane(t) {
          public void doLayout() {
            int min = 0;
            for (int i = 0; i < t.getColumnCount(); i++)
              min += t.getColumnModel().getColumn(i).getMinWidth();
            int w =
                getWidth()
                    - (getVerticalScrollBar().isVisible()
                        ? getVerticalScrollBar().getPreferredSize().width
                        : 0);
            int mode = w > 0 && w < min ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS;
            if (t.getAutoResizeMode() != mode) t.setAutoResizeMode(mode);
            super.doLayout();
          }
        };
    s.setColumnHeaderView(t.getTableHeader());
    s.setBorder(null);
    s.getViewport().setBackground(WHITE);
    s.getVerticalScrollBar().setUnitIncrement(28);
    return s;
  }

  static final class Page extends JPanel implements Scrollable {
    public Dimension getPreferredSize() {
      int w = getParent() instanceof JViewport v ? v.getWidth() : 1280;
      return new Dimension(850, ResponsiveBody.wide(w - 40) ? 760 : 1110);
    }

    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle r, int axis, int direction) {
      return 28;
    }

    public int getScrollableBlockIncrement(Rectangle r, int axis, int direction) {
      return Math.max(28, (axis == SwingConstants.VERTICAL ? r.height : r.width) - 28);
    }

    public boolean getScrollableTracksViewportWidth() {
      return getParent() instanceof JViewport v && v.getWidth() >= 850;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
    }
  }
}
