package view;

import config.AIConfig;
import service.CauHinhAIService;
import util.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

/** Trang cài đặt AI (chỉ quản lý). API key không lưu lâu dài trong chương trình. */
@SuppressWarnings("serial")
public final class CaiDatAIPanel extends JPanel {
    private static final Color INK = new Color(0x193C34), MUTED = new Color(0x607671),
            GREEN = new Color(0x087857), MINT = new Color(0xDFF5E9),
            LINE = new Color(0xDFE9E4), RED = new Color(0xB23B3B);
    private final Session session = Session.get();
    private final JComboBox<String> source = new JComboBox<>(new String[]{
            "Dùng biến môi trường", "Nhập API key Gemini cho phiên này"});
    private final JTextField model = new JTextField();
    private final JPasswordField key = new JPasswordField();
    private final JLabel host = label(" ", 13, MUTED, false),
            keyHint = label(" ", 12, MUTED, false),
            current = label(" ", 15, INK, true),
            result = label("Chưa kiểm tra kết nối.", 14, MUTED, false);
    private final JButton test = button("Kiểm tra kết nối", false),
            save = button("Lưu cấu hình", true);
    private boolean busy, updating, tested;
    private SwingWorker<Void, Void> worker;

    public CaiDatAIPanel() {
        super(new BorderLayout());
        if (!Session.user().quanLy()) throw new SecurityException("Chỉ quản lý được cấu hình AI.");
        setOpaque(false);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setBorder(new EmptyBorder(0, 0, 12, 0));

        JPanel status = card(new BorderLayout(0, 8), MINT);
        status.add(label("Cấu hình đang sử dụng", 13, GREEN, true), BorderLayout.NORTH);
        status.add(current, BorderLayout.CENTER);
        status.add(label("Kiểm tra kết nối để xác nhận API có thể trả lời.", 12, MUTED, false), BorderLayout.SOUTH);
        append(stack, status, 16);

        JPanel form = card(new GridBagLayout(), Color.WHITE);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        put(form, label("Kết nối mô hình AI", 19, INK, true), c, 4);
        put(form, label("Sử dụng Gemini để giải thích dữ liệu quản lý FreshMart.", 13, MUTED, false), c, 18);
        put(form, label("Nguồn cấu hình", 14, INK, true), c, 6);
        source.setPreferredSize(new Dimension(300, 39));
        put(form, source, c, 12);
        put(form, label("Máy chủ API", 14, INK, true), c, 6);
        put(form, host, c, 12);
        put(form, label("Mã mô hình", 14, INK, true), c, 6);
        model.setPreferredSize(new Dimension(300, 39));
        put(form, model, c, 12);
        put(form, label("API key", 14, INK, true), c, 6);
        key.setPreferredSize(new Dimension(300, 39));
        key.putClientProperty("JTextField.placeholderText", "Nhập khóa API của bạn");
        put(form, key, c, 6);
        put(form, keyHint, c, 12);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(test);
        actions.add(save);
        put(form, actions, c, 0);
        append(stack, form, 14);

        JPanel feedback = card(new BorderLayout(0, 6), new Color(0xF4F8F6));
        feedback.add(label("Trạng thái kết nối", 13, INK, true), BorderLayout.NORTH);
        feedback.add(result, BorderLayout.CENTER);
        append(stack, feedback, 14);

        JPanel privacy = card(new BorderLayout(0, 7), new Color(0xF4F8F6));
        privacy.add(label("Bảo mật và chia sẻ đồ án", 15, INK, true), BorderLayout.NORTH);
        JTextArea note = new JTextArea(
                "• API key nhập ở đây chỉ có hiệu lực trong phiên đăng nhập của quản lý.\n"
                + "• Muốn giữ cấu hình lâu dài trên máy này, sử dụng 3 biến môi trường FRESHMART_AI_*.\n"
                + "• Nút kiểm tra chỉ gửi câu chào thử nghiệm, không gửi dữ liệu kinh doanh.\n"
                + "• Hỏi đáp nội bộ vẫn hoạt động khi chưa có khóa hoặc mất kết nối API.");
        note.setEditable(false);
        note.setFocusable(false);
        note.setOpaque(false);
        note.setFont(note.getFont().deriveFont(13f));
        note.setForeground(MUTED);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setRows(4);
        privacy.add(note);
        append(stack, privacy, 0);
        add(stack, BorderLayout.NORTH);

        source.addActionListener(e -> {
            if (!updating) {
                key.setText("");
                fillMode();
                changed();
            }
        });
        DocumentListener changes = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { changed(); }
            public void removeUpdate(DocumentEvent e) { changed(); }
            public void changedUpdate(DocumentEvent e) { changed(); }
        };
        model.getDocument().addDocumentListener(changes);
        key.getDocument().addDocumentListener(changes);
        test.addActionListener(e -> kiemTra());
        save.addActionListener(e -> luu());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing())
                roiTrang();
        });
        moTrang();
    }

    private static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        l.setForeground(color);
        return l;
    }

    private static JButton button(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setBackground(primary ? GREEN : Color.WHITE);
        b.setForeground(primary ? Color.WHITE : INK);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
        b.setMargin(new Insets(10, 17, 10, 17));
        b.setPreferredSize(new Dimension(182, 42));
        return b;
    }

    private static JPanel card(LayoutManager layout, Color background) {
        JPanel p = new JPanel(layout);
        p.setBackground(background);
        p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(LINE),
                new EmptyBorder(13, 18, 13, 18)));
        return p;
    }

    private static void put(JPanel panel, Component item, GridBagConstraints c, int gap) {
        c.insets = new Insets(0, 0, gap, 0);
        panel.add(item, c);
        c.gridy++;
    }

    private static void append(JPanel stack, JPanel panel, int gap) {
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        stack.add(panel);
        if (gap > 0) stack.add(Box.createVerticalStrut(gap));
    }

    private boolean active() {
        return Session.active(session) && Session.user().quanLy();
    }

    private boolean manual() { return source.getSelectedIndex() == 1; }

    private AIConfig envOrNull() {
        try { return CauHinhAIService.tuMoiTruong(session); }
        catch (IllegalArgumentException ex) { return null; }
    }

    private void status() {
        try {
            AIConfig cfg = CauHinhAIService.hienTai(session);
            current.setText(cfg == null ? "Chưa cấu hình API • Hỏi đáp nội bộ"
                    : (session.cauHinhAI() == null ? "Biến môi trường • " : "Phiên quản lý • ") + cfg.model());
        } catch (IllegalArgumentException ex) {
            current.setText("Biến môi trường chưa hợp lệ • Hỏi đáp nội bộ");
        }
    }

    void moTrang() {
        if (!active() || busy) return;
        updating = true;
        key.setText("");
        source.setSelectedIndex(session.cauHinhAI() != null || envOrNull() == null ? 1 : 0);
        fillMode();
        updating = false;
        tested = false;
        status();
        setResult("Chưa kiểm tra kết nối.", MUTED);
    }

    void roiTrang() {
        if (worker != null) {
            SwingWorker<Void, Void> old = worker;
            worker = null;
            old.cancel(true);
        }
        busy = false;
        key.setText("");
        tested = false;
        capNhatNut();
        setResult("Chưa kiểm tra kết nối.", MUTED);
    }

    private void fillMode() {
        if (!active()) return;
        boolean previous = updating;
        updating = true;
        AIConfig cfg = manual() ? session.cauHinhAI() : envOrNull();
        host.setText(manual() ? "Google Gemini • generativelanguage.googleapis.com"
                : cfg == null ? "Chưa có cấu hình biến môi trường hợp lệ."
                                : cfg.endpoint().getHost());
        model.setText(cfg == null ? (manual() ? CauHinhAIService.MODEL_MAC_DINH : "") : cfg.model());
        keyHint.setText(manual()
                ? (cfg == null ? "Khóa được che và chỉ lưu trong phiên hiện tại."
                        : "Đã có khóa trong phiên; để trống để sử dụng lại.")
                : "Khóa lấy từ biến môi trường, không hiển thị ra màn hình.");
        updating = previous;
        capNhatNut();
    }

    private void capNhatNut() {
        source.setEnabled(!busy);
        model.setEditable(manual() && !busy);
        key.setEnabled(manual() && !busy);
        test.setEnabled(!busy);
        save.setEnabled(!busy);
    }

    private void changed() {
        if (!updating) {
            tested = false;
            if (!busy) setResult("Chưa kiểm tra kết nối với cấu hình này.", MUTED);
        }
    }

    private void setResult(String text, Color color) {
        result.setText(text);
        result.setForeground(color);
    }

    private AIConfig input() {
        if (!manual()) return CauHinhAIService.tuMoiTruong(session);
        char[] password = key.getPassword();
        try { return CauHinhAIService.taoGemini(session, model.getText(), password); }
        finally { Arrays.fill(password, '\0'); }
    }

    private void kiemTra() {
        if (busy || !active()) return;
        AIConfig cfg;
        try {
            cfg = input();
            if (cfg == null) throw new IllegalArgumentException("Chưa có biến môi trường AI. Nhập khóa hoặc cấu hình lại.");
        } catch (IllegalArgumentException ex) {
            setResult(ex.getMessage(), RED);
            return;
        }
        busy = true;
        tested = false;
        capNhatNut();
        setResult("Đang kiểm tra kết nối…", MUTED);
        worker = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                CauHinhAIService.kiemTraKetNoi(session, cfg);
                return null;
            }
            @Override protected void done() {
                if (worker != this) return;
                busy = false;
                worker = null;
                if (!active()) return;
                capNhatNut();
                try {
                    get();
                    tested = true;
                    setResult("Kết nối thành công • Mô hình đã trả lời.", GREEN);
                } catch (Exception ex) {
                    Throwable cause = ex instanceof ExecutionException ? ex.getCause() : ex;
                    setResult(cause instanceof java.io.IOException ? cause.getMessage()
                            : "Không kiểm tra được kết nối. Hãy thử lại.", RED);
                }
            }
        };
        worker.execute();
    }

    private void luu() {
        if (busy || !active()) return;
        boolean ok = tested;
        try {
            if (manual()) CauHinhAIService.luuTrongPhien(session, input());
            else CauHinhAIService.dungMoiTruong(session);
            updating = true;
            key.setText("");
            fillMode();
            updating = false;
            status();
            tested = ok;
            setResult(manual()
                    ? (ok ? "Đã lưu trong phiên • Kết nối thành công."
                          : "Đã lưu trong phiên • Hãy kiểm tra kết nối.")
                    : (ok ? "Đã sử dụng biến môi trường • Kết nối thành công."
                          : "Đã chuyển sang biến môi trường."), GREEN);
        } catch (IllegalArgumentException ex) {
            updating = false;
            setResult(ex.getMessage(), RED);
        }
    }
}