package view;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.math.BigDecimal;
import java.text.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import model.PhieuNhap;
import model.PhieuNhap.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import service.NhapHangService;
import util.Session;

@SuppressWarnings("serial")
public class QuanLyNhapHangPanel extends JPanel {
  static final Color GREEN = new Color(0x087655),
      INK = new Color(0x193c34),
      MUTED = new Color(0x607671),
      WHITE = Color.WHITE,
      BG = new Color(0xf0f5f3),
      MINT = new Color(0xe5f5ed),
      LINE = new Color(0xdfe9e4),
      RED = new Color(0xad3d3d),
      GOLD = new Color(0xa56817);

  static JPanel transparent(LayoutManager l) {
    JPanel p = new JPanel(l);
    p.setOpaque(false);
    return p;
  }

  static JPanel card(int arc, Color color, LayoutManager l, int padding) {
    JPanel p = new RoundedPanel(arc);
    p.setBackground(color);
    p.setLayout(l);
    if (padding > 0) p.setBorder(new EmptyBorder(padding, padding, padding, padding));
    return p;
  }

  static Font font(int size, boolean bold) {
    Font f = UIManager.getFont("Label.font");
    return (f == null ? new Font("Dialog", Font.PLAIN, size) : f)
        .deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
  }

  static JLabel label(String text, int size, boolean bold, Color color) {
    JLabel l = new JLabel(text);
    l.putClientProperty("html.disable", true);
    l.setFont(font(size, bold));
    l.setForeground(color);
    return l;
  }

  static JButton button(String text, Color bg, Color fg) {
    JButton b = new JButton(text);
    b.setFont(font(13, true));
    b.setForeground(fg);
    b.setBackground(bg);
    b.putClientProperty("FlatLaf.style", "arc: 12; margin: 5,8,5,8");
    b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    return b;
  }

  static JPanel line() {
    JPanel p = new JPanel();
    p.setBackground(LINE);
    p.setPreferredSize(new Dimension(1, 1));
    return p;
  }

  static String norm(String s) {
    return Normalizer.normalize(
            s == null ? "" : s.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "")
        .replace('đ', 'd');
  }

  static String value(String s) {
    return s == null || s.isBlank() ? "—" : s;
  }

  static final DateTimeFormatter NGAY =
      DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
  static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
  static final String[] COT = {
    "Mã phiếu", "Ngày nhập", "Nhà cung cấp", "Người lập", "Số lô", "Tổng tiền"
  };
  final NhapHangService service = new NhapHangService();
  private final Session session = Session.get();
  private DuLieu data;
  private final List<PhieuNhap> hienThi = new ArrayList<>();
  private final JTextField tim = new JTextField(), tu = new JTextField(), den = new JTextField();
  private final JComboBox<Muc> loc = new JComboBox<>();
  private final JTable bang = bang(COT);
  private final JLabel soPhieu = label("0 phiếu nhập", 14, false, MUTED),
      summary = label("0 phiếu · 0 lô", 14, true, INK),
      total = label("0 đ", 24, true, GREEN),
      tin = label(" ", 13, false, MUTED);
  private final JButton them = button("+ Tạo phiếu nhập", GREEN, WHITE),
      xem = button("Xem chi tiết", MINT, GREEN),
      xuat = button("Xuất Excel", WHITE, GREEN),
      tai = button("Tải lại", WHITE, GREEN),
      ap = button("Lọc", GREEN, WHITE),
      xoaLoc = button("Bỏ lọc", WHITE, INK);
  private boolean ban;

  static String tien(BigDecimal v) {
    return NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(v) + " đ";
  }

  static LocalDate ngay(JTextField f) {
    String s = f.getText().strip();
    if (s.isEmpty()) return null;
    if (!s.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) throw new DateTimeException("Ngày không hợp lệ.");
    LocalDate d = LocalDate.parse(s, NGAY);
    if (d.getYear() < 1 || d.getYear() > 9999) throw new DateTimeException("Ngày không hợp lệ.");
    return d;
  }

