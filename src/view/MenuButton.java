package view;

import java.awt.*;
import java.awt.event.*;

import javax.swing.*;

@SuppressWarnings("serial")
public class MenuButton extends JButton {
    private final MenuIcon normal, active;
    private boolean compact;

    public MenuButton(String name) {
        super(name);
        normal = new MenuIcon(name, new Color(0xa1d5c4));
        active = new MenuIcon(name, new Color(0x074d38));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setSelectedMenu(false);
        addFocusListener(
                new FocusAdapter() {
                    public void focusGained(FocusEvent e) {
                        scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
                    }
                });
    }

    public void setSelectedMenu(boolean value) {
        setSelected(value);
        setFont(new Font("Segoe UI", value ? Font.BOLD : Font.PLAIN, 16));
        setForeground(value ? new Color(0x074d38) : new Color(0xeff9f5));
        repaint();
    }

    void compact(boolean b) {
        compact = b;
        setToolTipText(b ? getText() : null);
        repaint();
    }

    protected void paintComponent(Graphics graphics) {
        var g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        if (isSelected() || getModel().isRollover() || getModel().isPressed()) {
            g.setColor(isSelected() ? new Color(0xc4f5cd) : new Color(0x176355));
            g.fillRoundRect(0, 1, w, h - 2, 15, 15);
        }
        if (hasFocus()) {
            g.setColor(new Color(0x86dca7));
            g.drawRoundRect(1, 2, w - 3, h - 5, 15, 15);
        }
        (isSelected() ? active : normal)
                .paintIcon(this, g, compact ? (w - 21) / 2 : 13, (h - 21) / 2);
        if (!compact) {
            g.setColor(getForeground());
            g.setFont(getFont());
            var fm = g.getFontMetrics();
            g.drawString(getText(), 49, (h + fm.getAscent() - fm.getDescent()) / 2);
            if (isSelected()) {
                g.setStroke(new BasicStroke(2));
                g.drawPolyline(
                        new int[] {w - 21, w - 17, w - 21},
                        new int[] {h / 2 - 4, h / 2, h / 2 + 4},
                        3);
            }
        }
        g.dispose();
    }
}
