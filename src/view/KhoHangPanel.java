package view;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import model.*;
import service.KhoHangService;
import util.PhanQuyen;
import util.Session;

@SuppressWarnings("serial")
public class KhoHangPanel extends JPanel {
  private static final Color GREEN = new Color(0x087655),
      INK = new Color(0x193c34),
      BG = new Color(0xf0f5f3),
      WHITE = Color.WHITE,
      MUTED = new Color(0x607671),
      MINT = new Color(0xe5f5ed),
      LINE = new Color(0xdfe9e4),
      RED = new Color(0xad3d3d),
      GOLD = new Color(0xa56817);
  private static final String[] SP = {
    "Mã SP",
    "Thực phẩm",
    "Danh mục",
    "ĐVT",
    "Tồn thực tế",
    "Có thể bán",
    "Tối thiểu",
    "Giá trị tồn (đ)",
    "Trạng thái"
  };
  private static final String[] LO = {
    "Mã lô",
    "Thực phẩm",
    "Mã lô NSX",
    "Ngày nhập",
    "Hạn dùng",
    "ĐVT",
    "Còn lại",
    "Giá trị tồn (đ)",
    "Số ngày còn lại",
    "Tình trạng HSD"
  };
  private static final Class<?>[] SP_TYPES = {
    String.class,
    String.class,
    String.class,
    String.class,
    BigDecimal.class,
    BigDecimal.class,
    BigDecimal.class,
    BigDecimal.class,
    String.class
  };
  private static final Class<?>[] LO_TYPES = {
    String.class,
    String.class,
    String.class,
    LocalDate.class,
    LocalDate.class,
    String.class,
    BigDecimal.class,
    BigDecimal.class,
    Integer.class,
    String.class
  };
  private static final String[] TT = {
    "Tất cả trạng thái",
    "Còn hàng",
    "Sắp hết hàng",
    "Hết hàng",
    "Không thể bán",
    "Ngừng bán",
    "Kiểm tra tồn"
  };
  private static final String[] HAN = {
    "Tất cả hạn dùng", "Còn hạn", "Sắp hết hạn", "Cần xử lý", "Đã hết hạn"
  };
  private static final String[] TON_LO = {"Tất cả lô", "Còn tồn", "Hết tồn", "Tồn âm"};
  private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy"),
      GIO = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");
  private final Session session = Session.get();
  private final boolean admin = PhanQuyen.quanLy();
  private final KhoHangService service = new KhoHangService();
  private List<TonKho> ds = List.of();
  private final List<Object[]> dong = new ArrayList<>();
  private final List<TonKho> spChon = new ArrayList<>();
  private final List<LoHang> loChon = new ArrayList<>();
  private final JLabel thongKe = label("Đang chờ dữ liệu", 13, false, MUTED);
  private final JLabel dem = label("0 mặt hàng", 14, true, INK),
      total = label("0 đ", 24, true, GREEN);
  private final JLabel tin = label(" ", 13, false, MUTED), scopeLabel = label("", 13, true, GREEN);
  private final JTextField tim = new JTextField();
  private final JComboBox<String> nhom = new JComboBox<>(),
      tt = new JComboBox<>(TT),
      tonLo = new JComboBox<>(TON_LO);
  private final JButton tai = button("Tải lại", WHITE, GREEN),
      xem = button("Xem các lô", MINT, GREEN),
      xuat = button("Xuất Excel", GREEN, WHITE),
      boLoc = button("Bỏ lọc", WHITE, INK),
      boSP = button("×", WHITE, GREEN);
  private final JPanel scopeBar = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
  private final JPanel stockFilter = field("Tồn của lô", tonLo);
  private final JTabbedPane tabs = new JTabbedPane();
  private final JTable spTable = taoBang(false), loTable = taoBang(true);
  private boolean dangTai, dangXuat, changing, daTai, loiTai;
  private Integer scopedProduct;
  private String locCho;

