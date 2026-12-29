package service;

import model.*;
import dao.KhoHangDAO;
import java.io.*;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.*;
import java.time.LocalDate;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;

public class KhoHangService {
    public List<TonKho> tai() throws SQLException {
        return new KhoHangDAO().layDanhSach();
    }
    private String key(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replace('đ','d');
    }
    public boolean khop(TonKho sp,LoHang lo,String tu) {
        String text=sp.ma()+" "+sp.ten()+" "+Objects.toString(sp.maVach(),"");
        if(lo!=null) text+=" "+lo.ma()+" "+Objects.toString(lo.maNSX(),"")+" "+lo.nhaCungCap();
        return key(text).contains(key(tu.trim()));
    }
    public void xuat(File file,String ten,String[] cot,List<Object[]> ds) throws IOException, SQLException {
        // Kiểm tra quyền tại tầng xử lý, không chỉ ẩn nút trên giao diện.
        try (var cn = util.PhanQuyen.ketNoi(true)) { /* xác thực phiên */ }
        try(XSSFWorkbook w=new XSSFWorkbook()) {
            Sheet sheet=w.createSheet(ten);
            CellStyle header=w.createCellStyle();
            Font font=w.createFont();
            font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());
            header.setFont(font);
            header.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle ngay=w.createCellStyle();
            ngay.setDataFormat(w.createDataFormat().getFormat("dd/mm/yyyy"));
            Row h=sheet.createRow(0);
            for(int i=0;i<cot.length;i++){
                Cell c=h.createCell(i);
                c.setCellValue(cot[i]);c.setCellStyle(header);
                sheet.setColumnWidth(i,(cot[i].equals("Thực phẩm")?32:22)*256);
            }
            int index=1;
            for(Object[] dong:ds){
                Row r=sheet.createRow(index++);
                for(int i=0;i<dong.length;i++){
                    Cell c=r.createCell(i);
                    Object v=dong[i];
                    if(v instanceof Number n) c.setCellValue(n.doubleValue());
                    else if(v instanceof LocalDate d){c.setCellValue(d);c.setCellStyle(ngay);}
                    else c.setCellValue(Objects.toString(v,""));
                }
            }
            sheet.createFreezePane(0,1);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0,ds.size(),0,cot.length-1));
            try(FileOutputStream out=new FileOutputStream(file)){w.write(out);}
        }
    }
}
