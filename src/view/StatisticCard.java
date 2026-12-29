package view;

import java.awt.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class StatisticCard extends RoundedPanel {

    private static final long serialVersionUID = 1L;

    private JLabel lblValue;

    public StatisticCard(
            String title,
            String value,
            String description,
            Color color) {

        super(22);

        setLayout(new BorderLayout());

        setBackground(Color.WHITE);

        setBorder(new EmptyBorder(20, 18, 20, 18));

        // Thanh màu trang trí
        RoundedPanel colorBar = new RoundedPanel(6);

        colorBar.setBackground(color);

        colorBar.setPreferredSize(new Dimension(5, 0));

        JPanel content = new JPanel();

        content.setOpaque(false);

        content.setLayout(
                new BoxLayout(content, BoxLayout.Y_AXIS)
        );

        content.setBorder(
                new EmptyBorder(0, 14, 0, 0)
        );

        // Tiêu đề
        JLabel lblTitle = new JLabel(title);

        lblTitle.setFont(
                new Font("Segoe UI", Font.PLAIN, 15)
        );

        lblTitle.setForeground(
                new Color(100, 116, 139)
        );

        // Giá trị
        lblValue = new JLabel(value);

        lblValue.setFont(
                new Font("Segoe UI", Font.BOLD, 25)
        );

        lblValue.setForeground(color);

        // Mô tả
        JLabel lblDescription = new JLabel(description);

        lblDescription.setFont(
                new Font("Segoe UI", Font.PLAIN, 12)
        );

        lblDescription.setForeground(
                new Color(100, 116, 139)
        );

        content.add(Box.createVerticalGlue());

        content.add(lblTitle);

        content.add(Box.createVerticalStrut(10));

        content.add(lblValue);

        content.add(Box.createVerticalStrut(10));

        content.add(lblDescription);

        content.add(Box.createVerticalGlue());

        add(colorBar, BorderLayout.WEST);

        add(content, BorderLayout.CENTER);
    }

    public void setValue(String value) {

        lblValue.setText(value);
    }
}