  public KhoHangPanel() {
    super(new BorderLayout());
    setBackground(BG);
    Page root = new Page();
    root.setOpaque(false);
    root.setLayout(new BorderLayout(0, 12));
    root.setBorder(new EmptyBorder(18, 20, 12, 20));
    JScrollPane outer = new JScrollPane(root);
    outer.setBorder(null);
    outer.getViewport().setBackground(BG);
    outer.getVerticalScrollBar().setUnitIncrement(28);
    add(outer);

    JPanel top = transparent(new BorderLayout(0, 4));
    JPanel title = transparent(new BorderLayout(0, 4));
    title.add(label("Tồn kho và lô hàng", 25, true, INK), BorderLayout.NORTH);
    title.add(thongKe);
    top.add(title);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
    tai.setPreferredSize(new Dimension(112, 43));
    xuat.setPreferredSize(new Dimension(130, 43));
    actions.add(tai);
    if (admin) actions.add(xuat);
    top.add(actions, BorderLayout.EAST);
    root.add(top, BorderLayout.NORTH);

    JPanel body = transparent(new BorderLayout(0, 12));
    JPanel filters = card(16, WHITE, new BorderLayout(0, 10), 14);
    tim.putClientProperty("JTextField.placeholderText", "Tìm tên, mã SP, mã vạch…");
    tim.putClientProperty("JTextField.showClearButton", true);
    tim.setPreferredSize(new Dimension(160, 39));
    tim.setFont(font(14, false));
    JPanel searchField = field("Tìm kiếm", tim);
    JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    nhom.addItem("Tất cả danh mục");
    nhom.setPreferredSize(new Dimension(178, 39));
    tt.setPreferredSize(new Dimension(170, 39));
    tonLo.setPreferredSize(new Dimension(122, 39));
    right.add(field("Danh mục", nhom));
    right.add(field("Trạng thái", tt));
    right.add(stockFilter);
    boLoc.setPreferredSize(new Dimension(92, 39));
    right.add(field(" ", boLoc));
    filters.add(new FilterRow(searchField, right));
    boSP.setPreferredSize(new Dimension(30, 28));
    scopeBar.add(scopeLabel);
    scopeBar.add(boSP);
    scopeBar.setVisible(false);
    filters.add(scopeBar, BorderLayout.SOUTH);
    body.add(filters, BorderLayout.NORTH);

    JPanel list = card(16, WHITE, new BorderLayout(0, 12), 14);
    tabs.setFont(font(15, true));
    tabs.putClientProperty("JTabbedPane.showTabSeparators", false);
    tabs.putClientProperty("JTabbedPane.showContentSeparator", false);
    tabs.putClientProperty("JTabbedPane.tabHeight", 44);
    tabs.addTab("Tổng quan tồn kho", cuon(spTable));
    tabs.addTab("Quản lý lô hàng", cuon(loTable));
    list.add(tabs);
    JPanel foot = transparent(new BorderLayout(12, 0));
    foot.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    JPanel counts = transparent(new BorderLayout(0, 3));
    counts.add(dem, BorderLayout.NORTH);
    counts.add(label("Theo bộ lọc hiện tại", 12, false, MUTED));
    foot.add(counts);
    JPanel footRight = transparent(new FlowLayout(FlowLayout.RIGHT, 16, 0));
    if (admin) {
      JPanel money = transparent(new BorderLayout(0, 2));
      money.add(label("Giá trị tồn theo giá nhập", 12, false, MUTED), BorderLayout.NORTH);
      money.add(total);
      footRight.add(money);
      money.setToolTipText("Bao gồm hàng hết hạn chưa hủy; không phải doanh thu.");
    }
    xem.setPreferredSize(new Dimension(155, 43));
    footRight.add(xem);
    foot.add(footRight, BorderLayout.EAST);
    list.add(foot, BorderLayout.SOUTH);
    body.add(list);
    root.add(body);
    root.add(tin, BorderLayout.SOUTH);

    tabs.addChangeListener(
        e -> {
          if (changing) return;
          resetFilters(true);
          locBang();
        });
    tim.getDocument()
        .addDocumentListener(
            new DocumentListener() {
              public void insertUpdate(DocumentEvent e) {
                locBang();
              }

              public void removeUpdate(DocumentEvent e) {
                locBang();
              }

              public void changedUpdate(DocumentEvent e) {
                locBang();
              }
            });
    nhom.addActionListener(e -> locBang());
    tt.addActionListener(e -> locBang());
    tonLo.addActionListener(e -> locBang());
    boLoc.addActionListener(
        e -> {
          resetFilters(true);
          locBang();
        });
    boSP.addActionListener(
        e -> {
          scopedProduct = null;
          locBang();
        });
    tai.addActionListener(e -> taiDuLieu());
    xem.addActionListener(e -> chiTiet());
    xuat.addActionListener(e -> excel());
    addHierarchyListener(
        e -> {
          if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
            taiDuLieu();
        });
    resetFilters(true);
    locBang();
  }

