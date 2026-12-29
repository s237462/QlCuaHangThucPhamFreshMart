package view;

import static view.QuanLyNhapHangPanel.*;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import javax.swing.text.*;
import model.HanSuDung;
import service.CaiDatService;
import service.HanSuDungService;
import service.KhoHangService;
import util.PhanQuyen;
import util.Session;

@SuppressWarnings("serial")
public class HanSuDungPanel extends JPanel {
  private static final String[] COT = {
    "Mã lô",
    "Thực phẩm",
    "ĐVT",
    "Còn lại",
    "Hạn dùng",
    "Số ngày",
    "Cảnh báo",
    "Giá bán gốc",
    "Giảm lô (%)",
    "Giá theo lô"
  };
  private static final Class<?>[] TYPES = {
    String.class,
    String.class,
    String.class,
    BigDecimal.class,
    LocalDate.class,
    Integer.class,
    String.class,
    BigDecimal.class,
    BigDecimal.class,
    BigDecimal.class
  };
  private static final String[] TT = {
    "Tất cả hạn dùng",
    "Đã hết hạn",
    "Hết hạn hôm nay",
    "Cần xử lý",
    "Sắp hết hạn",
    "Còn hạn",
    "Trong ngưỡng cảnh báo"
  };
  private static final String[] GIAM = {"Tất cả mức giảm", "Đang có mức giảm", "Chưa giảm"};
  private final HanSuDungService service = new HanSuDungService();
  private final Session session = Session.get();
  private final boolean admin = PhanQuyen.quanLy();
  private List<HanSuDung> ds = List.of();
  private final List<HanSuDung> hienThi = new ArrayList<>();
  private final List<Object[]> dong = new ArrayList<>();
  private final JLabel summary = label("Chưa tải dữ liệu", 14, false, MUTED);
  private final JLabel dem = label("0 lô còn tồn", 14, true, INK);
  private final JLabel quyTac = label("", 12, false, MUTED);
  private final JLabel tin = label(" ", 13, false, MUTED);
  private final JTextField tim = new JTextField();
  private final JComboBox<String> danhMuc = new JComboBox<>(new String[] {"Tất cả danh mục"}),
      nhom = new JComboBox<>(GIAM),
      tt = new JComboBox<>(TT);
  private final JButton tai = button("Tải lại", WHITE, GREEN),
      xuat = button("Xuất Excel", GREEN, WHITE),
      boLoc = button("Bỏ lọc", WHITE, INK),
      xem = button("Xem chi tiết", WHITE, GREEN),
      giam = button("Đặt mức giảm", GREEN, WHITE),
      go = button("Gỡ giảm giá", WHITE, RED);
  private final JTable bang = taoBang();
  private boolean dangTai, changing, daTai, loiTai;

