package view;

import static view.KhuyenMaiPanel.*;

import dao.KhuyenMaiDAO.Data;

import model.*;

import service.KhuyenMaiService;

import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.table.*;
import javax.swing.text.*;

@SuppressWarnings("serial")
public class KhuyenMaiDialog extends JPanel {
    private final JTextField name = new JTextField(),
            pct = new JTextField(),
            start = new JTextField(),
            end = new JTextField(),
            search = new JTextField();
    private final JCheckBox active = new JCheckBox("Áp dụng trong thời gian đã chọn", true);
    private final JLabel error = label(" ", 14, RED), count = label("", 14, GREEN);
    private final Set<Integer> chosen = new HashSet<>();
    private List<ChiTietKhuyenMai> visible = List.of();
    private final Data data;
    private final int id;
    private KhuyenMai result;
    private final AbstractTableModel products =
            new AbstractTableModel() {
                public int getRowCount() {
                    return visible.size();
                }

                public int getColumnCount() {
                    return 3;
                }

                public String getColumnName(int c) {
                    return new String[] {"Chọn", "Sản phẩm", "Giá bán"}[c];
                }

                public Class<?> getColumnClass(int c) {
                    return c == 0 ? Boolean.class : String.class;
                }

                public Object getValueAt(int r, int c) {
                    var p = visible.get(r);
                    return c == 0
                            ? chosen.contains(p.id())
                            : c == 1
                                    ? p.ma() + "   " + p.ten() + (p.bat() ? "" : " (ngừng bán)")
                                    : money(p.gia()) + "/" + p.dv();
                }

                public boolean isCellEditable(int r, int c) {
                    return c == 0;
                }

                public void setValueAt(Object v, int r, int c) {
                    int key = visible.get(r).id();
                    if (Boolean.TRUE.equals(v)) chosen.add(key);
                    else chosen.remove(key);
                    count.setText("Đã chọn " + chosen.size());
                    fireTableRowsUpdated(r, r);
                }
            };

    static KhuyenMai mo(Component parent, Data data, KhuyenMai k) {
        var d =
                new JDialog(
                        SwingUtilities.getWindowAncestor(parent),
                        "Khuyến mãi",
                        Dialog.ModalityType.APPLICATION_MODAL);
        var ui = new KhuyenMaiDialog(data, k);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        d.setContentPane(scroll(ui));
        d.getRootPane()
                .registerKeyboardAction(
                        e -> d.dispose(),
                        KeyStroke.getKeyStroke("ESCAPE"),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        var bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(760, bounds.width - 20), Math.min(810, bounds.height - 20));
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return ui.result;
    }

    private JPanel field(String s, JTextField t) {
        var p = box(new BorderLayout(0, 6), null, 0);
        p.add(label(s, 14, DARK), BorderLayout.NORTH);
        t.setPreferredSize(new Dimension(170, 41));
        p.add(t);
        return p;
    }