  private static final class Page extends JPanel implements Scrollable {
    public Dimension getPreferredSize() {
      return new Dimension(740, 700);
    }

    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
      return 28;
    }

    public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
      return Math.max(28, (o == SwingConstants.VERTICAL ? r.height : r.width) - 28);
    }

    public boolean getScrollableTracksViewportWidth() {
      return getParent() instanceof JViewport v && v.getWidth() >= 740;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= 700;
    }
  }

  // Ở cửa sổ nhỏ, đặt nhóm lọc dưới ô tìm kiếm thay vì cắt nút.
  private static final class FilterRow extends JPanel {
    private final JPanel search, controls;

    FilterRow(JPanel a, JPanel b) {
      search = a;
      controls = b;
      setLayout(null);
      setOpaque(false);
      add(search);
      add(controls);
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
      return width > 0 && width < controls.getPreferredSize().width + 200;
    }

    @Override
    public Dimension getPreferredSize() {
      Dimension a = search.getPreferredSize(), b = controls.getPreferredSize();
      return new Dimension(
          a.width + b.width + 10,
          compact(available()) ? a.height + b.height + 8 : Math.max(a.height, b.height));
    }

    @Override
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

  private static JPanel transparent(LayoutManager l) {
    JPanel p = new JPanel(l);
    p.setOpaque(false);
    return p;
  }

  private static JPanel card(int arc, Color c, LayoutManager l, int pad) {
    JPanel p = new RoundedPanel(arc);
    p.setBackground(c);
    p.setLayout(l);
    p.setBorder(new EmptyBorder(pad, pad, pad, pad));
    return p;
  }

  private static Font font(int n, boolean b) {
    Font f = UIManager.getFont("Label.font");
    return (f == null ? new Font("Dialog", 0, n) : f)
        .deriveFont(b ? Font.BOLD : Font.PLAIN, (float) n);
  }

  private static JLabel label(String s, int n, boolean b, Color c) {
    JLabel l = new JLabel(s);
    l.putClientProperty("html.disable", true);
    l.setFont(font(n, b));
    l.setForeground(c);
    return l;
  }

  private static JButton button(String s, Color bg, Color fg) {
    JButton b = new JButton(s);
    b.setBackground(bg);
    b.setForeground(fg);
    b.setFont(font(13, true));
    b.putClientProperty("FlatLaf.style", "arc: 12; margin: 5,8,5,8");
    b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    return b;
  }

  private static JPanel field(String s, JComponent c) {
    JPanel p = transparent(new BorderLayout(0, 5));
    p.add(label(s, 13, true, INK), BorderLayout.NORTH);
    p.add(c);
    return p;
  }

  private static String fmt(Object v) {
    if (v instanceof LocalDate d) return NGAY.format(d);
    if (v instanceof Number n) {
      NumberFormat f = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
      f.setMaximumFractionDigits(3);
      return f.format(n);
    }
    return v == null || v.toString().isBlank() ? "—" : v.toString();
  }

  private static String money(BigDecimal v) {
    NumberFormat f = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    f.setMaximumFractionDigits(2);
    return f.format(v.setScale(2, java.math.RoundingMode.HALF_UP)) + " đ";
  }

  private static Color statusColor(String s) {
    return switch (s) {
      case "Còn hàng", "Còn hạn" -> GREEN;
      case "Sắp hết hàng", "Sắp hết hạn", "Cần xử lý" -> GOLD;
      case "Ngừng bán" -> MUTED;
      default -> RED;
    };
  }

  private boolean laLo() {
    return tabs.getSelectedIndex() == 1;
  }

  private JTable bang() {
    return laLo() ? loTable : spTable;
  }

  private JTable taoBang(boolean lot) {
    String[] cols = lot ? LO : SP;
    Class<?>[] types = lot ? LO_TYPES : SP_TYPES;
    JTable t =
        new JTable(
            new DefaultTableModel(cols, 0) {
              public boolean isCellEditable(int r, int c) {
                return false;
              }

              public Class<?> getColumnClass(int c) {
                return types[c];
              }
            });
    t.setRowHeight(48);
    t.setShowGrid(false);
    t.setIntercellSpacing(new Dimension(0, 0));
    t.setFillsViewportHeight(true);
    t.setFont(font(14, false));
    t.setBackground(WHITE);
    t.setForeground(INK);
    t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    t.setSelectionBackground(MINT);
    t.setSelectionForeground(INK);
    t.setAutoCreateRowSorter(true);
    t.getTableHeader().setReorderingAllowed(false);
    t.getTableHeader().setPreferredSize(new Dimension(0, 42));
    TableCellRenderer defaultHead = t.getTableHeader().getDefaultRenderer();
    t.getTableHeader()
        .setDefaultRenderer(
            (table, v, sel, focus, row, col) -> {
              Component component =
                  defaultHead.getTableCellRendererComponent(table, v, sel, focus, row, col);
              if (component instanceof JLabel l) {
                l.setOpaque(true);
                l.setFont(font(13, true));
                l.setForeground(INK);
                l.setBackground(new Color(0xedf5f1));
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                l.setHorizontalAlignment(SwingConstants.LEFT);
              }
              return component;
            });
    int[] widths =
        lot
            ? new int[] {76, 166, 102, 102, 105, 55, 82, 124, 113, 136}
            : new int[] {76, 200, 150, 65, 100, 105, 94, 133, 144};
    for (int i = 0; i < widths.length; i++) {
      TableColumn c = t.getColumnModel().getColumn(i);
      c.setPreferredWidth(widths[i]);
      c.setMinWidth(Math.max(50, widths[i] - 14));
    }
    if (!admin) t.removeColumn(t.getColumnModel().getColumn(7));
    DefaultTableCellRenderer r =
        new DefaultTableCellRenderer() {
          @Override
          public Component getTableCellRendererComponent(
              JTable table, Object val, boolean sel, boolean focus, int row, int col) {
            int model = table.convertColumnIndexToModel(col);
            String text = model == 7 && val instanceof BigDecimal b ? money(b) : fmt(val);
            if (lot && model == 8 && val instanceof Integer d)
              text = d < 0 ? "Quá " + (-(long) d) + " ngày" : d == 0 ? "Hôm nay" : d + " ngày";
            super.getTableCellRendererComponent(table, text, sel, false, row, col);
            putClientProperty("html.disable", true);
            boolean status = model == cols.length - 1;
            setFont(font(14, model == 0 || model == 1 || status));
            setForeground(status ? statusColor(fmt(val)) : model == 0 ? GREEN : INK);
            setBackground(sel ? MINT : WHITE);
            if (lot && model == 8 && val instanceof Integer d && d < 0) setForeground(RED);
            if (!lot && (model == 4 || model == 5) && val instanceof BigDecimal b && b.signum() < 0)
              setForeground(RED);
            if (lot && model == 6 && val instanceof BigDecimal b && b.signum() < 0)
              setForeground(RED);
            setHorizontalAlignment(val instanceof Number ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 8, 0, 8)));
            setToolTipText(text);
            return this;
          }
        };
    for (Class<?> type : types) t.setDefaultRenderer(type, r);
    t.setDefaultRenderer(Object.class, r);
    t.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && t.rowAtPoint(e.getPoint()) >= 0) chiTiet();
          }
        });
    t.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) updateButtons();
            });
    return t;
  }

  private JScrollPane cuon(JTable t) {
    JScrollPane s =
        new JScrollPane(t) {
          @Override
          public void doLayout() {
            int preferred = 0;
            for (int i = 0; i < t.getColumnCount(); i++)
              preferred += t.getColumnModel().getColumn(i).getPreferredWidth();
            int width =
                getWidth()
                    - (getVerticalScrollBar().isVisible()
                        ? getVerticalScrollBar().getPreferredSize().width
                        : 0);
            int mode =
                width > 0 && width < preferred
                    ? JTable.AUTO_RESIZE_OFF
                    : JTable.AUTO_RESIZE_ALL_COLUMNS;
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

  private void resetFilters(boolean clearScope) {
    boolean old = changing;
    changing = true;
    try {
      if (clearScope) scopedProduct = null;
      tt.setModel(new DefaultComboBoxModel<>(laLo() ? HAN : TT));
      tt.setSelectedIndex(0);
      nhom.setSelectedIndex(0);
      tonLo.setSelectedIndex(0);
      tim.setText("");
      tim.putClientProperty(
          "JTextField.placeholderText",
          laLo() ? "Tên, mã SP, mã lô, nhà cung cấp…" : "Tìm tên, mã SP, mã vạch…");
      stockFilter.setVisible(laLo());
    } finally {
      changing = old;
    }
  }

  void locTuTongQuan(String s) {
    locCho = s;
    changing = true;
    try {
      tabs.setSelectedIndex(0);
      resetFilters(true);
      if (s != null) tt.setSelectedItem(s);
    } finally {
      changing = false;
    }
    locBang();
  }

  public void taiDuLieu() {
    if (dangTai || dangXuat || !Session.active(session)) return;
    dangTai = true;
    loiTai = false;
    tin.setForeground(MUTED);
    tin.setText("Đang tải kho…");
    updateButtons();
    new SwingWorker<List<TonKho>, Void>() {
      protected List<TonKho> doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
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
          String selected = Objects.toString(nhom.getSelectedItem(), "Tất cả danh mục");
          changing = true;
          TreeSet<String> names = new TreeSet<>();
          for (TonKho s : ds) if (s.nhom() != null) names.add(s.nhom());
          nhom.removeAllItems();
          nhom.addItem("Tất cả danh mục");
          for (String s : names) nhom.addItem(s);
          nhom.setSelectedItem(selected);
          if (nhom.getSelectedIndex() < 0) nhom.setSelectedIndex(0);
          if (locCho != null) {
            tabs.setSelectedIndex(0);
            resetFilters(true);
            tt.setSelectedItem(locCho);
            locCho = null;
          }
          tin.setForeground(MUTED);
          tin.setText(
              "Cập nhật lúc "
                  + GIO.format(LocalDateTime.now())
                  + " · Số tồn được tính từ chứng từ đã lưu.");
        } catch (Exception ex) {
          ds = List.of();
          daTai = false;
          loiTai = true;
          Throwable cause = ex.getCause() == null ? ex : ex.getCause();
          tin.setForeground(RED);
          tin.setText(
              "Không tải được kho: "
                  + Objects.toString(cause.getMessage(), "Kiểm tra kết nối và quyền truy cập."));
          tin.setToolTipText(tin.getText());
        } finally {
          changing = false;
          dangTai = false;
          locBang();
        }
      }
    }.execute();
  }

  private void updateSummary() {
    if (!daTai) {
      thongKe.setText(
          loiTai ? "Không tải được dữ liệu" : dangTai ? "Đang tải…" : "Chưa tải dữ liệu");
      return;
    }
    if (!laLo()) {
      long ok = ds.stream().filter(s -> s.trangThai().equals("Còn hàng")).count();
      long low = ds.stream().filter(s -> s.trangThai().equals("Sắp hết hàng")).count();
      long none = ds.stream().filter(s -> s.trangThai().equals("Hết hàng")).count();
      long other = ds.size() - ok - low - none;
      thongKe.setText(
          ds.size()
              + " mặt hàng  ·  "
              + ok
              + " còn hàng  ·  "
              + low
              + " sắp hết  ·  "
              + none
              + " hết hàng"
              + (other > 0 ? "  ·  " + other + " trạng thái khác" : ""));
    } else {
      var all = ds.stream().flatMap(s -> s.cacLo().stream()).toList();
      long con = all.stream().filter(l -> l.ton().signum() > 0).count(),
          het = all.stream().filter(l -> l.ton().signum() == 0).count();
      long expired = all.stream().filter(l -> l.ton().signum() > 0 && l.soNgay() < 0).count();
      thongKe.setText(
          all.size()
              + " lô  ·  "
              + con
              + " còn tồn  ·  "
              + het
              + " hết tồn  ·  "
              + expired
              + " lô hết hạn còn tồn"
              + (all.size() > con + het ? "  ·  " + (all.size() - con - het) + " tồn âm" : ""));
    }
  }

  private void locBang() {
    if (changing || dangTai) return;
    if (!Session.active(session)) {
      ds = List.of();
      daTai = false;
    }
    // Không để dữ liệu quản lý trong bảng ẩn hoặc tồn lại sau khi đổi phiên.
    ((DefaultTableModel) spTable.getModel()).setRowCount(0);
    ((DefaultTableModel) loTable.getModel()).setRowCount(0);
    dong.clear();
    spChon.clear();
    loChon.clear();
    BigDecimal tong = BigDecimal.ZERO;
    String q = tim.getText().strip();
    TonKho product =
        scopedProduct == null
            ? null
            : ds.stream().filter(s -> s.id() == scopedProduct).findFirst().orElse(null);
    if (product == null) scopedProduct = null;
    scopeBar.setVisible(laLo() && product != null);
    scopeLabel.setText(product == null ? "" : "Lô của " + product.ma() + " · " + product.ten());
    for (TonKho s : ds) {
      if (nhom.getSelectedIndex() > 0 && !Objects.equals(s.nhom(), nhom.getSelectedItem()))
        continue;
      if (laLo()) {
        if (scopedProduct != null && s.id() != scopedProduct) continue;
        for (LoHang l : s.cacLo()) {
          if (tt.getSelectedIndex() > 0 && !l.trangThai().equals(tt.getSelectedItem())) continue;
          int sign = l.ton().signum();
          if (tonLo.getSelectedIndex() == 1 && sign <= 0
              || tonLo.getSelectedIndex() == 2 && sign != 0
              || tonLo.getSelectedIndex() == 3 && sign >= 0) continue;
          if (!service.khop(s, l, q)) continue;
          them(
              s,
              l,
              new Object[] {
                l.ma(),
                s.ten(),
                l.maNSX(),
                l.ngayNhap(),
                l.han(),
                s.donVi(),
                l.ton(),
                admin ? l.giaTri() : null,
                l.soNgay(),
                l.trangThai()
              });
          if (admin) tong = tong.add(l.giaTri());
        }
      } else {
        if (tt.getSelectedIndex() > 0 && !s.trangThai().equals(tt.getSelectedItem())) continue;
        if (!service.khop(s, null, q)) continue;
        them(
            s,
            null,
            new Object[] {
              s.ma(),
              s.ten(),
              s.nhom(),
              s.donVi(),
              s.ton(),
              s.ban(),
              s.toiThieu(),
              admin ? s.giaTri() : null,
              s.trangThai()
            });
        if (admin) tong = tong.add(s.giaTri());
      }
    }
    updateSummary();
    thongKe.setToolTipText(thongKe.getText());
    if (laLo()) {
      long het = loChon.stream().filter(l -> l.ton().signum() == 0).count();
      dem.setText(dong.size() + " lô" + (het > 0 ? " · " + het + " hết tồn" : ""));
    } else dem.setText(dong.size() + " / " + ds.size() + " mặt hàng");
    total.setText(money(tong));
    total.setToolTipText(total.getText());
    if (!loiTai && daTai) {
      if (dong.isEmpty()) tin.setText("Không có dữ liệu phù hợp. Thử bỏ lọc hoặc tải lại.");
      else
        tin.setText(
            "Hiển thị "
                + dong.size()
                + (laLo() ? " lô" : " mặt hàng")
                + " · Nhấp đúp một dòng để xem chi tiết.");
    }
    tin.setToolTipText(tin.getText());
    xem.setText(laLo() ? "Xem chi tiết" : "Xem các lô");
    revalidate();
    repaint();
    updateButtons();
  }

  private void them(TonKho s, LoHang l, Object[] row) {
    spChon.add(s);
    loChon.add(l);
    dong.add(row);
    ((DefaultTableModel) bang().getModel()).addRow(row);
  }

  private void updateButtons() {
    boolean ready = !dangTai && !dangXuat && Session.active(session);
    tai.setEnabled(ready);
    boLoc.setEnabled(!dangTai);
    xuat.setEnabled(ready && admin && daTai && !dong.isEmpty());
    xem.setEnabled(ready && daTai && bang().getSelectedRow() >= 0);
  }

  private void chiTiet() {
    int view = bang().getSelectedRow();
    if (view < 0 || dangTai || dangXuat || !Session.active(session)) return;
    int i = bang().convertRowIndexToModel(view);
    if (i < 0 || i >= spChon.size()) return;
    TonKho s = spChon.get(i);
    LoHang l = loChon.get(i);
    if (l == null) {
      changing = true;
      try {
        tabs.setSelectedIndex(1);
        resetFilters(true);
        scopedProduct = s.id();
      } finally {
        changing = false;
      }
      locBang();
      return;
    }
    JPanel detail = detailContent(s, l);
    JDialog d = QuanLyNhapHangPanel.makeDialog(this, "Chi tiết " + l.ma(), detail);
    JButton close = (JButton) detail.getClientProperty("close");
    close.addActionListener(e -> d.dispose());
    d.getRootPane().setDefaultButton(close);
    d.getRootPane()
        .registerKeyboardAction(
            e -> d.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    QuanLyNhapHangPanel.showModal(this, d);
  }

  private JPanel detailContent(TonKho s, LoHang l) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 16), 24);
    root.setPreferredSize(new Dimension(870, 610));
    JPanel title = transparent(new BorderLayout(10, 0));
    JPanel words = transparent(new BorderLayout(0, 5));
    words.add(label("Chi tiết lô " + l.ma(), 25, true, INK), BorderLayout.NORTH);
    JLabel product = label(s.ma() + " · " + s.ten() + " / " + s.donVi(), 16, true, GREEN);
    product.setToolTipText(product.getText());
    words.add(product);
    title.add(words);
    JButton close = button("Đóng", WHITE, GREEN);
    close.setPreferredSize(new Dimension(90, 40));
    title.add(close, BorderLayout.EAST);
    root.putClientProperty("close", close);
    root.add(title, BorderLayout.NORTH);

    JPanel content = transparent(new BorderLayout(0, 16));
    JPanel quantities = card(14, BG, new GridLayout(1, 3, 14, 0), 14);
    quantities.add(metric("Đã nhập", fmt(l.nhap()) + " " + s.donVi(), INK));
    quantities.add(
        metric("Còn lại", fmt(l.ton()) + " " + s.donVi(), l.ton().signum() < 0 ? RED : GREEN));
    quantities.add(
        metric("Đã xuất (bán/hủy)", fmt(l.nhap().subtract(l.ton())) + " " + s.donVi(), INK));
    content.add(quantities, BorderLayout.NORTH);
    JPanel information = transparent(new GridLayout(1, 2, 14, 0));
    JPanel receipt = card(14, BG, new GridLayout(0, 1, 0, 9), 14);
    receipt.add(label("Thông tin nhập hàng", 17, true, INK));
    receipt.add(metric("Phiếu nhập", String.format("PN%03d", l.phieu()), INK));
    receipt.add(metric("Nhà cung cấp", fmt(l.nhaCungCap()), INK));
    receipt.add(metric("Mã lô nhà sản xuất", fmt(l.maNSX()), INK));
    receipt.add(metric("Ngày nhập", fmt(l.ngayNhap()), INK));
    information.add(receipt);
    JPanel expiry = card(14, BG, new GridLayout(0, 1, 0, 9), 14);
    expiry.add(label("Theo dõi hạn sử dụng", 17, true, INK));
    expiry.add(metric("Ngày sản xuất", fmt(l.ngaySX()), INK));
    expiry.add(metric("Hạn sử dụng", fmt(l.han()), INK));
    String days =
        l.soNgay() < 0
            ? "Quá " + (-(long) l.soNgay()) + " ngày"
            : l.soNgay() == 0 ? "Hôm nay" : l.soNgay() + " ngày";
    expiry.add(metric("Số ngày còn lại", days, statusColor(l.trangThai())));
    expiry.add(metric("Tình trạng HSD", l.trangThai(), statusColor(l.trangThai())));
    information.add(expiry);
    content.add(information);
    root.add(content);
    JPanel bottom = transparent(new BorderLayout(12, 0));
    bottom.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 0, 0, 0)));
    String note =
        l.ton().signum() < 0
            ? "Tồn âm – cần kiểm tra chứng từ."
            : l.ton().signum() == 0
                ? "Lô đã hết tồn."
                : l.soNgay() < 0
                    ? "Hết hạn còn tồn – không bán lô này."
                    : !s.dangBan()
                        ? "Thực phẩm đang ngừng bán."
                        : "Tồn được tính từ các chứng từ đã lưu.";
    bottom.add(
        label(
            note,
            13,
            true,
            l.ton().signum() < 0 || l.ton().signum() > 0 && l.soNgay() < 0 ? RED : MUTED));
    if (admin) {
      JPanel costs = transparent(new GridLayout(1, 2, 18, 0));
      costs.add(metric("Giá nhập / " + s.donVi(), money(l.giaNhap()), INK));
      costs.add(metric("Giá trị tồn", money(l.giaTri()), GREEN));
      bottom.add(costs, BorderLayout.EAST);
    }
    root.add(bottom, BorderLayout.SOUTH);
    return root;
  }

  private static JPanel metric(String s, String v, Color c) {
    JPanel p = transparent(new BorderLayout(0, 4));
    p.add(label(s, 13, false, MUTED), BorderLayout.NORTH);
    JLabel l = label(v, 16, true, c);
    l.setToolTipText(v);
    p.add(l);
    return p;
  }

  private List<Object[]> rowsForExport() {
    ArrayList<Object[]> copy = new ArrayList<>();
    JTable t = bang();
    for (int i = 0; i < t.getRowCount(); i++)
      copy.add(dong.get(t.convertRowIndexToModel(i)).clone());
    return copy;
  }

  private void excel() {
    if (!admin || !Session.active(session) || dangTai || dangXuat || dong.isEmpty()) return;
    JFileChooser fc = new JFileChooser();
    fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
    fc.setSelectedFile(new File(laLo() ? "LoHang.xlsx" : "TonKho.xlsx"));
    if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File target = fc.getSelectedFile();
    if (!target.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx"))
      target = new File(target.getPath() + ".xlsx");
    if (target.exists()
        && ThongBaoDialog.showConfirmDialog(
                this, "Ghi đè tệp đã có?", "Excel", JOptionPane.YES_NO_OPTION)
            != JOptionPane.YES_OPTION) return;
    final File file = target;
    final boolean lots = laLo();
    final List<Object[]> data = rowsForExport();
    dangXuat = true;
    updateButtons();
    tin.setForeground(MUTED);
    tin.setText("Đang xuất Excel…");
    new SwingWorker<Void, Void>() {
      protected Void doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        service.xuat(file, lots ? "Lô hàng" : "Tồn kho", lots ? LO : SP, data);
        return null;
      }

      protected void done() {
        dangXuat = false;
        updateButtons();
        if (!Session.active(session)) return;
        try {
          get();
          tin.setForeground(GREEN);
          tin.setText("Đã xuất " + data.size() + " dòng: " + file.getName());
        } catch (Exception ex) {
          Throwable cause = ex.getCause() == null ? ex : ex.getCause();
          tin.setForeground(RED);
          tin.setText("Không xuất được Excel: " + cause.getMessage());
        }
        tin.setToolTipText(tin.getText());
      }
    }.execute();
  }
}