  public HanSuDungPanel() {
    super(new BorderLayout());
    setBackground(BG);
    JPanel page = new Page();
    page.setOpaque(false);
    page.setLayout(new BorderLayout(0, 12));
    page.setBorder(new EmptyBorder(18, 20, 12, 20));
    JScrollPane outer = new JScrollPane(page);
    outer.setBorder(null);
    outer.getViewport().setBackground(BG);
    outer.getVerticalScrollBar().setUnitIncrement(28);
    add(outer);
    JPanel title = transparent(new BorderLayout(0, 4));
    title.add(label("Theo dõi hạn sử dụng", 25, true, INK), BorderLayout.NORTH);
    title.add(summary);
    JPanel top = transparent(new BorderLayout(8, 0));
    top.add(title);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
    tai.setPreferredSize(new Dimension(110, 43));
    xuat.setPreferredSize(new Dimension(132, 43));
    actions.add(tai);
    if (admin) actions.add(xuat);
    top.add(actions, BorderLayout.EAST);
    page.add(top, BorderLayout.NORTH);

    JPanel body = transparent(new BorderLayout(0, 12));
    JPanel filter = card(16, WHITE, new BorderLayout(), 14);
    tim.putClientProperty("JTextField.showClearButton", true);
    tim.putClientProperty("JTextField.placeholderText", "Tên, mã SP, mã lô, nhà cung cấp…");
    tim.setPreferredSize(new Dimension(170, 39));
    tim.setFont(font(14, false));
    JPanel controls = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    danhMuc.setPreferredSize(new Dimension(157, 39));
    tt.setPreferredSize(new Dimension(185, 39));
    nhom.setPreferredSize(new Dimension(153, 39));
    boLoc.setPreferredSize(new Dimension(82, 39));
    controls.add(field("Danh mục", danhMuc));
    controls.add(field("Hạn sử dụng", tt));
    controls.add(field("Mức giảm", nhom));
    controls.add(field(" ", boLoc));
    filter.add(new FilterRow(field("Tìm kiếm", tim), controls));
    body.add(filter, BorderLayout.NORTH);

    JPanel list = card(16, WHITE, new BorderLayout(0, 12), 14);
    JPanel heading = transparent(new BorderLayout());
    heading.add(label("Các lô còn tồn", 17, true, INK));
    heading.add(
        label("Giá theo lô, chưa tính khuyến mãi sản phẩm", 12, false, MUTED), BorderLayout.EAST);
    list.add(heading, BorderLayout.NORTH);
    list.add(cuon(bang));
    JPanel footer = transparent(new BorderLayout(12, 0));
    footer.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    JPanel counts = transparent(new BorderLayout(0, 3));
    counts.add(dem, BorderLayout.NORTH);
    counts.add(quyTac);
    footer.add(counts);
    JPanel buttons = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    xem.setPreferredSize(new Dimension(126, 43));
    giam.setPreferredSize(new Dimension(136, 43));
    go.setPreferredSize(new Dimension(120, 43));
    buttons.add(xem);
    if (admin) {
      buttons.add(go);
      buttons.add(giam);
    }
    footer.add(buttons, BorderLayout.EAST);
    list.add(footer, BorderLayout.SOUTH);
    body.add(list);
    page.add(body);
    page.add(tin, BorderLayout.SOUTH);

    tim.getDocument().addDocumentListener(listener(this::locBang));
    danhMuc.addActionListener(e -> locBang());
    nhom.addActionListener(e -> locBang());
    tt.addActionListener(e -> locBang());
    tai.addActionListener(e -> taiDuLieu());
    boLoc.addActionListener(
        e -> {
          resetFilters();
          locBang();
        });
    xem.addActionListener(e -> chiTiet());
    giam.addActionListener(e -> doi(false));
    go.addActionListener(e -> doi(true));
    xuat.addActionListener(e -> excel());
    addHierarchyListener(
        e -> {
          if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
            taiDuLieu();
        });
    locBang();
  }

  private static final class Page extends JPanel implements Scrollable {
    public Dimension getPreferredSize() {
      return new Dimension(740, 700);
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
      return getParent() instanceof JViewport v && v.getWidth() >= 740;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= 700;
    }
  }

  private static final class FilterRow extends JPanel {
    final JPanel search, controls;

    FilterRow(JPanel a, JPanel b) {
      search = a;
      controls = b;
      setLayout(null);
      setOpaque(false);
      add(a);
      add(b);
      addComponentListener(
          new ComponentAdapter() {
            public void componentResized(ComponentEvent e) {
              revalidate();
            }
          });
    }

    private int available() {
      if (getParent() != null && getParent().getWidth() > 0) {
        Insets i = getParent().getInsets();
        return getParent().getWidth() - i.left - i.right;
      }
      return getWidth();
    }

    private boolean compact(int width) {
      return width > 0 && width < controls.getPreferredSize().width + 195;
    }

