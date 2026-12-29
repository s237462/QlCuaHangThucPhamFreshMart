package view;

import static view.QuanLyNhapHangPanel.*;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import javax.swing.text.*;
import model.*;
import model.PhieuHuy.*;
import service.KhoHangService;
import service.PhieuHuyService;
import service.PhieuHuyService.DuLieu;
import util.PhanQuyen;
import util.Session;

@SuppressWarnings("serial")
public class HuyThucPhamPanel extends JPanel {
  private static final String[] LS = {
    "Mã phiếu", "Ngày hủy", "Người lập", "Lý do", "Số lô", "Thiệt hại"
  };
  private static final String[] CT = {
    "Mã lô", "Thực phẩm", "ĐVT", "SL hủy", "Giá nhập", "Thiệt hại"
  };
  private static final String[] EXPORT = {
    "Mã phiếu",
    "Ngày hủy",
    "Người lập",
    "Lý do",
    "Mã lô",
    "Thực phẩm",
    "ĐVT",
    "SL hủy",
    "Giá nhập",
    "Thiệt hại"
  };
  final PhieuHuyService service = new PhieuHuyService();
  final KhoHangService kho = new KhoHangService();
  private final Session session = Session.get();
  private DuLieu data;
  private final List<PhieuHuy> phieu = new ArrayList<>();
  private final JTable lich =
      table(
          LS,
          new Class<?>[] {
            String.class,
            LocalDateTime.class,
            String.class,
            String.class,
            Integer.class,
            BigDecimal.class
          },
          new int[] {95, 155, 190, 330, 75, 155},
          -1,
          5);
  private final JTextField tra = new JTextField(), tu = new JTextField(), den = new JTextField();
  private final JButton tai = button("Tải lại", WHITE, GREEN),
      xuat = button("Xuất Excel", WHITE, GREEN),
      tao = button("+ Tạo phiếu hủy", GREEN, WHITE),
      ap = button("Lọc", GREEN, WHITE),
      bo = button("Bỏ lọc", WHITE, INK),
      xem = button("Xem chi tiết", MINT, GREEN);
  private final JLabel summary = label("Chưa tải dữ liệu", 14, false, MUTED),
      count = label("0 phiếu · 0 lô", 14, true, INK),
      tong = label("0 đ", 24, true, RED),
      tin = label(" ", 13, false, MUTED);
  private boolean ban, changing, loiTai;