    KhuyenMaiDialog(Data d, KhuyenMai k) {
        data = d;
        id = k == null ? 0 : k.id();
        setLayout(new BorderLayout(0, 17));
        setBackground(WHITE);
        setBorder(new javax.swing.border.EmptyBorder(23, 30, 20, 30));
        var top = box(new BorderLayout(0, 15), null, 0);
        top.add(
                label(k == null ? "Tạo khuyến mãi" : "Chỉnh sửa " + k.ma(), 23, DARK),
                BorderLayout.NORTH);
        top.add(field("Tên chương trình *", name));
        var fields = box(new GridLayout(1, 3, 14, 0), null, 0);
        fields.add(field("Mức giảm (%) *", pct));
        fields.add(field("Ngày bắt đầu *", start));
        fields.add(field("Ngày kết thúc *", end));
        top.add(fields, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        ((AbstractDocument) pct.getDocument())
                .setDocumentFilter(
                        new DocumentFilter() {
                            public void insertString(
                                    FilterBypass b, int off, String s, AttributeSet a)
                                    throws BadLocationException {
                                replace(b, off, 0, s, a);
                            }

                            public void replace(
                                    FilterBypass b, int off, int len, String s, AttributeSet a)
                                    throws BadLocationException {
                                String v =
                                        new StringBuilder(
                                                        b.getDocument()
                                                                .getText(
                                                                        0,
                                                                        b.getDocument()
                                                                                .getLength()))
                                                .replace(off, off + len, s == null ? "" : s)
                                                .toString();
                                if (v.isEmpty()
                                        || v.matches("[0-9]{1,3}([.,][0-9]{0,2})?")
                                                && new BigDecimal(v.replace(',', '.'))
                                                                .compareTo(BigDecimal.valueOf(100))
                                                        <= 0) {
                                    super.replace(b, off, len, s, a);
                                    error.setText(" ");
                                } else
                                    error.setText(
                                            "Chỉ nhập từ 0 đến 100 với tối đa 2 số thập phân.");
                            }
                        });
        start.setText(DATE.format(k == null ? d.ngay() : k.tu()));
        end.setText(DATE.format(k == null ? d.ngay().plusDays(7) : k.den()));
        if (k != null) {
            name.setText(k.ten());
            pct.setText(k.giam().toPlainString());
            active.setSelected(k.bat());
            chosen.addAll(k.sp());
        }
        var center = box(new BorderLayout(0, 9), null, 0);
        var tools = box(new BorderLayout(0, 8), null, 0);
        tools.add(row(label("Sản phẩm áp dụng *", 17, DARK), count), BorderLayout.NORTH);
        search.putClientProperty("JTextField.placeholderText", "Tìm mã hoặc tên sản phẩm…");
        search.setPreferredSize(new Dimension(200, 40));
        tools.add(search);
        center.add(tools, BorderLayout.NORTH);
        JTable table = new JTable(products) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component cell = super.prepareRenderer(renderer, row, col);
                boolean checked = Boolean.TRUE.equals(getValueAt(row, 0));
                cell.setBackground(checked ? new Color(0xDCFAE9)
                        : isRowSelected(row) ? new Color(0xEFF5F3) : Color.WHITE);
                cell.setForeground(checked ? new Color(0x064C37) : new Color(0x193C34));
                if (cell instanceof JLabel label) {
                    label.setFont(getFont().deriveFont(checked ? Font.BOLD : Font.PLAIN));
                    label.setToolTipText(String.valueOf(getValueAt(row, col)));
                }
                return cell;
            }
        };
        table.setSelectionForeground(new Color(0x193C34));
        table.setSelectionBackground(new Color(0xEFF5F3));
        table.setRowHeight(45);
        table.setShowGrid(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(320);
        table.setPreferredScrollableViewportSize(new Dimension(600, 200));
        center.add(scroll(table));
        add(center);
        active.setOpaque(false);
        center.add(active, BorderLayout.SOUTH);
        var foot = box(new BorderLayout(0, 9), null, 0);
        foot.add(error, BorderLayout.NORTH);
        var actions = box(new GridLayout(1, 2, 12, 0), null, 0);
        actions.add(btn("Hủy", BG, DARK, () -> SwingUtilities.getWindowAncestor(this).dispose()));
        actions.add(btn("Lưu chương trình", GREEN, WHITE, this::save));
        foot.add(actions);
        add(foot, BorderLayout.SOUTH);
        listen(search, this::find);
        find();
    }

    private void find() {
        String q = norm(search.getText().strip());
        visible =
                data.sp().values().stream()
                        .filter(
                                p ->
                                        (p.bat() || chosen.contains(p.id()))
                                                && norm(p.ma() + " " + p.ten()).contains(q))
                        .toList();
        products.fireTableDataChanged();
        count.setText("Đã chọn " + chosen.size());
    }

    private void save() {
        try {
            var k =
                    new KhuyenMai(
                            id,
                            name.getText().strip(),
                            new BigDecimal(pct.getText().replace(',', '.')),
                            LocalDate.parse(start.getText().strip(), DATE),
                            LocalDate.parse(end.getText().strip(), DATE),
                            active.isSelected(),
                            chosen);
            KhuyenMaiService.kiemTra(k);
            result = k;
            SwingUtilities.getWindowAncestor(this).dispose();
        } catch (DateTimeException e) {
            error.setText("Ngày không hợp lệ. Nhập theo dd/MM/yyyy.");
        } catch (NumberFormatException e) {
            error.setText("Nhập mức giảm từ 0 đến 100%.");
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
        }
    }
}