  static JTable bang(String... cot) {
    JTable t =
        new JTable(
            new DefaultTableModel(cot, 0) {
              @Override
              public boolean isCellEditable(int r, int c) {
                return false;
              }
            });
    t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    t.setRowHeight(48);
    t.setShowGrid(false);
    t.setIntercellSpacing(new Dimension(0, 0));
    t.setBackground(WHITE);
    t.setForeground(INK);
    t.setSelectionBackground(MINT);
    t.setSelectionForeground(INK);
    t.setFont(font(14, false));
    JTableHeader h = t.getTableHeader();
    h.setReorderingAllowed(false);
    h.setPreferredSize(new Dimension(0, 42));
    h.setDefaultRenderer(
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable tab, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(tab, v, false, false, r, c);
            putClientProperty("html.disable", true);
            setForeground(INK);
            setBackground(new Color(0xedf5f1));
            setFont(font(13, true));
            setHorizontalAlignment(c == tab.getColumnCount() - 1 ? RIGHT : LEFT);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            return this;
          }
        });
    t.setDefaultRenderer(
        Object.class,
        new DefaultTableCellRenderer() {
          public Component getTableCellRendererComponent(
              JTable tab, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(tab, v, sel, false, r, c);
            putClientProperty("html.disable", true);
            setForeground(c == tab.getColumnCount() - 1 || c == 0 ? GREEN : INK);
            setBackground(sel ? MINT : WHITE);
            setFont(font(14, c == 0 || c == tab.getColumnCount() - 1));
            setHorizontalAlignment(c == tab.getColumnCount() - 1 ? RIGHT : LEFT);
            setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(0, 12, 0, 12)));
            setToolTipText(v == null ? "" : v.toString());
            return this;
          }
        });
    t.setFillsViewportHeight(true);
    return t;
  }

  static JScrollPane tableScroll(JTable t) {
    JScrollPane s = new JScrollPane(t);
    s.setColumnHeaderView(t.getTableHeader());
    s.setBorder(null);
    s.getViewport().setBackground(WHITE);
    s.getVerticalScrollBar().setUnitIncrement(28);
    return s;
  }

  static void renderMuc(JComboBox<Muc> c, String placeholder, boolean showCode) {
    c.setRenderer(
        new DefaultListCellRenderer() {
          public Component getListCellRendererComponent(
              JList<?> list, Object value, int i, boolean sel, boolean focus) {
            Muc m = value instanceof Muc x ? x : null;
            String text =
                m == null
                    ? placeholder
                    : m.ma() == 0
                        ? m.ten()
                        : showCode ? String.format("SP%03d", m.ma()) + " · " + m.ten() : m.ten();
            super.getListCellRendererComponent(list, text, i, sel, focus);
            putClientProperty("html.disable", true);
            if (!sel) {
              setForeground(m == null ? MUTED : INK);
              setBackground(WHITE);
            }
            setToolTipText(text);
            return this;
          }
        });
  }

  private static class Page extends JPanel implements Scrollable {
    public Dimension getPreferredSize() {
      return new Dimension(1070, 720);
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
      return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
    }
  }

  public QuanLyNhapHangPanel() {
    super(new BorderLayout());
    if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được mở Nhập hàng.");
    setBackground(BG);
    JPanel content = new Page();
    content.setLayout(new BorderLayout(0, 16));
    content.setBackground(BG);
    content.setBorder(new EmptyBorder(20, 24, 12, 24));
    JPanel north = transparent(new BorderLayout(0, 16));
    JPanel top = transparent(new BorderLayout(10, 0));
    JPanel titles = transparent(new BorderLayout(0, 4));
    titles.add(label("Lịch sử nhập hàng", 25, true, INK), BorderLayout.NORTH);
    titles.add(soPhieu);
    top.add(titles);
    JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    xuat.setPreferredSize(new Dimension(132, 44));
    them.setPreferredSize(new Dimension(190, 44));
    actions.add(xuat);
    actions.add(them);
    top.add(actions, BorderLayout.EAST);
    north.add(top, BorderLayout.NORTH);
    north.add(filters());
    content.add(north, BorderLayout.NORTH);
    JPanel list = card(18, WHITE, new BorderLayout(0, 0), 12);
    bang.setRowHeight(58);
    int[] widths = {105, 180, 280, 205, 90, 180};
    int[] mins = {85, 150, 182, 150, 65, 135};
    for (int i = 0; i < widths.length; i++) {
      TableColumn col = bang.getColumnModel().getColumn(i);
      col.setPreferredWidth(widths[i]);
      col.setMinWidth(mins[i]);
    }
    list.add(tableScroll(bang));
    JPanel foot = transparent(new BorderLayout(12, 0));
    foot.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(14, 6, 2, 6)));
    JPanel totals = transparent(new BorderLayout(0, 3));
    totals.add(summary, BorderLayout.NORTH);
    totals.add(label("Theo bộ lọc hiện tại", 12, false, MUTED));
    foot.add(totals, BorderLayout.WEST);
    JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 16, 0));
    JPanel money = transparent(new BorderLayout(0, 3));
    money.add(label("Tổng giá trị nhập", 13, false, MUTED), BorderLayout.NORTH);
    money.add(total);
    xem.setPreferredSize(new Dimension(145, 44));
    right.add(money);
    right.add(xem);
    foot.add(right, BorderLayout.EAST);
    list.add(foot, BorderLayout.SOUTH);
    content.add(list);
    JScrollPane outer = new JScrollPane(content);
    outer.setBorder(null);
    outer.getViewport().setBackground(BG);
    outer.getHorizontalScrollBar().setUnitIncrement(28);
    outer.getVerticalScrollBar().setUnitIncrement(28);
    add(outer);
    tin.setBorder(new EmptyBorder(0, 24, 8, 24));
    add(tin, BorderLayout.SOUTH);
    ap.addActionListener(e -> locBang());
    tim.addActionListener(e -> locBang());
    tu.addActionListener(e -> locBang());
    den.addActionListener(e -> locBang());
    xoaLoc.addActionListener(
        e -> {
          resetFilters();
          locBang();
        });
    tai.addActionListener(e -> taiLai());
    xem.addActionListener(e -> chiTiet());
    xuat.addActionListener(e -> xuatExcel());
    bang.getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) khoa(ban);
            });
    bang.addMouseListener(
        new MouseAdapter() {
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && bang.rowAtPoint(e.getPoint()) >= 0) chiTiet();
          }
        });
    them.addActionListener(e -> openNew());
    khoa(false);
    addHierarchyListener(
        e -> {
          if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) taiLai();
        });
  }

  static JPanel field(String s, JComponent input) {
    JPanel p = transparent(new BorderLayout(0, 5));
    p.add(label(s, 13, true, INK), BorderLayout.NORTH);
    p.add(input);
    return p;
  }

  private JPanel filters() {
    JPanel p = card(16, WHITE, new BorderLayout(10, 0), 14);
    tim.putClientProperty("JTextField.placeholderText", "Mã phiếu, tên, ghi chú…");
    tim.putClientProperty("JTextField.showClearButton", true);
    tim.setPreferredSize(new Dimension(160, 40));
    p.add(field("Tìm kiếm", tim));
    JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
    renderMuc(loc, "Tất cả nhà cung cấp", false);
    loc.setPreferredSize(new Dimension(200, 40));
    loc.addItem(new Muc(0, "Tất cả nhà cung cấp"));
    right.add(field("Nhà cung cấp", loc));
    for (JTextField f : new JTextField[] {tu, den}) {
      f.setPreferredSize(new Dimension(112, 40));
      f.putClientProperty("JTextField.placeholderText", "dd/MM/yyyy");
    }
    right.add(field("Từ ngày", tu));
    right.add(field("Đến ngày", den));
    for (JButton b : new JButton[] {ap, xoaLoc, tai})
      b.setPreferredSize(new Dimension(b == ap ? 64 : 82, 40));
    right.add(field(" ", ap));
    right.add(field(" ", xoaLoc));
    right.add(field(" ", tai));
    p.add(right, BorderLayout.EAST);
    return p;
  }

  private void feedback(String text, Color color) {
    tin.setText(text);
    tin.setForeground(color);
    tin.setToolTipText(text);
  }

  private void resetFilters() {
    tim.setText("");
    tu.setText("");
    den.setText("");
    if (loc.getItemCount() > 0) loc.setSelectedIndex(0);
  }

  private void openNew() {
    if (ban || data == null || !Session.active(session)) return;
    if (data.nhaCungCap().isEmpty() || data.nhanVien().isEmpty() || data.sanPham().isEmpty()) {
      feedback("Cần có nhà cung cấp, nhân viên và sản phẩm đang hoạt động.", RED);
      return;
    }
    new PhieuNhapDialog(this, data).mo();
  }

  private void khoa(boolean busy) {
    ban = busy;
    for (JComponent c : new JComponent[] {tai, tim, tu, den, loc, ap, xoaLoc, bang})
      c.setEnabled(!busy);
    boolean ready = !busy && Session.active(session);
    them.setEnabled(ready && data != null);
    xem.setEnabled(ready && bang.getSelectedRow() >= 0);
    xuat.setEnabled(ready && !hienThi.isEmpty());
  }

  private <T> void doc(Callable<T> task, Consumer<T> done) {
    if (ban || !Session.active(session)) return;
    khoa(true);
    feedback("Đang tải dữ liệu…", MUTED);
    new SwingWorker<T, Void>() {
      protected T doInBackground() throws Exception {
        if (!Session.active(session)) throw new SecurityException("Phiên đã kết thúc.");
        return task.call();
      }

      protected void done() {
        try {
          T result = get();
          if (Session.active(session)) {
            feedback("Đã tải dữ liệu.", GREEN);
            done.accept(result);
          }
        } catch (Exception e) {
          Throwable x = e.getCause() == null ? e : e.getCause();
          feedback(x.getMessage() == null ? "Không thể tải dữ liệu." : x.getMessage(), RED);
        } finally {
          khoa(false);
        }
      }
    }.execute();
  }

  void taiLai() {
    load(0);
  }

  void afterSaved(int id) {
    load(id);
  }

  private void load(int newlySaved) {
    doc(
        service::tai,
        d -> {
          int supplier = loc.getSelectedItem() instanceof Muc m ? m.ma() : 0;
          data = d;
          loc.removeAllItems();
          loc.addItem(new Muc(0, "Tất cả nhà cung cấp"));
          Map<Integer, Muc> set = new LinkedHashMap<>();
          for (Muc m : d.nhaCungCap()) set.put(m.ma(), m);
          for (PhieuNhap p : d.phieu()) set.putIfAbsent(p.nhaCungCap().ma(), p.nhaCungCap());
          int idx = 0;
          for (Muc m : set.values()) {
            loc.addItem(m);
            if (m.ma() == supplier) idx = loc.getItemCount() - 1;
          }
          loc.setSelectedIndex(idx);
          if (newlySaved > 0) resetFilters();
          locBang();
          if (newlySaved > 0) {
            for (int i = 0; i < hienThi.size(); i++)
              if (hienThi.get(i).ma() == newlySaved) {
                bang.setRowSelectionInterval(i, i);
                bang.scrollRectToVisible(bang.getCellRect(i, 0, true));
                break;
              }
            feedback(String.format("Đã lưu PN%03d. Tồn kho đã được cập nhật.", newlySaved), GREEN);
          }
        });
  }

  private void locBang() {
    if (data == null) return;
    LocalDate a, b;
    try {
      a = ngay(tu);
      b = ngay(den);
    } catch (DateTimeException e) {
      feedback("Ngày không hợp lệ. Nhập dd/MM/yyyy.", RED);
      return;
    }
    if (a != null && b != null && a.isAfter(b)) {
      feedback("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.", RED);
      return;
    }
    DefaultTableModel m = (DefaultTableModel) bang.getModel();
    m.setRowCount(0);
    hienThi.clear();
    BigDecimal sum = BigDecimal.ZERO;
    int lots = 0;
    int supplier = loc.getSelectedItem() instanceof Muc x ? x.ma() : 0;
    String q = norm(tim.getText());
    for (PhieuNhap p : data.phieu()) {
      LocalDate n = p.ngay().toLocalDate();
      if (a != null && n.isBefore(a) || b != null && n.isAfter(b)) continue;
      if (supplier > 0 && p.nhaCungCap().ma() != supplier) continue;
      String text =
          p.maPhieu() + " " + p.nhaCungCap().ten() + " " + p.nhanVien().ten() + " " + p.ghiChu();
      if (!norm(text).contains(q)) continue;
      hienThi.add(p);
      sum = sum.add(p.tong());
      lots += p.soLo();
      m.addRow(
          new Object[] {
            p.maPhieu(),
            GIO.format(p.ngay()),
            p.nhaCungCap().ten(),
            p.nhanVien().ten(),
            p.soLo(),
            tien(p.tong())
          });
    }
    soPhieu.setText(data.phieu().size() + " phiếu nhập");
    summary.setText(hienThi.size() + " phiếu · " + lots + " lô");
    total.setText(tien(sum));
    total.setToolTipText(total.getText());
    feedback(
        hienThi.isEmpty()
            ? "Không có phiếu nhập phù hợp."
            : "Hiển thị "
                + hienThi.size()
                + " / "
                + data.phieu().size()
                + " phiếu. Chọn một phiếu để xem chi tiết.",
        MUTED);
    khoa(ban);
  }

  private void chiTiet() {
    int i = bang.getSelectedRow();
    if (ban || i < 0 || i >= hienThi.size()) return;
    PhieuNhap p = hienThi.get(i);
    doc(
        () -> service.chiTiet(p.ma()),
        ds -> {
          JPanel details = detailContent(p, ds);
          JDialog dialog = makeDialog(this, p.maPhieu(), details);
          JButton close = (JButton) details.getClientProperty("close");
          close.addActionListener(e -> dialog.dispose());
          dialog.getRootPane().setDefaultButton(close);
          showModal(this, dialog);
        });
  }

  static JPanel detailContent(PhieuNhap p, List<Lo> ds) {
    JPanel root = card(20, WHITE, new BorderLayout(0, 16), 24);
    root.setPreferredSize(new Dimension(1080, 600));
    JPanel top = transparent(new BorderLayout(0, 12));
    JPanel title = transparent(new BorderLayout());
    JPanel words = transparent(new BorderLayout(0, 4));
    words.add(label("Chi tiết phiếu nhập " + p.maPhieu(), 24, true, INK), BorderLayout.NORTH);
    words.add(label(GIO.format(p.ngay()), 14, false, MUTED));
    title.add(words);
    JButton close = button("Đóng", WHITE, GREEN);
    close.setPreferredSize(new Dimension(90, 40));
    title.add(close, BorderLayout.EAST);
    top.add(title, BorderLayout.NORTH);
    JPanel meta = card(12, BG, new GridLayout(1, 2, 15, 0), 14);
    meta.add(meta("Nhà cung cấp", p.nhaCungCap().ten()));
    meta.add(meta("Người lập", p.nhanVien().ten()));
    top.add(meta);
    root.add(top, BorderLayout.NORTH);
    JTable t = PhieuNhapDialog.bangLo();
    for (Lo x : ds) PhieuNhapDialog.themDong(t, x);
    root.add(tableScroll(t));
    JPanel bottom = transparent(new BorderLayout(12, 0));
    bottom.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(14, 0, 0, 0)));
    JPanel note = transparent(new BorderLayout(0, 4));
    note.add(label("Ghi chú", 13, true, MUTED), BorderLayout.NORTH);
    JTextArea text = new JTextArea(value(p.ghiChu()), 2, 36);
    text.setFont(font(14, false));
    text.setForeground(INK);
    text.setEditable(false);
    text.setLineWrap(true);
    text.setWrapStyleWord(true);
    text.setBorder(null);
    JScrollPane ns = new JScrollPane(text);
    ns.setBorder(null);
    note.add(ns);
    bottom.add(note);
    JPanel amt = transparent(new BorderLayout(0, 5));
    amt.add(label("Tổng giá trị nhập · " + p.soLo() + " lô", 13, false, MUTED), BorderLayout.NORTH);
    amt.add(label(tien(p.tong()), 24, true, GREEN));
    bottom.add(amt, BorderLayout.EAST);
    root.add(bottom, BorderLayout.SOUTH);
    root.putClientProperty("close", close);
    return root;
  }

  private static JPanel meta(String title, String value) {
    JPanel p = transparent(new BorderLayout(0, 6));
    p.add(label(title, 13, false, MUTED), BorderLayout.NORTH);
    JLabel l = label(value, 17, true, INK);
    l.setToolTipText(value);
    p.add(l);
    return p;
  }

  // Cửa sổ modal có thanh tiêu đề hệ điều hành để kéo/đổi kích thước.
  // Bao nội dung trong viewport linh hoạt: khi chiều cao bị giới hạn,
  // BorderLayout tiếp tục giữ phần đầu và footer, cuộn riêng phần nhập liệu.
  static final class DialogBody extends JPanel implements Scrollable {
    private final Dimension preferred, minimum;

    DialogBody(JPanel content, Dimension minimum) {
      super(new BorderLayout());
      preferred = content.getPreferredSize();
      this.minimum = minimum;
      setOpaque(false);
      add(content);
    }

    @Override
    public Dimension getPreferredSize() {
      return new Dimension(preferred);
    }

    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle r, int axis, int direction) {
      return 24;
    }

    public int getScrollableBlockIncrement(Rectangle r, int axis, int direction) {
      return Math.max(24, (axis == SwingConstants.VERTICAL ? r.height : r.width) - 24);
    }

    public boolean getScrollableTracksViewportWidth() {
      return getParent() instanceof JViewport v && v.getWidth() >= minimum.width;
    }

    public boolean getScrollableTracksViewportHeight() {
      return getParent() instanceof JViewport v && v.getHeight() >= minimum.height;
    }
  }

  // Toàn bộ phép tính sử dụng tọa độ logic của cùng một màn hình (kể cả khi
  // Windows đổi DPI hoặc màn hình phụ có tọa độ âm).
  static Rectangle fitDialog(Rectangle work, Rectangle owner, Dimension want) {
    Rectangle safe = new Rectangle(work);
    int padX = Math.min(16, Math.max(0, (work.width - 1) / 2));
    int padY = Math.min(16, Math.max(0, (work.height - 1) / 2));
    safe.grow(-padX, -padY);
    int w = Math.max(1, Math.min(want.width, safe.width));
    int h = Math.max(1, Math.min(want.height, safe.height));
    Rectangle anchor = owner == null ? work : owner.intersection(work);
    if (anchor.isEmpty()) anchor = work;
    int x = anchor.x + (anchor.width - w) / 2;
    int y = anchor.y + (anchor.height - h) / 2;
    x = Math.max(safe.x, Math.min(x, safe.x + safe.width - w));
    y = Math.max(safe.y, Math.min(y, safe.y + safe.height - h));
    return new Rectangle(x, y, w, h);
  }

  static JDialog makeDialog(Component parent, String title, JPanel content) {
    Window owner = SwingUtilities.getWindowAncestor(parent);
    GraphicsConfiguration gc =
        owner == null ? parent.getGraphicsConfiguration() : owner.getGraphicsConfiguration();
    if (gc == null)
      gc =
          GraphicsEnvironment.getLocalGraphicsEnvironment()
              .getDefaultScreenDevice()
              .getDefaultConfiguration();
    Rectangle work = new Rectangle(gc.getBounds());
    Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(gc);
    work.x += taskbar.left;
    work.y += taskbar.top;
    work.width -= taskbar.left + taskbar.right;
    work.height -= taskbar.top + taskbar.bottom;
    if (work.width <= 0 || work.height <= 0) work = new Rectangle(gc.getBounds());

    JDialog d = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL, gc);
    d.setUndecorated(false);
    d.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
    d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    d.setResizable(true);

    boolean create = content instanceof PhieuNhapDialog;
    Dimension minContent = create ? new Dimension(1040, 610) : new Dimension(850, 450);
    DialogBody body = new DialogBody(content, minContent);
    JScrollPane sc = new JScrollPane(body);
    sc.setBorder(null);
    sc.getViewport().setBackground(WHITE);
    sc.getVerticalScrollBar().setUnitIncrement(24);
    sc.getHorizontalScrollBar().setUnitIncrement(24);
    sc.setPreferredSize(content.getPreferredSize());
    d.setContentPane(sc);
    d.pack(); // lấy kích thước thật bao gồm thanh tiêu đề, viền cửa sổ
    Rectangle target = fitDialog(work, owner == null ? null : owner.getBounds(), d.getSize());
    d.setMinimumSize(new Dimension(Math.min(650, target.width), Math.min(430, target.height)));
    d.setLocationByPlatform(false);
    d.setBounds(target);
    sc.getViewport().setViewPosition(new Point());
    return d;
  }

  static void showModal(Component parent, JDialog d) {
    Window owner = SwingUtilities.getWindowAncestor(parent);
    RootPaneContainer host = owner instanceof RootPaneContainer r ? r : null;
    Component old = host == null ? null : host.getGlassPane();
    boolean visible = old != null && old.isVisible();
    JPanel shade =
        new JPanel() {
          protected void paintComponent(Graphics g) {
            g.setColor(new Color(5, 34, 28, 105));
            g.fillRect(0, 0, getWidth(), getHeight());
          }
        };
    shade.setOpaque(false);
    try {
      if (host != null) {
        host.setGlassPane(shade);
        shade.setVisible(true);
      }
      d.setVisible(true);
    } finally {
      if (host != null && host.getGlassPane() == shade) {
        host.setGlassPane(old);
        old.setVisible(visible);
      }
      d.dispose();
    }
  }

  private void xuatExcel() {
    if (ban || hienThi.isEmpty() || !Session.active(session)) return;
    JFileChooser fc = new JFileChooser();
    fc.setSelectedFile(new File("PhieuNhap.xlsx"));
    fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
    if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File f = fc.getSelectedFile();
    if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) f = new File(f + ".xlsx");
    if (f.exists()
        && ThongBaoDialog.showConfirmDialog(
                this, "Ghi đè tệp hiện có?", "Excel", JOptionPane.YES_NO_OPTION)
            != 0) return;
    final File target = f;
    List<PhieuNhap> copy = List.copyOf(hienThi);
    doc(
        () -> {
          ghiExcel(target, copy);
          return copy.size();
        },
        n -> feedback("Đã xuất " + n + " phiếu ra Excel.", GREEN));
  }

  static void ghiExcel(File f, List<PhieuNhap> ds) throws IOException {
    try (XSSFWorkbook w = new XSSFWorkbook()) {
      var s = w.createSheet("Phiếu nhập");
      var h = s.createRow(0);
      var style = w.createCellStyle();
      var font = w.createFont();
      font.setBold(true);
      font.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
      style.setFont(font);
      style.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_GREEN.getIndex());
      style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
      var money = w.createCellStyle();
      money.setDataFormat(w.createDataFormat().getFormat("#,##0.## \"đ\""));
      for (int i = 0; i < COT.length; i++) {
        var cell = h.createCell(i);
        cell.setCellValue(COT[i]);
        cell.setCellStyle(style);
        s.setColumnWidth(i, (i == 2 ? 36 : 23) * 256);
      }
      int i = 1;
      for (PhieuNhap p : ds) {
        var r = s.createRow(i++);
        r.createCell(0).setCellValue(p.maPhieu());
        r.createCell(1).setCellValue(GIO.format(p.ngay()));
        r.createCell(2).setCellValue(p.nhaCungCap().ten());
        r.createCell(3).setCellValue(p.nhanVien().ten());
        r.createCell(4).setCellValue(p.soLo());
        r.createCell(5).setCellValue(p.tong().doubleValue());
        r.getCell(5).setCellStyle(money);
      }
      s.createFreezePane(0, 1);
      s.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, ds.size(), 0, COT.length - 1));
      try (FileOutputStream out = new FileOutputStream(f)) {
        w.write(out);
      }
    }
  }
}