    public Dimension getPreferredSize() {
      Dimension a = search.getPreferredSize(), b = controls.getPreferredSize();
      return new Dimension(
          a.width + b.width + 10,
          compact(available()) ? a.height + b.height + 8 : Math.max(a.height, b.height));
    }

    public void doLayout() {
      int w = getWidth(), h = getHeight();
      Dimension a = search.getPreferredSize(), b = controls.getPreferredSize();
      FlowLayout flow = (FlowLayout) controls.getLayout();
      if (compact(w)) {
        flow.setAlignment(FlowLayout.LEFT);
        search.setBounds(0, 0, w, a.height);
        controls.setBounds(0, a.height + 8, w, b.height);
      } else {
        flow.setAlignment(FlowLayout.RIGHT);
        search.setBounds(0, 0, Math.max(0, w - b.width - 10), h);
        controls.setBounds(Math.max(0, w - b.width), 0, b.width, h);
      }
    }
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

  static String fmt(Object v) {
    if (v instanceof LocalDate d) return NGAY.format(d);
    if (v instanceof Number n) {
      NumberFormat f = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
      f.setMaximumFractionDigits(3);
      return f.format(n);
    }
    return v == null || v.toString().isBlank() ? "—" : v.toString();
  }

  private static String days(int n) {
    return n < 0 ? "Quá " + (-(long) n) + " ngày" : n == 0 ? "Hôm nay" : n + " ngày";
  }

  private static Color statusColor(String s) {
    return switch (s) {
      case "Còn hạn" -> GREEN;
      case "Sắp hết hạn", "Cần xử lý" -> GOLD;
      default -> RED;
    };
  }

  private static boolean sellable(HanSuDung l) {
    return l.dangBan() && l.ngay() >= 0 && l.ton().signum() > 0;
  }

