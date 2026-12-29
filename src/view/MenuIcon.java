package view;

import java.awt.*;
import java.awt.geom.*;

import javax.swing.Icon;

public final class MenuIcon implements Icon {
    private final Shape path;
    private final Color color;

    public MenuIcon(String name, Color color) {
        this.color = color;
        this.path = shape(name);
    }

    public int getIconWidth() {
        return 21;
    }

    public int getIconHeight() {
        return 21;
    }

    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(.875, .875);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
        g.dispose();
    }

    private static Shape shape(String name) {
        Path2D.Double p = new Path2D.Double();
        switch (name) {
            case "Tổng quan" -> {
                p.moveTo(3.0, 3.0);
                p.lineTo(10.0, 3.0);
                p.lineTo(10.0, 10.0);
                p.lineTo(3.0, 10.0);
                p.closePath();
                p.moveTo(14.0, 3.0);
                p.lineTo(21.0, 3.0);
                p.lineTo(21.0, 10.0);
                p.lineTo(14.0, 10.0);
                p.closePath();
                p.moveTo(3.0, 14.0);
                p.lineTo(10.0, 14.0);
                p.lineTo(10.0, 21.0);
                p.lineTo(3.0, 21.0);
                p.closePath();
                p.moveTo(14.0, 14.0);
                p.lineTo(21.0, 14.0);
                p.lineTo(21.0, 21.0);
                p.lineTo(14.0, 21.0);
                p.closePath();
            }
            case "Bán hàng" -> {
                p.moveTo(2.0, 3.0);
                p.lineTo(5.0, 3.0);
                p.lineTo(8.0, 16.0);
                p.lineTo(19.0, 16.0);
                p.lineTo(22.0, 7.0);
                p.lineTo(6.0, 7.0);
                p.moveTo(9.0, 20.0);
                p.append(new Ellipse2D.Double(9.0, 19.0, 2.0, 2.0), false);
                p.moveTo(17.0, 20.0);
                p.append(new Ellipse2D.Double(17.0, 19.0, 2.0, 2.0), false);
                p.moveTo(12.0, 3.0);
                p.lineTo(12.0, 11.0);
                p.moveTo(8.0, 7.0);
                p.lineTo(16.0, 7.0);
            }
            case "Quản lý thực phẩm" -> {
                p.moveTo(4.0, 20.0);
                p.curveTo(1.0, 5.0, 13.0, 7.0, 21.0, 3.0);
                p.curveTo(21.0, 17.0, 15.0, 22.0, 4.0, 20.0);
                p.closePath();
                p.moveTo(3.0, 22.0);
                p.lineTo(15.0, 10.0);
            }
            case "Danh mục" -> {
                p.moveTo(3.0, 6.0);
                p.quadTo(3.0, 4.0, 5.0, 4.0);
                p.lineTo(10.0, 4.0);
                p.lineTo(13.0, 7.0);
                p.lineTo(19.0, 7.0);
                p.quadTo(21.0, 7.0, 21.0, 9.0);
                p.lineTo(21.0, 18.0);
                p.quadTo(21.0, 20.0, 19.0, 20.0);
                p.lineTo(5.0, 20.0);
                p.quadTo(3.0, 20.0, 3.0, 18.0);
                p.closePath();
                p.moveTo(3.0, 10.0);
                p.lineTo(21.0, 10.0);
            }
            case "Đơn vị tính" -> {
                p.moveTo(2.0, 15.0);
                p.lineTo(15.0, 2.0);
                p.lineTo(22.0, 9.0);
                p.lineTo(9.0, 22.0);
                p.closePath();
                p.moveTo(6.0, 11.0);
                p.lineTo(9.0, 14.0);
                p.moveTo(9.0, 8.0);
                p.lineTo(11.0, 10.0);
                p.moveTo(12.0, 5.0);
                p.lineTo(15.0, 8.0);
            }
            case "Nhập hàng" -> {
                p.moveTo(3.0, 11.0);
                p.lineTo(3.0, 20.0);
                p.lineTo(21.0, 20.0);
                p.lineTo(21.0, 11.0);
                p.moveTo(3.0, 15.0);
                p.lineTo(8.0, 15.0);
                p.lineTo(10.0, 17.0);
                p.lineTo(14.0, 17.0);
                p.lineTo(16.0, 15.0);
                p.lineTo(21.0, 15.0);
                p.moveTo(12.0, 2.0);
                p.lineTo(12.0, 12.0);
                p.moveTo(8.0, 8.0);
                p.lineTo(12.0, 12.0);
                p.lineTo(16.0, 8.0);
            }
            case "Kho hàng" -> {
                p.moveTo(2.0, 21.0);
                p.lineTo(2.0, 8.0);
                p.lineTo(12.0, 3.0);
                p.lineTo(22.0, 8.0);
                p.lineTo(22.0, 21.0);
                p.lineTo(2.0, 21.0);
                p.closePath();
                p.moveTo(6.0, 21.0);
                p.lineTo(6.0, 11.0);
                p.lineTo(18.0, 11.0);
                p.lineTo(18.0, 21.0);
                p.moveTo(6.0, 14.0);
                p.lineTo(18.0, 14.0);
                p.moveTo(6.0, 17.0);
                p.lineTo(18.0, 17.0);
            }
            case "Hạn sử dụng" -> {
                p.moveTo(21.0, 12.0);
                p.append(new Ellipse2D.Double(3.0, 3.0, 18.0, 18.0), false);
                p.moveTo(12.0, 6.0);
                p.lineTo(12.0, 12.0);
                p.lineTo(16.0, 14.0);
            }
            case "Hủy thực phẩm" -> {
                p.moveTo(3.0, 6.0);
                p.lineTo(21.0, 6.0);
                p.moveTo(9.0, 6.0);
                p.lineTo(9.0, 3.0);
                p.lineTo(15.0, 3.0);
                p.lineTo(15.0, 6.0);
                p.moveTo(5.0, 6.0);
                p.lineTo(6.0, 21.0);
                p.lineTo(18.0, 21.0);
                p.lineTo(19.0, 6.0);
                p.moveTo(10.0, 10.0);
                p.lineTo(10.0, 17.0);
                p.moveTo(14.0, 10.0);
                p.lineTo(14.0, 17.0);
            }
            case "Hóa đơn" -> {
                p.moveTo(5.0, 2.0);
                p.lineTo(8.0, 4.0);
                p.lineTo(12.0, 2.0);
                p.lineTo(16.0, 4.0);
                p.lineTo(19.0, 2.0);
                p.lineTo(19.0, 22.0);
                p.lineTo(16.0, 20.0);
                p.lineTo(12.0, 22.0);
                p.lineTo(8.0, 20.0);
                p.lineTo(5.0, 22.0);
                p.closePath();
                p.moveTo(9.0, 8.0);
                p.lineTo(15.0, 8.0);
                p.moveTo(9.0, 12.0);
                p.lineTo(15.0, 12.0);
                p.moveTo(9.0, 16.0);
                p.lineTo(12.0, 16.0);
            }
            case "Khách hàng" -> {
                p.moveTo(13.0, 8.0);
                p.append(new Ellipse2D.Double(5.0, 4.0, 8.0, 8.0), false);
                p.moveTo(2.0, 20.0);
                p.quadTo(2.0, 15.0, 9.0, 15.0);
                p.quadTo(16.0, 15.0, 16.0, 20.0);
                p.moveTo(16.0, 5.0);
                p.quadTo(22.0, 8.0, 16.0, 11.0);
                p.moveTo(18.0, 15.0);
                p.quadTo(22.0, 16.0, 22.0, 20.0);
            }
            case "Nhà cung cấp" -> {
                p.moveTo(2.0, 17.0);
                p.lineTo(2.0, 5.0);
                p.lineTo(14.0, 5.0);
                p.lineTo(14.0, 17.0);
                p.lineTo(9.0, 17.0);
                p.moveTo(4.0, 17.0);
                p.lineTo(2.0, 17.0);
                p.moveTo(14.0, 8.0);
                p.lineTo(18.0, 8.0);
                p.lineTo(22.0, 13.0);
                p.lineTo(22.0, 17.0);
                p.lineTo(20.0, 17.0);
                p.moveTo(14.0, 17.0);
                p.lineTo(16.0, 17.0);
                p.moveTo(9.0, 18.0);
                p.append(new Ellipse2D.Double(4.0, 15.5, 5.0, 5.0), false);
                p.moveTo(21.0, 18.0);
                p.append(new Ellipse2D.Double(16.0, 15.5, 5.0, 5.0), false);
            }
            case "Khuyến mãi" -> {
                p.moveTo(3.0, 3.0);
                p.lineTo(13.0, 3.0);
                p.lineTo(22.0, 12.0);
                p.lineTo(12.0, 22.0);
                p.lineTo(3.0, 13.0);
                p.closePath();
                p.moveTo(9.0, 8.0);
                p.append(new Ellipse2D.Double(7.0, 7.0, 2.0, 2.0), false);
                p.moveTo(11.0, 16.0);
                p.lineTo(16.0, 11.0);
                p.moveTo(11.0, 11.0);
                p.lineTo(11.1, 11.0);
                p.moveTo(16.0, 16.0);
                p.lineTo(16.1, 16.0);
            }
            case "Nhân viên" -> {
                p.moveTo(9.0, 5.0);
                p.lineTo(4.0, 5.0);
                p.quadTo(2.0, 5.0, 2.0, 7.0);
                p.lineTo(2.0, 19.0);
                p.lineTo(22.0, 19.0);
                p.lineTo(22.0, 7.0);
                p.quadTo(22.0, 5.0, 20.0, 5.0);
                p.lineTo(15.0, 5.0);
                p.moveTo(9.0, 3.0);
                p.lineTo(15.0, 3.0);
                p.lineTo(15.0, 7.0);
                p.lineTo(9.0, 7.0);
                p.closePath();
                p.moveTo(11.0, 12.0);
                p.append(new Ellipse2D.Double(7.0, 10.0, 4.0, 4.0), false);
                p.moveTo(5.0, 17.0);
                p.quadTo(9.0, 12.0, 13.0, 17.0);
                p.moveTo(15.0, 11.0);
                p.lineTo(19.0, 11.0);
                p.moveTo(15.0, 15.0);
                p.lineTo(18.0, 15.0);
            }
            case "Tài khoản" -> {
                p.moveTo(12.0, 2.0);
                p.quadTo(17.0, 5.0, 21.0, 5.0);
                p.lineTo(21.0, 11.0);
                p.quadTo(21.0, 18.0, 12.0, 22.0);
                p.quadTo(3.0, 18.0, 3.0, 11.0);
                p.lineTo(3.0, 5.0);
                p.quadTo(7.0, 5.0, 12.0, 2.0);
                p.closePath();
                p.moveTo(8.0, 12.0);
                p.lineTo(11.0, 15.0);
                p.lineTo(16.0, 9.0);
            }
            case "Thống kê" -> {
                p.moveTo(3.0, 3.0);
                p.lineTo(3.0, 21.0);
                p.lineTo(21.0, 21.0);
                p.moveTo(8.0, 16.0);
                p.lineTo(8.0, 11.0);
                p.moveTo(13.0, 16.0);
                p.lineTo(13.0, 5.0);
                p.moveTo(18.0, 16.0);
                p.lineTo(18.0, 8.0);
            }
            case "Trợ lý AI" -> {
                p.moveTo(12, 2); p.lineTo(14.5, 9.5); p.lineTo(22, 12);
                p.lineTo(14.5, 14.5); p.lineTo(12, 22);
                p.lineTo(9.5, 14.5); p.lineTo(2, 12);
                p.lineTo(9.5, 9.5); p.closePath();
                p.moveTo(20, 2); p.lineTo(20, 7);
                p.moveTo(17.5, 4.5); p.lineTo(22.5, 4.5);
            }
            case "Cài đặt" -> {
                p.moveTo(9.0, 3.0);
                p.lineTo(10.0, 2.0);
                p.lineTo(14.0, 2.0);
                p.lineTo(15.0, 5.0);
                p.lineTo(18.0, 6.0);
                p.lineTo(21.0, 7.0);
                p.lineTo(22.0, 11.0);
                p.lineTo(20.0, 13.0);
                p.lineTo(21.0, 17.0);
                p.lineTo(18.0, 20.0);
                p.lineTo(14.0, 19.0);
                p.lineTo(12.0, 22.0);
                p.lineTo(8.0, 21.0);
                p.lineTo(7.0, 18.0);
                p.lineTo(3.0, 17.0);
                p.lineTo(2.0, 13.0);
                p.lineTo(4.0, 10.0);
                p.lineTo(3.0, 7.0);
                p.lineTo(6.0, 5.0);
                p.lineTo(9.0, 6.0);
                p.closePath();
                p.moveTo(16.0, 12.0);
                p.append(new Ellipse2D.Double(8.0, 8.0, 8.0, 8.0), false);
            }
            case "Đăng xuất" -> {
                p.moveTo(10.0, 3.0);
                p.lineTo(4.0, 3.0);
                p.lineTo(4.0, 21.0);
                p.lineTo(10.0, 21.0);
                p.moveTo(9.0, 12.0);
                p.lineTo(22.0, 12.0);
                p.moveTo(17.0, 7.0);
                p.lineTo(22.0, 12.0);
                p.lineTo(17.0, 17.0);
            }
            case "Thu gọn" -> {
                p.moveTo(3.0, 4.0);
                p.lineTo(21.0, 4.0);
                p.lineTo(21.0, 20.0);
                p.lineTo(3.0, 20.0);
                p.closePath();
                p.moveTo(9.0, 4.0);
                p.lineTo(9.0, 20.0);
                p.moveTo(17.0, 9.0);
                p.lineTo(14.0, 12.0);
                p.lineTo(17.0, 15.0);
            }
            case "Mở rộng" -> {
                p.moveTo(3.0, 4.0);
                p.lineTo(21.0, 4.0);
                p.lineTo(21.0, 20.0);
                p.lineTo(3.0, 20.0);
                p.closePath();
                p.moveTo(9.0, 4.0);
                p.lineTo(9.0, 20.0);
                p.moveTo(14.0, 9.0);
                p.lineTo(17.0, 12.0);
                p.lineTo(14.0, 15.0);
            }
            default -> p.append(new Ellipse2D.Double(5, 5, 14, 14), false);
        }
        return p;
    }
}
