package main;

import java.awt.Color;
import java.awt.Font;

import javax.swing.*;

import com.formdev.flatlaf.FlatLightLaf;

import view.LoginFrame;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            FlatLightLaf.setup();

            // Font chữ mặc định
            UIManager.put(
                    "defaultFont",
                    new Font("Segoe UI", Font.PLAIN, 14)
            );

            // Bo góc
            UIManager.put("Button.arc", 16);
            UIManager.put("Component.arc", 16);
            UIManager.put("TextComponent.arc", 16);

            // Màu sắc khi focus
            UIManager.put(
                    "Component.focusColor",
                    new Color(187, 247, 208)
            );

            UIManager.put(
                    "Component.focusedBorderColor",
                    new Color(22, 163, 74)
            );

            UIManager.put("Component.focusWidth", 1);

            // Cấu hình thanh cuộn
            UIManager.put("ScrollBar.width", 10);

            UIManager.put("ScrollBar.thumbArc", 999);

            UIManager.put("ScrollBar.trackArc", 999);

            // Cấu hình bảng
            UIManager.put("Table.rowHeight", 38);

            UIManager.put(
                    "Table.selectionBackground",
                    new Color(220, 252, 231)
            );

            // Khởi động phần mềm
            new LoginFrame().setVisible(true);
        });
    }
}