  private JTable taoBang() {
    JTable t =
        new JTable(
            new DefaultTableModel(COT, 0) {
              public boolean isCellEditable(int r, int c) {
                return false;
              }

              public Class<?> getColumnClass(int c) {
                return TYPES[c];
              }
            });
    t.setRowHeight(48);
    t.setShowGrid(false);
    t.setIntercellSpacing(new Dimension(0, 0));
    t.setFillsViewportHeight(true);
    t.setFont(font(14, false));
    t.setBackground(WHITE);
    t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    t.setSelectionForeground(INK);
    t.setSelectionBackground(MINT);
    t.setAutoCreateRowSorter(true);
    t.getTableHeader().setReorderingAllowed(false);
    t.getTableHeader().setPreferredSize(new Dimension(0, 42));
    TableCellRenderer old = t.getTableHeader().getDefaultRenderer();
    t.getTableHeader()
        .setDefaultRenderer(
            (table, v, sel, focus, row, c) -> {
              Component com = old.getTableCellRendererComponent(table, v, sel, focus, row, c);
              if (com instanceof JLabel l) {
                l.setOpaque(true);
                l.setFont(font(13, true));
                l.setForeground(INK);
                l.setBackground(new Color(0xedf5f1));
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                l.setHorizontalAlignment(SwingConstants.LEFT);
              }
              return com;
            });
    int[] widths = {76, 166, 55, 78, 108, 103, 143, 112, 110, 122};
    for (int i = 0; i < widths.length; i++) {
      TableColumn c = t.getColumnModel().getColumn(i);
      c.setPreferredWidth(widths[i]);
      c.setMinWidth(Math.max(50, widths[i] - 10));
    }
    DefaultTableCellRenderer r =
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            int c = t.convertColumnIndexToModel(col);
            String text =
                c == 9 && v == null
                    ? "Không bán"
                    : c == 5 && v instanceof Integer n
                        ? days(n)
                        : c == 7 || c == 9
                            ? v instanceof BigDecimal money ? tien(money) : fmt(v)
                            : c == 8 && v instanceof BigDecimal ? fmt(v) + "%" : fmt(v);
            super.getTableCellRendererComponent(t, text, sel, false, row, col);
            putClientProperty("html.disable", true);
            setBackground(sel ? MINT : WHITE);
            setFont(font(14, c == 0 || c == 1 || c == 6 || c == 9));
            setForeground(
                c == 6
                    ? statusColor(fmt(v))
                    : c == 9
                        ? (v == null ? RED : GREEN)
                        : c == 0 ? GREEN : c == 5 && v instanceof Integer n && n <= 0 ? RED : INK);
            setHorizontalAlignment(c == 3 || c == 7 || c == 8 || c == 9 ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 8, 0, 8)));
            setToolTipText(text);
            return this;
          }
        };
    for (Class<?> c : TYPES) t.setDefaultRenderer(c, r);
    t.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) capNhatNut();
            });
    t.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && t.rowAtPoint(e.getPoint()) >= 0) chiTiet();
          }
        });
    return t;
  }

  private JScrollPane cuon(JTable t) {
    JScrollPane s =
        new JScrollPane(t) {
          public void doLayout() {
            int w = 0;
            for (int i = 0; i < t.getColumnCount(); i++)
              w += t.getColumnModel().getColumn(i).getPreferredWidth();
            int actual =
                getWidth()
                    - (getVerticalScrollBar().isVisible()
                        ? getVerticalScrollBar().getPreferredSize().width
                        : 0);
            int mode =
                actual > 0 && actual < w ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS;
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

  private HanSuDung chon() {
    if (bang == null) return null;
    int r = bang.getSelectedRow();
    if (r < 0) return null;
    int i = bang.convertRowIndexToModel(r);
    return i >= 0 && i < hienThi.size() ? hienThi.get(i) : null;
  }

  private void capNhatNut() {
    HanSuDung lo = chon();
    boolean ready = !dangTai && Session.active(session);
    xem.setEnabled(ready && lo != null);
    giam.setEnabled(ready && admin && lo != null && lo.choGiam());
    go.setEnabled(ready && admin && lo != null && lo.giam().signum() > 0);
    tai.setEnabled(ready);
    boLoc.setEnabled(ready);
    xuat.setEnabled(ready && admin && !dong.isEmpty());
  }

  private void feedback(String s, Color c) {
    tin.setText(s);
    tin.setForeground(c);
    tin.setToolTipText(s);
  }

  private void resetFilters() {
    changing = true;
    try {
      tim.setText("");
      danhMuc.setSelectedIndex(0);
      nhom.setSelectedIndex(0);
      tt.setSelectedIndex(0);
    } finally {
      changing = false;
    }
  }

  void locTuTongQuan(String s) {
    resetFilters();
    tt.setSelectedItem(s);
    locBang();
  }

  public void taiDuLieu() {
    xuLy(null, null);
  }

  private void xuLy(HanSuDung lo, BigDecimal muc) {
    if (dangTai || !Session.active(session)) return;
    if (lo != null && !admin) return;
    dangTai = true;
    loiTai = false;
    feedback(lo == null ? "Đang tải hạn sử dụng…" : "Đang lưu mức giảm…", MUTED);
    capNhatNut();
    new SwingWorker<List<HanSuDung>, Void>() {
      boolean daLuu;
      String loiGhi;

      protected List<HanSuDung> doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        if (lo != null) {
          try {
            service.luu(lo, muc);
            daLuu = true;
          } catch (Exception e) {
            loiGhi = Objects.toString(e.getMessage(), "Không thể lưu mức giảm.");
          }
        }
        return service.tai();
      }

      protected void done() {
        try {
          if (!Session.active(session)) {
            ds = List.of();
            daTai = false;
            return;
          }
          ds = List.copyOf(get());
          daTai = true;
          changing = true;
          String prev = Objects.toString(danhMuc.getSelectedItem(), "Tất cả danh mục");
          TreeSet<String> cats = new TreeSet<>();
          for (HanSuDung l : ds)
            if (l.danhMuc() != null && !l.danhMuc().isBlank()) cats.add(l.danhMuc());
          danhMuc.removeAllItems();
          danhMuc.addItem("Tất cả danh mục");
          for (String c : cats) danhMuc.addItem(c);
          danhMuc.setSelectedItem(prev);
          if (danhMuc.getSelectedIndex() < 0) danhMuc.setSelectedIndex(0);
        } catch (Exception e) {
          daTai = false;
          loiTai = true;
          ds = List.of();
          Throwable cause = e.getCause() == null ? e : e.getCause();
          feedback(
              (daLuu
                      ? "Đã lưu nhưng không tải lại được: "
                      : loiGhi != null
                          ? "Không lưu được: " + loiGhi + " · Lỗi tải lại: "
                          : "Không tải được hạn sử dụng: ")
                  + Objects.toString(cause.getMessage(), "Kiểm tra kết nối."),
              RED);
        } finally {
          changing = false;
          dangTai = false;
          locBang();
          if (!loiTai && Session.active(session)) {
            if (loiGhi != null) feedback("Không lưu được: " + loiGhi, RED);
            else if (daLuu) {
              feedback("Đã lưu " + lo.maLo() + " · mức giảm " + fmt(muc) + "%.", GREEN);
              selectId(lo.id());
            }
          }
        }
      }
    }.execute();
  }

  private void selectId(int id) {
    for (int i = 0; i < hienThi.size(); i++)
      if (hienThi.get(i).id() == id) {
        int r = bang.convertRowIndexToView(i);
        bang.setRowSelectionInterval(r, r);
        bang.scrollRectToVisible(bang.getCellRect(r, 0, true));
        break;
      }
  }

  private void locBang() {
    if (dangTai || changing) return;
    if (!Session.active(session)) {
      ds = List.of();
      daTai = false;
    }
    DefaultTableModel m = (DefaultTableModel) bang.getModel();
    m.setRowCount(0);
    dong.clear();
    hienThi.clear();
    int canhBao = CaiDatService.hienTai().canhBao(), khanCap = CaiDatService.hienTai().khanCap();
    int[] counts = new int[5];
    for (HanSuDung l : ds) {
      for (int i = 0; i < 5; i++) if (TT[i + 1].equals(l.trangThai())) counts[i]++;
      if (danhMuc.getSelectedIndex() > 0 && !Objects.equals(l.danhMuc(), danhMuc.getSelectedItem()))
        continue;
      if (!service.khop(l, tim.getText())) continue;
      if (nhom.getSelectedIndex() == 1 && l.giam().signum() == 0
          || nhom.getSelectedIndex() == 2 && l.giam().signum() != 0) continue;
      if (tt.getSelectedIndex() == 6) {
        if (l.ngay() < 0 || l.ngay() > canhBao) continue;
      } else if (tt.getSelectedIndex() > 0 && !l.trangThai().equals(tt.getSelectedItem())) continue;
      BigDecimal price = sellable(l) ? l.giaSauGiam(l.giam()) : null;
      Object[] row = {
        l.maLo(),
        l.ten(),
        l.donVi(),
        l.ton(),
        l.han(),
        l.ngay(),
        l.trangThai(),
        l.gia(),
        l.giam(),
        price
      };
      hienThi.add(l);
      Object[] excel = row.clone();
      if (price == null) excel[9] = "Không bán";
      dong.add(excel);
      m.addRow(row);
    }
    summary.setText(
        daTai
            ? ds.size()
                + " lô  ·  "
                + counts[0]
                + " hết hạn  ·  "
                + counts[1]
                + " hôm nay  ·  "
                + counts[2]
                + " cần xử lý  ·  "
                + counts[3]
                + " sắp hết  ·  "
                + counts[4]
                + " còn hạn"
            : loiTai ? "Không tải được dữ liệu" : "Chưa tải dữ liệu");
    summary.setToolTipText(summary.getText());
    dem.setText(hienThi.size() + " / " + ds.size() + " lô còn tồn");
    quyTac.setText("Giảm lô trong 0–" + canhBao + " ngày · Cần xử lý: 1–" + khanCap + " ngày");
    if (!loiTai && daTai)
      feedback(
          hienThi.isEmpty()
              ? "Không có lô phù hợp. Thử bỏ lọc."
              : "Nhấp đúp một dòng để xem chi tiết lô.",
          MUTED);
    capNhatNut();
  }

  private static JPanel metric(String title, String val, Color color) {
    JPanel p = transparent(new BorderLayout(0, 4));
    p.add(label(title, 13, false, MUTED), BorderLayout.NORTH);
    JLabel data = label(val, 16, true, color);
    data.setToolTipText(val);
    p.add(data);
    return p;
  }

  private static String productTitle(HanSuDung l) {
    return l.maLo() + " · " + l.ten();
  }

  private static String priceText(HanSuDung l, BigDecimal muc) {
    return sellable(l) ? tien(l.giaSauGiam(muc)) + " / " + l.donVi() : "Không bán";
  }

  private JPanel detailContent(HanSuDung l) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 15), 22);
    root.setPreferredSize(new Dimension(880, 510));
    JPanel top = transparent(new BorderLayout(0, 4));
    top.add(label("Chi tiết hạn sử dụng", 24, true, INK), BorderLayout.NORTH);
    top.add(label(productTitle(l) + " · " + l.maSanPham(), 16, true, GREEN));
    root.add(top, BorderLayout.NORTH);
    JPanel center = transparent(new BorderLayout(0, 12));
    JPanel stats = card(14, BG, new GridLayout(1, 3, 12, 0), 14);
    stats.add(metric("Còn lại", fmt(l.ton()) + " " + l.donVi(), INK));
    stats.add(metric("Hạn dùng", fmt(l.han()), INK));
    stats.add(
        metric(
            "Tình trạng HSD", l.trangThai() + " · " + days(l.ngay()), statusColor(l.trangThai())));
    center.add(stats, BorderLayout.NORTH);
    JPanel grid = transparent(new GridLayout(1, 2, 14, 0));
    JPanel a = card(14, BG, new GridLayout(0, 1, 0, 8), 14);
    a.add(label("Thông tin lô", 17, true, INK));
    a.add(metric("Danh mục", fmt(l.danhMuc()), INK));
    a.add(metric("Nhà cung cấp", fmt(l.nhaCungCap()), INK));
    a.add(metric("Mã lô nhà sản xuất", fmt(l.maNSX()), INK));
    grid.add(a);
    JPanel b = card(14, BG, new GridLayout(0, 1, 0, 8), 14);
    b.add(label("Giá bán theo lô", 17, true, INK));
    b.add(metric("Giá bán gốc", tien(l.gia()) + " / " + l.donVi(), INK));
    b.add(metric("Mức giảm của lô", fmt(l.giam()) + "%", INK));
    b.add(metric("Giá theo lô", priceText(l, l.giam()), sellable(l) ? GREEN : RED));
    grid.add(b);
    center.add(grid);
    root.add(center);
    JPanel bottom = transparent(new BorderLayout(10, 0));
    JLabel note =
        label(
            !sellable(l)
                ? "Lô không được bán: hết hạn hoặc sản phẩm ngừng bán."
                : "Giá theo lô chưa tính khuyến mãi sản phẩm.",
            13,
            false,
            !sellable(l) ? RED : MUTED);
    bottom.add(note);
    JButton close = button("Đóng", WHITE, GREEN);
    close.setPreferredSize(new Dimension(110, 42));
    root.putClientProperty("close", close);
    bottom.add(close, BorderLayout.EAST);
    root.add(bottom, BorderLayout.SOUTH);
    return root;
  }

  private void chiTiet() {
    HanSuDung l = chon();
    if (dangTai || l == null || !Session.active(session)) return;
    JPanel content = detailContent(l);
    JDialog d = makeDialog(this, "Chi tiết " + l.maLo(), content);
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

  // Form nhập mức giảm có xem trước; không mở thêm hộp xác nhận chồng lên cửa sổ.
  private JPanel discountContent(HanSuDung l, boolean remove) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 14), 22);
    root.setPreferredSize(new Dimension(850, 520));
    JPanel top = transparent(new BorderLayout(0, 5));
    top.add(
        label(remove ? "Gỡ giảm giá lô" : "Đặt mức giảm giá lô", 24, true, INK),
        BorderLayout.NORTH);
    top.add(label(productTitle(l) + " / " + l.donVi(), 16, true, GREEN));
    root.add(top, BorderLayout.NORTH);
    JPanel center = transparent(new BorderLayout(0, 14));
    JPanel info = card(14, BG, new GridLayout(1, 3, 10, 0), 14);
    info.add(metric("Hạn dùng", fmt(l.han()), INK));
    info.add(metric("Thời gian", days(l.ngay()), statusColor(l.trangThai())));
    info.add(metric("Mức giảm hiện tại", fmt(l.giam()) + "%", INK));
    center.add(info, BorderLayout.NORTH);
    JPanel edit = transparent(new BorderLayout(0, 10));
    JTextField amount =
        new JTextField(
            remove
                ? "0"
                : l.giam().signum() == 0
                    ? ""
                    : l.giam().stripTrailingZeros().toPlainString().replace('.', ','));
    amount.setFont(font(18, true));
    amount.setPreferredSize(new Dimension(150, 43));
    amount.putClientProperty("JTextField.placeholderText", "VD: 15 hoặc 12,5");
    amount.setEditable(!remove);
    ((AbstractDocument) amount.getDocument())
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
                if (next.matches("[0-9]{0,3}([.,][0-9]{0,2})?")) b.replace(off, len, s, a);
              }
            });
    edit.add(
        field(remove ? "Mức giảm sau khi gỡ (%)" : "Mức giảm mới (%) *", amount),
        BorderLayout.NORTH);
    JPanel prices = card(14, BG, new GridLayout(1, 2, 16, 0), 16);
    prices.add(metric("Giá bán gốc", tien(l.gia()) + " / " + l.donVi(), INK));
    JPanel result = transparent(new BorderLayout(0, 4));
    result.add(label("Giá theo lô sau thay đổi", 13, false, MUTED), BorderLayout.NORTH);
    JLabel preview = label("—", 24, true, GREEN);
    result.add(preview);
    prices.add(result);
    edit.add(prices);
    JPanel notes = transparent(new BorderLayout(0, 4));
    JLabel err = label(" ", 13, false, RED);
    notes.add(err, BorderLayout.NORTH);
    notes.add(
        label(
            "Không cộng dồn mức giảm chương trình khuyến mãi với mức giảm lô.", 12, false, MUTED));
    edit.add(notes, BorderLayout.SOUTH);
    center.add(edit);
    root.add(center);
    JPanel footer = transparent(new BorderLayout(10, 0));
    footer.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    footer.add(
        label(
            remove
                ? "Gỡ mức giảm hiện tại, không thay đổi số tồn."
                : "Mức giảm > 0 và tối đa 100%, tối đa 2 chữ số lẻ.",
            13,
            false,
            MUTED));
    JPanel btn = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    JButton cancel = button("Hủy", WHITE, INK),
        save = button(remove ? "Xác nhận gỡ" : "Lưu mức giảm", GREEN, WHITE);
    cancel.setPreferredSize(new Dimension(100, 43));
    save.setPreferredSize(new Dimension(150, 43));
    btn.add(cancel);
    btn.add(save);
    footer.add(btn, BorderLayout.EAST);
    root.add(footer, BorderLayout.SOUTH);
    Runnable refresh =
        () -> {
          try {
            BigDecimal m = remove ? BigDecimal.ZERO : service.docMuc(amount.getText());
            if (!remove && !l.choGiam())
              throw new IllegalArgumentException("Lô không còn đủ điều kiện giảm.");
            preview.setText(priceText(l, m));
            preview.setForeground(sellable(l) ? GREEN : RED);
            err.setText(m.compareTo(l.giam()) == 0 ? "Mức giảm không thay đổi." : " ");
            save.setEnabled(m.compareTo(l.giam()) != 0 && admin && Session.active(session));
          } catch (IllegalArgumentException ex) {
            preview.setText("—");
            err.setText(
                amount.getText().isBlank() ? "Nhập mức giảm để xem giá mới." : ex.getMessage());
            save.setEnabled(false);
          }
        };
    amount.getDocument().addDocumentListener(listener(refresh));
    refresh.run();
    root.putClientProperty("amount", amount);
    root.putClientProperty("preview", preview);
    root.putClientProperty("error", err);
    root.putClientProperty("cancel", cancel);
    root.putClientProperty("save", save);
    return root;
  }

  private void doi(boolean remove) {
    HanSuDung l = chon();
    if (!admin
        || dangTai
        || !Session.active(session)
        || l == null
        || (!remove && !l.choGiam())
        || (remove && l.giam().signum() == 0)) return;
    JPanel content = discountContent(l, remove);
    JDialog d = makeDialog(this, remove ? "Gỡ giảm giá" : "Giảm giá lô", content);
    JButton cancel = (JButton) content.getClientProperty("cancel"),
        save = (JButton) content.getClientProperty("save");
    JTextField amount = (JTextField) content.getClientProperty("amount");
    cancel.addActionListener(e -> d.dispose());
    save.addActionListener(
        e -> {
          try {
            BigDecimal m = remove ? BigDecimal.ZERO : service.docMuc(amount.getText());
            d.dispose();
            xuLy(l, m);
          } catch (IllegalArgumentException ex) {
            ((JLabel) content.getClientProperty("error")).setText(ex.getMessage());
          }
        });
    d.getRootPane().setDefaultButton(save);
    d.getRootPane()
        .registerKeyboardAction(
            e -> d.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    showModal(this, d);
  }

  private List<Object[]> rowsForExport() {
    List<Object[]> result = new ArrayList<>();
    for (int i = 0; i < bang.getRowCount(); i++)
      result.add(dong.get(bang.convertRowIndexToModel(i)).clone());
    return result;
  }

  private void excel() {
    if (!admin || dangTai || !Session.active(session) || dong.isEmpty()) return;
    JFileChooser fc = new JFileChooser();
    fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
    fc.setSelectedFile(new File("HanSuDung.xlsx"));
    if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File f = fc.getSelectedFile();
    if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) f = new File(f + ".xlsx");
    if (f.exists()
        && ThongBaoDialog.showConfirmDialog(
                this, "Ghi đè tệp đã có?", "Excel", JOptionPane.YES_NO_OPTION)
            != JOptionPane.YES_OPTION) return;
    final File target = f;
    List<Object[]> rows = rowsForExport();
    dangTai = true;
    capNhatNut();
    feedback("Đang xuất Excel…", MUTED);
    new SwingWorker<Void, Void>() {
      protected Void doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        new KhoHangService().xuat(target, "Hạn sử dụng", COT, rows);
        return null;
      }

      protected void done() {
        dangTai = false;
        locBang();
        if (!Session.active(session)) return;
        try {
          get();
          feedback("Đã xuất " + rows.size() + " dòng: " + target.getName(), GREEN);
        } catch (Exception e) {
          Throwable cause = e.getCause() == null ? e : e.getCause();
          feedback("Không xuất được Excel: " + cause.getMessage(), RED);
        }
      }
    }.execute();
  }
}