  public HuyThucPhamPanel() {
    super(new BorderLayout());
    if (!PhanQuyen.quanLy())
      throw new SecurityException("Chỉ quản lý được mở trang Hủy thực phẩm.");
    setBackground(BG);
    JPanel root = new Page();
    root.setOpaque(false);
    root.setLayout(new BorderLayout(0, 12));
    root.setBorder(new EmptyBorder(18, 20, 12, 20));
    JScrollPane outer = new JScrollPane(root);
    outer.setBorder(null);
    outer.getViewport().setBackground(BG);
    outer.getVerticalScrollBar().setUnitIncrement(28);
    add(outer);
    JPanel title = transparent(new BorderLayout(0, 4));
    title.add(label("Lịch sử hủy thực phẩm", 25, true, INK), BorderLayout.NORTH);
    title.add(summary);
    JPanel top = transparent(new BorderLayout(8, 0));
    top.add(title);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    setControlSize(tai, 100, 43);
    setControlSize(xuat, 115, 43);
    setControlSize(tao, 156, 43);
    actions.add(tai);
    actions.add(xuat);
    actions.add(tao);
    top.add(actions, BorderLayout.EAST);
    root.add(top, BorderLayout.NORTH);
    JPanel body = transparent(new BorderLayout(0, 12));
    JPanel filter = card(16, WHITE, new BorderLayout(8, 0), 14);
    tra.putClientProperty("JTextField.placeholderText", "Mã phiếu, người lập, lý do…");
    tra.putClientProperty("JTextField.showClearButton", true);
    setControlSize(tra, 140, 39);
    filter.add(field("Tìm kiếm", tra));
    JPanel controls = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    for (JTextField f : List.of(tu, den)) {
      setControlSize(f, 115, 39);
      f.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
    }
    setControlSize(ap, 64, 39);
    setControlSize(bo, 82, 39);
    controls.add(field("Từ ngày", tu));
    controls.add(field("Đến ngày", den));
    controls.add(field(" ", ap));
    controls.add(field(" ", bo));
    filter.add(controls, BorderLayout.EAST);
    body.add(filter, BorderLayout.NORTH);
    JPanel list = card(16, WHITE, new BorderLayout(0, 12), 14);
    list.add(scroll(lich));
    JPanel footer = transparent(new BorderLayout(10, 0));
    footer.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    JPanel left = transparent(new BorderLayout(0, 3));
    left.add(count, BorderLayout.NORTH);
    left.add(label("Theo bộ lọc hiện tại", 12, false, MUTED));
    footer.add(left);
    JPanel fRight = transparent(new FlowLayout(FlowLayout.RIGHT, 16, 0));
    JPanel loss = transparent(new BorderLayout(0, 2));
    loss.add(label("Tổng thiệt hại theo giá nhập", 12, false, MUTED), BorderLayout.NORTH);
    loss.add(tong);
    fRight.add(loss);
    setControlSize(xem, 145, 43);
    fRight.add(xem);
    footer.add(fRight, BorderLayout.EAST);
    list.add(footer, BorderLayout.SOUTH);
    body.add(list);
    root.add(body);
    root.add(tin, BorderLayout.SOUTH);
    lich.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) buttons();
            });
    lich.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && lich.rowAtPoint(e.getPoint()) >= 0) chiTiet();
          }
        });
    tai.addActionListener(e -> taiDuLieu());
    tao.addActionListener(e -> openNew());
    xem.addActionListener(e -> chiTiet());
    xuat.addActionListener(e -> excel());
    ap.addActionListener(e -> locBang());
    bo.addActionListener(
        e -> {
          resetFilters();
          locBang();
        });
    tra.addActionListener(e -> locBang());
    tu.addActionListener(e -> locBang());
    den.addActionListener(e -> locBang());
    tra.getDocument()
        .addDocumentListener(
            listener(
                () -> {
                  if (!changing) locBang();
                }));
    addHierarchyListener(
        e -> {
          if (isShowing() && (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            taiDuLieu();
        });
    buttons();
  }

  static final class Page extends JPanel implements Scrollable {
    public Dimension getPreferredSize() {
      return new Dimension(820, 690);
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
      return getParent() instanceof JViewport v && v.getWidth() >= 820;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= 690;
    }
  }

  static void setControlSize(JComponent c, int w, int h) {
    c.setPreferredSize(new Dimension(w, h));
  }

  static DocumentListener listener(Runnable r) {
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

  static String loss(BigDecimal n) {
    return tien(n.setScale(2, java.math.RoundingMode.HALF_UP));
  }

  static Color status(String s) {
    return switch (s) {
      case "Còn hạn" -> GREEN;
      case "Cần xử lý", "Sắp hết hạn" -> GOLD;
      default -> RED;
    };
  }

  static DefaultTableModel model(JTable t) {
    return (DefaultTableModel) t.getModel();
  }

  static JTable table(
      String[] headers, Class<?>[] types, int[] widths, int statusCol, int... moneyCols) {
    JTable t =
        new JTable(
            new DefaultTableModel(headers, 0) {
              public boolean isCellEditable(int r, int c) {
                return false;
              }

              public Class<?> getColumnClass(int c) {
                return types[c];
              }
            });
    t.setRowHeight(46);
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
      c.setMinWidth(Math.max(50, widths[i] - 14));
    }
    Set<Integer> money = new HashSet<>();
    for (int c : moneyCols) money.add(c);
    DefaultTableCellRenderer r =
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable tb, Object v, boolean sel, boolean focus, int row, int col) {
            int c = tb.convertColumnIndexToModel(col);
            String text = money.contains(c) && v instanceof BigDecimal n ? loss(n) : fmt(v);
            super.getTableCellRendererComponent(tb, text, sel, false, row, col);
            putClientProperty("html.disable", true);
            setBackground(sel ? MINT : WHITE);
            setFont(
                font(14, c == 0 || c == statusCol || money.contains(c) && c == headers.length - 1));
            setForeground(
                c == statusCol
                    ? status(text)
                    : c == 0 ? GREEN : money.contains(c) && c == headers.length - 1 ? RED : INK);
            setHorizontalAlignment(v instanceof Number ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 8, 0, 8)));
            setToolTipText(text);
            return this;
          }
        };
    for (Class<?> c : types) t.setDefaultRenderer(c, r);
    return t;
  }

  static JScrollPane scroll(JTable t) {
    JScrollPane s =
        new JScrollPane(t) {
          public void doLayout() {
            int min = 0;
            for (int i = 0; i < t.getColumnCount(); i++)
              min += t.getColumnModel().getColumn(i).getPreferredWidth();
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

  static int selected(JTable t) {
    int v = t.getSelectedRow();
    return v < 0 ? -1 : t.convertRowIndexToModel(v);
  }

  static JPanel metric(String title, String val, Color c) {
    JPanel p = transparent(new BorderLayout(0, 4));
    p.add(label(title, 13, false, MUTED), BorderLayout.NORTH);
    JLabel l = label(val, 16, true, c);
    l.setToolTipText(val);
    p.add(l);
    return p;
  }

  private void feedback(String s, Color c) {
    tin.setForeground(c);
    tin.setText(s);
    tin.setToolTipText(s);
  }

  private void resetFilters() {
    changing = true;
    try {
      tra.setText("");
      tu.setText("");
      den.setText("");
    } finally {
      changing = false;
    }
  }

  private void buttons() {
    boolean ready = !ban && Session.active(session);
    tai.setEnabled(ready);
    tao.setEnabled(ready && data != null);
    xem.setEnabled(ready && selected(lich) >= 0);
    xuat.setEnabled(ready && !phieu.isEmpty());
    ap.setEnabled(ready);
    bo.setEnabled(ready);
  }

  public void taiDuLieu() {
    load(0);
  }

  private void load(int saved) {
    if (ban || !Session.active(session)) return;
    ban = true;
    loiTai = false;
    feedback("Đang tải phiếu hủy…", MUTED);
    buttons();
    new SwingWorker<DuLieu, Void>() {
      protected DuLieu doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        return service.tai();
      }

      protected void done() {
        try {
          data = Session.active(session) ? get() : null;
          if (saved > 0) resetFilters();
        } catch (Exception e) {
          data = null;
          loiTai = true;
          Throwable cause = e.getCause() == null ? e : e.getCause();
          feedback(
              (saved > 0
                      ? "Đã lưu " + String.format("PH%03d", saved) + " nhưng không tải lại được: "
                      : "Không tải được dữ liệu: ")
                  + Objects.toString(cause.getMessage(), "Kiểm tra kết nối."),
              RED);
        } finally {
          ban = false;
          locBang();
          if (saved > 0 && !loiTai && data != null) {
            for (int i = 0; i < phieu.size(); i++)
              if (phieu.get(i).id() == saved) {
                int r = lich.convertRowIndexToView(i);
                lich.setRowSelectionInterval(r, r);
                break;
              }
            feedback("Đã lập " + String.format("PH%03d", saved) + " và cập nhật tồn kho.", GREEN);
          }
        }
      }
    }.execute();
  }

  private void locBang() {
    if (ban || changing) return;
    if (!Session.active(session)) data = null;
    DefaultTableModel m = model(lich);
    m.setRowCount(0);
    phieu.clear();
    BigDecimal total = BigDecimal.ZERO;
    int lots = 0;
    LocalDate a = null, b = null;
    boolean valid = true;
    try {
      a = ngay(tu);
      b = ngay(den);
      if (a != null && b != null && a.isAfter(b))
        throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
    } catch (RuntimeException ex) {
      valid = false;
      feedback(
          ex instanceof java.time.DateTimeException
              ? "Ngày không hợp lệ. Dùng dd/MM/yyyy."
              : ex.getMessage(),
          RED);
    }
    if (data != null) {
      long expired =
          data.kho().stream()
              .flatMap(s -> s.cacLo().stream())
              .filter(l -> l.ton().signum() > 0 && l.soNgay() < 0)
              .count();
      summary.setText(data.phieu().size() + " phiếu đã lập  ·  " + expired + " lô quá hạn còn tồn");
      if (valid)
        for (PhieuHuy p : data.phieu()) {
          LocalDate d = p.ngay().toLocalDate();
          if (a != null && d.isBefore(a) || b != null && d.isAfter(b)) continue;
          if (!norm(p.ma() + " " + p.nguoi() + " " + p.lyDo()).contains(norm(tra.getText())))
            continue;
          phieu.add(p);
          m.addRow(new Object[] {p.ma(), p.ngay(), p.nguoi(), p.lyDo(), p.ds().size(), p.tong()});
          total = total.add(p.tong());
          lots += p.ds().size();
        }
    } else summary.setText(loiTai ? "Không tải được dữ liệu" : "Chưa tải dữ liệu");
    count.setText(phieu.size() + " phiếu · " + lots + " lô");
    tong.setText(loss(total));
    tong.setToolTipText(tong.getText());
    if (valid && data != null && !loiTai)
      feedback(
          phieu.isEmpty()
              ? "Không có phiếu phù hợp. Thử bỏ lọc hoặc tạo phiếu mới."
              : "Nhấp đúp một phiếu để xem chi tiết.",
          MUTED);
    buttons();
  }

  private void openNew() {
    if (ban || data == null || !Session.active(session)) return;
    new TaoPhieu(this, data).mo();
  }

  private void chiTiet() {
    int i = selected(lich);
    if (ban || i < 0 || i >= phieu.size() || !Session.active(session)) return;
    PhieuHuy p = phieu.get(i);
    JPanel content = detailContent(p);
    JDialog d = makeDialog(this, "Chi tiết " + p.ma(), content);
    JButton close = (JButton) content.getClientProperty("close");
    close.addActionListener(e -> d.dispose());
    d.getRootPane().setDefaultButton(close);
    d.getRootPane()
        .registerKeyboardAction(
            e -> d.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    showModal(this, d);
  }

  static JTable draftTable() {
    return table(
        CT,
        new Class<?>[] {
          String.class,
          String.class,
          String.class,
          BigDecimal.class,
          BigDecimal.class,
          BigDecimal.class
        },
        new int[] {78, 170, 54, 86, 118, 120},
        -1,
        4,
        5);
  }

  static void addRow(JTable t, Dong d) {
    model(t).addRow(new Object[] {d.ma(), d.ten(), d.donVi(), d.sl(), d.gia(), d.tien()});
  }

  static JPanel detailContent(PhieuHuy p) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 16), 24);
    root.setPreferredSize(new Dimension(1040, 570));
    JPanel upper = transparent(new BorderLayout(0, 12));
    JPanel title = transparent(new BorderLayout(0, 4));
    title.add(label("Chi tiết phiếu hủy " + p.ma(), 24, true, INK), BorderLayout.NORTH);
    title.add(label(GIO.format(p.ngay()), 14, false, MUTED));
    upper.add(title, BorderLayout.NORTH);
    JPanel meta = card(12, BG, new GridLayout(1, 2, 16, 0), 14);
    meta.add(metric("Người lập", p.nguoi(), INK));
    meta.add(metric("Số lô đã hủy", p.ds().size() + " lô", INK));
    upper.add(meta);
    root.add(upper, BorderLayout.NORTH);
    JTable t = draftTable();
    for (Dong d : p.ds()) addRow(t, d);
    root.add(scroll(t));
    JPanel bottom = transparent(new BorderLayout(14, 0));
    bottom.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    JTextArea reason = new JTextArea(p.lyDo(), 2, 30);
    reason.setEditable(false);
    reason.setLineWrap(true);
    reason.setWrapStyleWord(true);
    reason.setFont(font(14, false));
    reason.setBackground(BG);
    reason.setBorder(new EmptyBorder(8, 8, 8, 8));
    JScrollPane sc = new JScrollPane(reason);
    sc.setBorder(null);
    bottom.add(field("Lý do hủy", sc));
    JPanel right = transparent(new BorderLayout(12, 0));
    JPanel money = transparent(new BorderLayout(0, 4));
    money.add(label("Tổng thiệt hại", 13, false, MUTED), BorderLayout.NORTH);
    money.add(label(loss(p.tong()), 24, true, RED));
    right.add(money);
    JButton close = button("Đóng", WHITE, GREEN);
    setControlSize(close, 100, 43);
    JPanel closeWrap = transparent(new GridBagLayout());
    closeWrap.add(close);
    right.add(closeWrap, BorderLayout.EAST);
    bottom.add(right, BorderLayout.EAST);
    root.add(bottom, BorderLayout.SOUTH);
    root.putClientProperty("close", close);
    return root;
  }

  private List<Object[]> rowsForExport() {
    List<Object[]> result = new ArrayList<>();
    for (PhieuHuy p : phieu)
      for (Dong d : p.ds())
        result.add(
            new Object[] {
              p.ma(),
              GIO.format(p.ngay()),
              p.nguoi(),
              p.lyDo(),
              d.ma(),
              d.ten(),
              d.donVi(),
              d.sl(),
              d.gia(),
              d.tien()
            });
    return result;
  }

  private void excel() {
    if (ban || phieu.isEmpty() || !Session.active(session)) return;
    JFileChooser fc = new JFileChooser();
    fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
    fc.setSelectedFile(new File("HuyThucPham.xlsx"));
    if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File f = fc.getSelectedFile();
    if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) f = new File(f + ".xlsx");
    if (f.exists()
        && ThongBaoDialog.showConfirmDialog(
                this, "Ghi đè tệp đã có?", "Excel", JOptionPane.YES_NO_OPTION)
            != JOptionPane.YES_OPTION) return;
    final File target = f;
    List<Object[]> lines = rowsForExport();
    ban = true;
    buttons();
    feedback("Đang xuất Excel…", MUTED);
    new SwingWorker<Void, Void>() {
      protected Void doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        kho.xuat(target, "Phiếu hủy", EXPORT, lines);
        return null;
      }

      protected void done() {
        ban = false;
        locBang();
        if (!Session.active(session)) return;
        try {
          get();
          feedback("Đã xuất " + lines.size() + " dòng: " + target.getName(), GREEN);
        } catch (Exception e) {
          feedback(
              "Không xuất được Excel: " + (e.getCause() == null ? e : e.getCause()).getMessage(),
              RED);
        }
      }
    }.execute();
  }

  // Form tạo phiếu được giữ trong một cửa sổ; chỉ trừ tồn sau khi giao dịch thành công.
  static final class TaoPhieu extends RoundedPanel {
    private record Pick(TonKho sp, LoHang lo) {}

    final HuyThucPhamPanel parent;
    private DuLieu data;
    private final List<Pick> visible = new ArrayList<>();
    private final List<Dong> ds = new ArrayList<>();
    private final JComboBox<Nguoi> nv = new JComboBox<>();
    private final JTextField lyDo = new JTextField(), tim = new JTextField(), sl = new JTextField();
    private final JComboBox<String> loc =
        new JComboBox<>(new String[] {"Tất cả lô còn tồn", "Đã hết hạn", "Chưa quá hạn"});
    private final JTable lo =
        table(
            new String[] {"Mã lô", "Thực phẩm / ĐVT", "Hạn dùng", "Tồn"},
            new Class<?>[] {String.class, String.class, LocalDate.class, BigDecimal.class},
            new int[] {76, 174, 100, 75},
            -1);
    private final JTable nhap =
        table(
            new String[] {"Mã lô", "Thực phẩm / ĐVT", "SL hủy", "Thiệt hại"},
            new Class<?>[] {String.class, String.class, BigDecimal.class, BigDecimal.class},
            new int[] {76, 185, 82, 128},
            -1,
            3);
    private final JLabel selectedLabel = label("Chọn một lô để nhập số lượng", 14, true, INK),
        available = label(" ", 12, false, MUTED),
        estimate = label("0 đ", 16, true, RED),
        tong = label("0 đ", 24, true, RED),
        count = label("0 lô", 13, false, MUTED),
        error = label(" ", 13, false, RED);
    private final JButton ref = button("Tải lại lô", WHITE, GREEN),
        all = button("Hủy hết lô", WHITE, RED),
        them = button("+ Thêm lô", GREEN, WHITE),
        sua = button("Sửa lô", MINT, GREEN),
        xoa = button("Bỏ lô", WHITE, RED),
        luu = button("Xác nhận hủy", RED, WHITE),
        huy = button("Hủy phiếu", WHITE, INK);
    private JDialog dialog;
    private Pick pick;
    private boolean busy, changing, dirtyAmount, fresh = true;

    TaoPhieu(HuyThucPhamPanel p, DuLieu d) {
      super(20);
      parent = p;
      data = d;
      setBackground(WHITE);
      setBorder(new EmptyBorder(16, 24, 16, 24));
      setLayout(new BorderLayout(0, 12));
      setPreferredSize(new Dimension(1250, 775));
      lo.setRowHeight(32);
      lo.getTableHeader().setPreferredSize(new Dimension(0, 34));
      TableCellRenderer dateRenderer = lo.getDefaultRenderer(LocalDate.class);
      lo.setDefaultRenderer(
          LocalDate.class,
          (tb, val, sel, focus, r, c) -> {
            Component comp = dateRenderer.getTableCellRendererComponent(tb, val, sel, focus, r, c);
            if (val instanceof LocalDate date && date.isBefore(LocalDate.now()))
              comp.setForeground(RED);
            return comp;
          });
      JPanel upper = transparent(new BorderLayout(0, 10));
      JPanel title = transparent(new BorderLayout(0, 4));
      title.add(label("Tạo phiếu hủy thực phẩm", 25, true, INK), BorderLayout.NORTH);
      title.add(
          label(
              "Mã phiếu tự động khi lưu · Chỉ trừ tồn khi xác nhận thành công", 13, false, MUTED));
      upper.add(title, BorderLayout.NORTH);
      JPanel meta = card(12, BG, new BorderLayout(14, 0), 10);
      setControlSize(nv, 295, 36);
      setControlSize(lyDo, 250, 36);
      lyDo.putClientProperty("JTextField.placeholderText", "Ví dụ: Hết hạn, dập hỏng…");
      meta.add(field("Người lập phiếu *", nv), BorderLayout.WEST);
      meta.add(field("Lý do hủy *", lyDo));
      upper.add(meta);
      add(upper, BorderLayout.NORTH);
      JPanel main = transparent(new GridLayout(1, 2, 14, 0));
      JPanel left = card(12, BG, new BorderLayout(0, 9), 12);
      JPanel ltop = transparent(new BorderLayout(0, 8));
      JPanel lt = transparent(new BorderLayout(8, 0));
      lt.add(label("Chọn lô thực phẩm", 19, true, INK));
      setControlSize(ref, 103, 32);
      lt.add(ref, BorderLayout.EAST);
      ltop.add(lt, BorderLayout.NORTH);
      tim.putClientProperty("JTextField.placeholderText", "Tên, mã SP, mã lô, nhà cung cấp…");
      tim.putClientProperty("JTextField.showClearButton", true);
      setControlSize(tim, 140, 34);
      setControlSize(loc, 166, 34);
      JPanel filters = transparent(new BorderLayout(8, 0));
      filters.add(tim);
      filters.add(loc, BorderLayout.EAST);
      ltop.add(filters);
      left.add(ltop, BorderLayout.NORTH);
      left.add(scroll(lo));
      JPanel edit = transparent(new BorderLayout(0, 6));
      JPanel info = transparent(new BorderLayout(0, 3));
      info.add(selectedLabel, BorderLayout.NORTH);
      info.add(available);
      edit.add(info, BorderLayout.NORTH);
      sl.putClientProperty("JTextField.placeholderText", "VD: 1,5");
      setControlSize(sl, 120, 36);
      setControlSize(all, 130, 36);
      JPanel amount = transparent(new BorderLayout(8, 0));
      amount.add(field("Số lượng hủy *", sl));
      amount.add(field(" ", all), BorderLayout.EAST);
      edit.add(amount);
      JPanel opts = transparent(new BorderLayout(10, 0));
      JPanel cost = transparent(new BorderLayout(0, 3));
      cost.add(label("Thiệt hại lô", 12, false, MUTED), BorderLayout.NORTH);
      cost.add(estimate);
      opts.add(cost);
      setControlSize(them, 160, 40);
      opts.add(them, BorderLayout.EAST);
      edit.add(opts, BorderLayout.SOUTH);
      left.add(edit, BorderLayout.SOUTH);
      main.add(left);
      JPanel right = card(12, WHITE, new BorderLayout(0, 9), 12);
      right.setBorder(
          BorderFactory.createCompoundBorder(
              BorderFactory.createLineBorder(LINE), new EmptyBorder(12, 12, 12, 12)));
      JPanel head = transparent(new BorderLayout());
      head.add(label("Danh sách lô sẽ hủy", 19, true, INK));
      head.add(count, BorderLayout.EAST);
      right.add(head, BorderLayout.NORTH);
      right.add(scroll(nhap));
      JPanel rb = transparent(new BorderLayout(8, 0));
      rb.add(label("Chọn lô để sửa hoặc bỏ trước khi lưu.", 12, false, MUTED));
      JPanel ba = transparent(new FlowLayout(FlowLayout.RIGHT, 7, 0));
      setControlSize(sua, 83, 35);
      setControlSize(xoa, 83, 35);
      ba.add(sua);
      ba.add(xoa);
      rb.add(ba, BorderLayout.EAST);
      right.add(rb, BorderLayout.SOUTH);
      main.add(right);
      add(main);
      JPanel foot = transparent(new BorderLayout(0, 5));
      foot.add(error, BorderLayout.NORTH);
      JPanel fb = transparent(new BorderLayout(8, 0));
      fb.setBorder(
          BorderFactory.createCompoundBorder(
              BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(9, 0, 0, 0)));
      JPanel money = transparent(new BorderLayout(0, 3));
      money.add(label("Tổng thiệt hại theo giá nhập", 13, false, MUTED), BorderLayout.NORTH);
      money.add(tong);
      fb.add(money);
      JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
      setControlSize(huy, 120, 45);
      setControlSize(luu, 175, 45);
      actions.add(huy);
      actions.add(luu);
      fb.add(actions, BorderLayout.EAST);
      foot.add(fb);
      add(foot, BorderLayout.SOUTH);
      ((AbstractDocument) sl.getDocument())
          .setDocumentFilter(
              new DocumentFilter() {
                public void insertString(FilterBypass b, int off, String s, AttributeSet a)
                    throws BadLocationException {
                  replace(b, off, 0, s, a);
                }

                public void replace(FilterBypass b, int off, int len, String s, AttributeSet a)
                    throws BadLocationException {
                  String old = b.getDocument().getText(0, b.getDocument().getLength());
                  String next =
                      old.substring(0, off) + (s == null ? "" : s) + old.substring(off + len);
                  if (next.matches("[0-9]{0,9}([.,][0-9]{0,3})?")) b.replace(off, len, s, a);
                  else message("Số lượng chỉ nhận số, tối đa 3 chữ số lẻ.", RED);
                }
              });
      tim.getDocument().addDocumentListener(listener(this::filterLots));
      loc.addActionListener(e -> filterLots());
      sl.getDocument()
          .addDocumentListener(
              listener(
                  () -> {
                    if (!changing) {
                      dirtyAmount = true;
                      calc();
                    }
                  }));
      lo.getSelectionModel()
          .addListSelectionListener(
              e -> {
                if (!changing && !e.getValueIsAdjusting()) chooseRow();
              });
      nhap.getSelectionModel()
          .addListSelectionListener(
              e -> {
                if (!e.getValueIsAdjusting()) buttons();
              });
      all.addActionListener(
          e -> {
            if (pick != null) sl.setText(pick.lo().ton().stripTrailingZeros().toPlainString());
          });
      them.addActionListener(e -> addLot());
      sua.addActionListener(e -> editLot());
      xoa.addActionListener(e -> removeLot());
      ref.addActionListener(e -> refresh());
      nhap.addMouseListener(
          new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
              if (e.getClickCount() == 2 && nhap.rowAtPoint(e.getPoint()) >= 0) editLot();
            }
          });
      huy.addActionListener(e -> cancel());
      luu.addActionListener(e -> confirm());
      employees(null);
      filterLots();
      renderDraft(-1);
    }

    private void message(String s, Color c) {
      error.setText(s);
      error.setForeground(c);
      error.setToolTipText(s);
    }

    private void employees(Nguoi prev) {
      nv.removeAllItems();
      for (Nguoi n : data.nguoi()) nv.addItem(n);
      nv.setSelectedIndex(-1);
      int id = prev == null ? Session.user().nv() : prev.id();
      for (int i = 0; i < nv.getItemCount(); i++)
        if (nv.getItemAt(i).id() == id) nv.setSelectedIndex(i);
    }

    private Pick find(int id) {
      for (TonKho s : data.kho())
        for (LoHang l : s.cacLo()) if (l.id() == id && l.ton().signum() > 0) return new Pick(s, l);
      return null;
    }

    private int draftIndex(int id) {
      for (int i = 0; i < ds.size(); i++) if (ds.get(i).id() == id) return i;
      return -1;
    }

    private void filterLots() {
      if (changing || busy) return;
      int keep = pick == null ? -1 : pick.lo().id();
      changing = true;
      try {
        visible.clear();
        model(lo).setRowCount(0);
        List<Pick> list = new ArrayList<>();
        for (TonKho s : data.kho())
          for (LoHang l : s.cacLo()) {
            if (l.ton().signum() <= 0
                || loc.getSelectedIndex() == 1 && l.soNgay() >= 0
                || loc.getSelectedIndex() == 2 && l.soNgay() < 0
                || !parent.kho.khop(s, l, tim.getText())) continue;
            list.add(new Pick(s, l));
          }
        list.sort(
            Comparator.comparing((Pick x) -> x.lo().han()).thenComparingInt(x -> x.lo().id()));
        int i = 0;
        for (Pick x : list) {
          visible.add(x);
          model(lo)
              .addRow(
                  new Object[] {
                    x.lo().ma(), x.sp().ten() + " / " + x.sp().donVi(), x.lo().han(), x.lo().ton()
                  });
          if (x.lo().id() == keep) lo.setRowSelectionInterval(i, i);
          i++;
        }
      } finally {
        changing = false;
      }
      chooseRow();
    }

    private void chooseRow() {
      int i = selected(lo);
      Pick next = i >= 0 && i < visible.size() ? visible.get(i) : null;
      if (next != null && pick != null && next.lo().id() == pick.lo().id()) {
        pick = next;
        showPick(false);
        return;
      }
      boolean discarded = dirtyAmount && !sl.getText().isBlank();
      pick = next;
      showPick(true);
      if (discarded) message("Số lượng chưa thêm của lô trước không được lưu vào phiếu.", MUTED);
    }

    private void showPick(boolean reset) {
      changing = true;
      try {
        if (pick == null) {
          selectedLabel.setText("Chọn một lô để nhập số lượng");
          available.setText(" ");
          if (reset) sl.setText("");
          them.setText("+ Thêm lô");
        } else {
          LoHang l = pick.lo();
          selectedLabel.setText(l.ma() + " · " + pick.sp().ten());
          selectedLabel.setToolTipText(selectedLabel.getText());
          available.setText(
              "Tồn "
                  + fmt(l.ton())
                  + " "
                  + pick.sp().donVi()
                  + " · "
                  + loss(l.giaNhap())
                  + " / "
                  + pick.sp().donVi()
                  + " · "
                  + l.trangThai());
          available.setToolTipText(available.getText());
          available.setForeground(status(l.trangThai()));
          int ix = draftIndex(l.id());
          them.setText(ix < 0 ? "+ Thêm lô" : "Lưu số lượng");
          if (reset) sl.setText(ix < 0 ? "" : ds.get(ix).sl().stripTrailingZeros().toPlainString());
        }
        if (reset) dirtyAmount = false;
      } finally {
        changing = false;
      }
      calc();
    }

    private void calc() {
      try {
        estimate.setText(
            pick == null
                ? "0 đ"
                : loss(parent.service.taoDong(pick.sp(), pick.lo(), sl.getText()).tien()));
      } catch (IllegalArgumentException e) {
        estimate.setText("0 đ");
      }
      buttons();
    }

    private void addLot() {
      if (busy || !fresh || pick == null) return;
      try {
        Dong d = parent.service.taoDong(pick.sp(), pick.lo(), sl.getText());
        int i = draftIndex(d.id());
        if (i < 0) {
          i = ds.size();
          ds.add(d);
        } else ds.set(i, d);
        dirtyAmount = false;
        renderDraft(i);
        showPick(false);
        message("Đã thêm/cập nhật " + d.ma() + ".", GREEN);
      } catch (IllegalArgumentException e) {
        message(e.getMessage(), RED);
      }
    }

    private void renderDraft(int i) {
      model(nhap).setRowCount(0);
      BigDecimal t = BigDecimal.ZERO;
      for (Dong d : ds) {
        model(nhap).addRow(new Object[] {d.ma(), d.ten() + " / " + d.donVi(), d.sl(), d.tien()});
        t = t.add(d.tien());
      }
      tong.setText(loss(t));
      tong.setToolTipText(tong.getText());
      count.setText(ds.size() + " lô");
      if (i >= 0 && i < ds.size()) nhap.setRowSelectionInterval(i, i);
      buttons();
    }

    private void editLot() {
      int i = selected(nhap);
      if (busy || i < 0 || i >= ds.size()) return;
      Dong d = ds.get(i);
      Pick x = find(d.id());
      if (x == null) {
        message(d.ma() + " đã hết tồn. Bỏ lô khỏi phiếu.", RED);
        return;
      }
      changing = true;
      try {
        tim.setText("");
        loc.setSelectedIndex(0);
        pick = x;
      } finally {
        changing = false;
      }
      filterLots();
      for (int j = 0; j < visible.size(); j++)
        if (visible.get(j).lo().id() == d.id()) {
          lo.setRowSelectionInterval(j, j);
          lo.scrollRectToVisible(lo.getCellRect(j, 0, true));
          break;
        }
      showPick(true);
      sl.requestFocusInWindow();
    }

    private void removeLot() {
      int i = selected(nhap);
      if (busy || i < 0 || i >= ds.size()) return;
      int id = ds.get(i).id();
      ds.remove(i);
      renderDraft(Math.min(i, ds.size() - 1));
      if (pick != null && pick.lo().id() == id) showPick(true);
      message("Đã bỏ lô khỏi phiếu chờ.", MUTED);
    }

    private boolean valid() {
      if (!fresh) {
        message("Cần tải lại lô trước khi lưu.", RED);
        return false;
      }
      if (nv.getSelectedItem() == null) {
        message("Chọn người lập phiếu.", RED);
        return false;
      }
      String reason = lyDo.getText().strip();
      if (reason.isBlank() || reason.length() > 255) {
        message("Lý do hủy bắt buộc, từ 1 đến 255 ký tự.", RED);
        return false;
      }
      if (ds.isEmpty()) {
        message("Thêm ít nhất một lô.", RED);
        return false;
      }
      if (dirtyAmount && !sl.getText().isBlank()) {
        message("Số lượng đang nhập chưa được thêm/lưu vào phiếu.", RED);
        return false;
      }
      for (Dong d : ds) {
        Pick x = find(d.id());
        if (x == null
            || x.lo().ton().compareTo(d.sl()) < 0
            || x.lo().giaNhap().compareTo(d.gia()) != 0) {
          message(d.ma() + " đã thay đổi tồn hoặc giá nhập. Sửa hoặc bỏ lô.", RED);
          return false;
        }
      }
      return true;
    }

    private void buttons() {
      boolean ready = !busy && Session.active(parent.session);
      ref.setEnabled(ready);
      huy.setEnabled(ready);
      nv.setEnabled(ready);
      lyDo.setEnabled(ready);
      tim.setEnabled(ready);
      loc.setEnabled(ready);
      lo.setEnabled(ready);
      nhap.setEnabled(ready);
      sl.setEnabled(ready && pick != null && fresh);
      all.setEnabled(sl.isEnabled());
      them.setEnabled(sl.isEnabled());
      sua.setEnabled(ready && selected(nhap) >= 0);
      xoa.setEnabled(sua.isEnabled());
      luu.setEnabled(ready && fresh && !ds.isEmpty());
    }

    private void refresh() {
      if (busy || !Session.active(parent.session)) return;
      busy = true;
      buttons();
      message("Đang tải lại lô…", MUTED);
      new SwingWorker<DuLieu, Void>() {
        protected DuLieu doInBackground() throws Exception {
          if (!Session.active(parent.session)) throw new SecurityException("Phiên đã kết thúc.");
          return parent.service.tai();
        }

        protected void done() {
          try {
            if (!Session.active(parent.session)) return;
            Nguoi n = (Nguoi) nv.getSelectedItem();
            data = get();
            employees(n);
            fresh = true;
            message("Đã tải lại tồn. Kiểm tra lại số lượng các lô trong phiếu.", MUTED);
          } catch (Exception e) {
            fresh = false;
            message(
                "Không tải được lô: " + (e.getCause() == null ? e : e.getCause()).getMessage(),
                RED);
          } finally {
            busy = false;
            filterLots();
            buttons();
          }
        }
      }.execute();
    }

    private void confirm() {
      if (busy || !Session.active(parent.session) || !valid()) return;
      String msg =
          ds.size()
              + " lô · "
              + tong.getText()
              + "\nPhiếu hủy được lưu sẽ trừ tồn kho và không sửa/xóa trực tiếp.";
      if (ThongBaoDialog.showConfirmDialog(
              this, msg, "Xác nhận hủy thực phẩm", JOptionPane.YES_NO_OPTION)
          == JOptionPane.YES_OPTION) save();
    }

    private void save() {
      if (busy || !Session.active(parent.session) || !valid()) return;
      Nguoi who = (Nguoi) nv.getSelectedItem();
      String reason = lyDo.getText().strip();
      List<Dong> copy = List.copyOf(ds);
      busy = true;
      buttons();
      message("Đang lưu phiếu hủy…", MUTED);
      new SwingWorker<Integer, Void>() {
        protected Integer doInBackground() throws Exception {
          if (!Session.active(parent.session)) throw new SecurityException("Phiên đã kết thúc.");
          return parent.service.luu(who, reason, copy);
        }

        protected void done() {
          try {
            int id = get();
            if (dialog != null) dialog.dispose();
            parent.load(id);
          } catch (Exception e) {
            busy = false;
            fresh = false;
            buttons();
            Throwable cause = e.getCause() == null ? e : e.getCause();
            message("Không lưu được: " + cause.getMessage() + " · Tải lại lô để kiểm tra.", RED);
          }
        }
      }.execute();
    }

    private void cancel() {
      if (busy) return;
      if (ds.isEmpty() && lyDo.getText().isBlank() && !dirtyAmount
          || ThongBaoDialog.showConfirmDialog(
                  this, "Bỏ phiếu hủy chưa lưu?", "Xác nhận", JOptionPane.YES_NO_OPTION)
              == JOptionPane.YES_OPTION) {
        if (dialog != null) dialog.dispose();
      }
    }

    void mo() {
      dialog = makeDialog(parent, "Tạo phiếu hủy", this);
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
      showModal(parent, dialog);
    }
  }
}
