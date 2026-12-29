package service;

import model.ThongKe;
import model.ThongKe.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.*;
import java.util.*;

public class ThongKeService {
    public ThongKe tai(LocalDate a, LocalDate b) throws SQLException {
        if (a == null || b == null || a.isAfter(b) || a.getYear() < 1 || b.getYear() > 9998)
            throw new IllegalArgumentException(
                    "Kiểm tra khoảng ngày. Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
        var data = new dao.ThongKeDAO().tai(a, b);
        if (a.plusYears(1).isBefore(b)) return data;
        var map = new HashMap<LocalDate, Ngay>();
        for (var d : data.ngay()) map.put(d.date(), d);
        return new ThongKe(
                a.datesUntil(b.plusDays(1))
                        .map(
                                d ->
                                        map.getOrDefault(
                                                d,
                                                new Ngay(d, 0, BigDecimal.ZERO, BigDecimal.ZERO)))
                        .toList(),
                data.hang(),
                data.huy());
    }

    public void xuat(java.io.File f, String tab, String[] cols, List<Object[]> rows)
            throws Exception {
        if (!util.PhanQuyen.quanLy()) throw new SecurityException("Chỉ quản lý được xuất báo cáo.");
        new KhoHangService().xuat(f, tab, cols, rows);
    }
}
