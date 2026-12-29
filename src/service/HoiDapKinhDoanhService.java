package service;

import dao.HoiDapKinhDoanhDAO;
import model.HoiDapKinhDoanh.*;
import model.DuBaoAI.KetQua;
import java.math.*;
import java.sql.SQLException;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.regex.*;
import java.util.function.Consumer;

/** Nhận diện câu hỏi và tính kết quả từ dữ liệu SQL thực tế, không để LLM tự tính số liệu. */
public final class HoiDapKinhDoanhService {
    private final HoiDapKinhDoanhDAO dao = new HoiDapKinhDoanhDAO();
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter NHAP_NGAY =
        DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2}/\\d{1,2}/\\d{4})(?!\\d)");
    private static final Pattern MONTH = Pattern.compile("\\bthang\\s+(\\d{1,2})(?:(?:\\s+nam\\s+|\\s*/\\s*)(\\d{4}))?\\b");
    private static final Pattern YEAR = Pattern.compile("\\bnam\\s+(\\d{4})\\b");
    private static final Pattern DAYS = Pattern.compile("\\b(\\d+)\\s+ngay\\b");
    private static final String HUONG_DAN =
        "Có thể hỏi: hôm nay, hôm qua, tuần này, tuần trước, tháng này, tháng trước, " +
        "năm nay, năm trước, 7/30/90 ngày qua hoặc từ dd/MM/yyyy đến dd/MM/yyyy.";
    private static String chuan(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replace('đ','d').replaceAll("\\s+"," ").strip();
    }
    private static boolean co(String x,String... tu) {
        for(String t:tu) if(x.contains(t)) return true; return false;
    }
    private static String so(Number n){return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(n);}
    private static String tien(BigDecimal n){return so(n)+" đ";}

    /** null nghĩa là câu hỏi không thuộc phạm vi bước kinh doanh, chuyển tiếp sang trợ lý cũ. */
    public record ChiTietTraCuu(Ky ky,List<MatHang> matHang,boolean theoSoLuong){
        public ChiTietTraCuu {matHang=List.copyOf(matHang);}
    }
    public String traLoi(String question,KetQua snapshot,boolean mau) throws SQLException {
        return traLoi(question,snapshot,mau,x->{});
    }
    public String traLoi(String question,KetQua snapshot,boolean mau,Consumer<ChiTietTraCuu> ghiNhan) throws SQLException {
        if(!util.PhanQuyen.quanLy())throw new SecurityException("Chỉ quản lý được sử dụng trợ lý AI.");
        String q=chuan(question);
        boolean rank=co(q,"ban chay","ban nhieu","ban it nhat","ban tot nhat","doanh so cao nhat","doanh so lon nhat","doanh thu cao nhat","doanh thu lon nhat","san pham top","top san pham","top thuc pham");
        boolean sales=co(q,"doanh thu","loi nhuan","hoa don","gia von","kinh doanh","doanh so","tong tien ban","ban duoc bao nhieu tien","tien ban hang");
        if(!rank&&!sales)return null;
        if(co(q,"du bao","nhap hang","nhap them","nhu cau","het han","han su dung","rui ro")&&!rank)return null;
        if(co(q,"khach hang","nhan vien","nha cung cap","khuyen mai","danh muc","phuong thuc thanh toan","thanh toan bang","ma hoa don","chi tiet hoa don","ngay nao","gio nao","theo tung ngay","theo tung thang","tung hoa don","cach lap","cach tao","lam sao","nhu the nao")
                || Pattern.compile("\\b(?:hd|sp)\\s*\\d+\\b").matcher(q).find())
            return "Câu hỏi này cần dữ liệu chi tiết ngoài phạm vi Bước 1. Hiện tại hỗ trợ doanh thu, lợi nhuận gộp, số hóa đơn và sản phẩm bán chạy của toàn cửa hàng theo thời gian.";
        if(co(q,"loi nhuan rong","loi nhuan sau thue","loi nhuan thuan"))
            return "FreshMart hiện chỉ tính lợi nhuận gộp = doanh thu thuần - giá vốn. Chưa có dữ liệu chi phí vận hành và thuế để tính lợi nhuận ròng.";
        if(co(q,"ban it nhat","doanh so thap nhat","doanh thu thap nhat","loi nhuan cao nhat","loi nhuan cua","doanh thu cua san pham","doanh thu cua thuc pham","doanh so cua","theo tung san pham"))
            return "Bước 1 hỗ trợ số liệu toàn cửa hàng và danh sách bán chạy. Chưa hỗ trợ sản phẩm bán ít nhất hoặc lợi nhuận/doanh thu riêng từng sản phẩm.";
        // Không trả tổng cửa hàng cho câu hỏi về một thực phẩm cụ thể đã thấy trong bản dự báo.
        if(!rank && snapshot!=null)
            for(var p:snapshot.duBao())if(p.ten()!=null&&!p.ten().isBlank()&&q.contains(chuan(p.ten())))
                return "Bước 1 chưa tính doanh thu riêng từng thực phẩm. Hãy hỏi tổng cửa hàng hoặc sản phẩm bán chạy theo kỳ.";
        boolean compare=co(q,"so sanh","so voi","tang hay giam","chenh lech");
        LocalDate today=mau?snapshot.ngay():dao.ngayHienTai();
        List<Ky> ky;
        try {
            ky=compare?soSanh(q,today):List.of(ky(q,today));
        } catch(IllegalArgumentException | DateTimeException e){
            return "Chưa xác định được khoảng thời gian hợp lệ. "+(e.getMessage()==null?"":e.getMessage()+" ")+HUONG_DAN;
        }
        if(mau){
            // Dữ liệu mẫu cũ chỉ có tổng 30 ngày; không lén truy vấn dữ liệu thật trong chế độ mẫu.
            Ky a=ky.get(0);
            if(!compare&&!rank&&a.tu().equals(today.minusDays(30))&&a.den().equals(today.minusDays(1))){
                var x=snapshot.kinhDoanh();
                ghiNhan.accept(new ChiTietTraCuu(a,List.of(),false));
                return "DỮ LIỆU MÔ PHỎNG — "+thoiGian(a)+"\n"
                    +switch(NguCanhHoiThoaiAI.chuDe(q)){
                        case DOANH_THU -> "• Doanh thu thuần: "+tien(x.doanhThu())+"\n";
                        case LOI_NHUAN -> "• Lợi nhuận gộp: "+tien(x.laiGop())+" (chưa trừ chi phí vận hành).\n";
                        case HOA_DON -> "• Hóa đơn đã thanh toán: "+so(x.hoaDon())+"\n";
                        case GIA_VON -> "• Giá vốn: "+tien(x.doanhThu().subtract(x.laiGop()))+"\n";
                        default -> "• Hóa đơn đã thanh toán: "+so(x.hoaDon())+"\n"
                            +"• Doanh thu thuần: "+tien(x.doanhThu())+"\n"
                            +"• Lợi nhuận gộp: "+tien(x.laiGop())+"\n";
                    }+"Dữ liệu mẫu không có chi tiết theo ngày hay số hóa đơn hủy.";
            }
            return "Đang ở chế độ DỮ LIỆU MÔ PHỎNG. Mẫu chỉ có tổng kinh doanh 30 ngày hoàn tất. "+
                "Chọn Làm mới dữ liệu để hỏi từ SQL Server theo thời gian; dữ liệu thật và mẫu không được trộn lẫn.";
        }
        if(compare){
            if(rank)return "Bước 1 chỉ so sánh tổng doanh thu, giá vốn, lợi nhuận gộp và số hóa đơn giữa hai kỳ; chưa so sánh bảng xếp hạng.";
            var a=dao.tai(ky.get(0),false);
            var b=dao.tai(ky.get(1),false);
            return soSanh(a,b,today);
        }
        var a=dao.tai(ky.get(0),rank);
        boolean theoSL=co(q,"so luong","so cai","ban nhieu");
        ghiNhan.accept(new ChiTietTraCuu(a.ky(),rank?matHangHienThi(a,theoSL):List.of(),theoSL));
        return rank?banChay(a,theoSL,today):tongTheoCauHoi(a,q,today);
    }

    static Ky ky(String q,LocalDate n){
        // Ngày cụ thể có độ ưu tiên cao nhất.
        Matcher m=DATE.matcher(q);
        var dates=new ArrayList<LocalDate>();
        while(m.find())dates.add(LocalDate.parse(m.group(),NHAP_NGAY));
        if(dates.size()>2)throw new IllegalArgumentException("Chỉ chọn một ngày hoặc một khoảng từ ngày đến ngày.");
        if(dates.size()==1){
            if(Pattern.compile("\\b(tu|den|toi)\\s+(?:ngay\\s+)?\\d{1,2}/").matcher(q).find())
                throw new IllegalArgumentException("Cần ghi đầy đủ ngày bắt đầu và ngày kết thúc.");
            return tao(dates.get(0),dates.get(0),"Ngày được hỏi",n);
        }
        if(dates.size()==2)return tao(dates.get(0),dates.get(1),"Khoảng được hỏi",n);

        LocalDate monday=n.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate month=n.withDayOfMonth(1),year=n.withDayOfYear(1);
        if(co(q,"hom nay"))return tao(n,n,"Hôm nay",n);
        if(co(q,"hom qua"))return tao(n.minusDays(1),n.minusDays(1),"Hôm qua",n);
        if(co(q,"tuan nay"))return tao(monday,n,"Tuần này",n);
        if(co(q,"tuan truoc"))return tao(monday.minusWeeks(1),monday.minusDays(1),"Tuần trước",n);
        if(co(q,"thang nay"))return tao(month,n,"Tháng này",n);
        if(co(q,"thang truoc"))return tao(month.minusMonths(1),month.minusDays(1),"Tháng trước",n);
        if(co(q,"nam nay"))return tao(year,n,"Năm nay",n);
        if(co(q,"nam truoc"))return tao(year.minusYears(1),year.minusDays(1),"Năm trước",n);
        var mm=MONTH.matcher(q);
        if(mm.find()){
            int nam=mm.group(2)==null?n.getYear():Integer.parseInt(mm.group(2));
            YearMonth ym=YearMonth.of(nam,Integer.parseInt(mm.group(1)));
            return tao(ym.atDay(1),ym.atEndOfMonth().isAfter(n)?n:ym.atEndOfMonth(),"Tháng "+ym.getMonthValue()+"/"+nam,n);
        }
        var yy=YEAR.matcher(q);
        if(yy.find()){
            int nam=Integer.parseInt(yy.group(1));
            LocalDate start=LocalDate.of(nam,1,1),end=LocalDate.of(nam,12,31);
            return tao(start,end.isAfter(n)?n:end,"Năm "+nam,n);
        }
        var dd=DAYS.matcher(q);
        if(dd.find()){
            int d=Integer.parseInt(dd.group(1));
            if(d<1||d>366)throw new IllegalArgumentException("Chọn từ 1 đến 366 ngày.");
            return tao(n.minusDays(d),n.minusDays(1),d+" ngày hoàn tất gần nhất",n);
        }
        if(co(q,"ngay mai","tuan sau","thang sau","nam sau","quy","thang ","tuan ","nam ","ngay ","/"))
            throw new IllegalArgumentException("Cách chọn thời gian này chưa được hỗ trợ.");
        return tao(n.minusDays(30),n.minusDays(1),"30 ngày hoàn tất gần nhất (mặc định)",n);
    }
    private static Ky tao(LocalDate a,LocalDate b,String ten,LocalDate now){
        if(a.getYear()<1900||b.isAfter(now))throw new IllegalArgumentException("Không truy vấn ngày trước 1900 hoặc ngày tương lai.");
        return new Ky(a,b,ten);
    }
    private static List<Ky> soSanh(String q,LocalDate n){
        // So sánh kỳ hiện tại (đến hôm nay) với kỳ trước cùng độ dài, không mặc định so tháng chưa kết thúc với cả tháng.
        if(co(q,"thang nay")&&co(q,"thang truoc")){
            LocalDate a=n.withDayOfMonth(1),b=a.minusMonths(1);
            LocalDate end=b.withDayOfMonth(Math.min(n.getDayOfMonth(),b.lengthOfMonth()));
            return List.of(tao(a,n,"Tháng này đến hôm nay",n),tao(b,end,"Tháng trước, cùng số ngày nếu có",n));
        }
        if(co(q,"tuan nay")&&co(q,"tuan truoc")){
            LocalDate a=n.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return List.of(tao(a,n,"Tuần này đến hôm nay",n),tao(a.minusWeeks(1),n.minusWeeks(1),"Tuần trước, cùng số ngày",n));
        }
        if(co(q,"hom nay")&&co(q,"hom qua"))
            return List.of(tao(n,n,"Hôm nay",n),tao(n.minusDays(1),n.minusDays(1),"Hôm qua",n));
        if(co(q,"nam nay")&&co(q,"nam truoc"))
            return List.of(tao(n.withDayOfYear(1),n,"Năm nay đến hôm nay",n),tao(n.minusYears(1).withDayOfYear(1),n.minusYears(1),"Năm trước đến cùng ngày",n));
        throw new IllegalArgumentException("Có thể so sánh hôm nay với hôm qua, tuần này với tuần trước, tháng này với tháng trước hoặc năm nay với năm trước.");
    }
    private static String thoiGian(Ky k){return k.ten()+" ("+k.tu().format(NGAY)+" – "+k.den().format(NGAY)+")";}
    private static String ghiChu(Ky k,LocalDate today){
        return k.den().equals(today)?"\nHôm nay chưa kết thúc; số liệu có thể thay đổi.":"";
    }
    private static String tong(BaoCao a,LocalDate today){
        Tong t=a.tong();
        return "Tình hình kinh doanh toàn cửa hàng — "+thoiGian(a.ky())+"\n"
            +"• Hóa đơn đã thanh toán: "+so(t.daThanhToan())+"\n"
            +"• Hóa đơn đã hủy: "+so(t.daHuy())+" (không tính vào doanh thu)\n"
            +"• Doanh thu thuần: "+tien(t.doanhThu())+"\n"
            +"• Giá vốn: "+tien(t.giaVon())+"\n"
            +"• Lợi nhuận gộp: "+tien(t.loiNhuanGop())+"\n"
            +(t.daThanhToan()==0?"Chưa có hóa đơn đã thanh toán trong kỳ.\n":"")
            +"Lợi nhuận gộp chưa trừ chi phí vận hành. Nguồn: hóa đơn và V_LoiNhuan."+ghiChu(a.ky(),today);
    }
    private static String tongTheoCauHoi(BaoCao a,String q,LocalDate today){
        Tong t=a.tong();
        String ky=thoiGian(a.ky())+"\n";
        return switch(NguCanhHoiThoaiAI.chuDe(q)){
            case DOANH_THU -> "Doanh thu thuần toàn cửa hàng — "+ky+"• "+tien(t.doanhThu())+"\nChỉ tính hóa đơn đã thanh toán."+ghiChu(a.ky(),today);
            case LOI_NHUAN -> "Lợi nhuận gộp toàn cửa hàng — "+ky
                +"• "+tien(t.loiNhuanGop())+"\nDoanh thu thuần "+tien(t.doanhThu())+" − giá vốn "+tien(t.giaVon())
                +". Chưa trừ chi phí vận hành."+ghiChu(a.ky(),today);
            case HOA_DON -> "Số hóa đơn — "+ky+"• Đã thanh toán: "+so(t.daThanhToan())+"\n• Đã hủy: "+so(t.daHuy())+ghiChu(a.ky(),today);
            case GIA_VON -> "Giá vốn toàn cửa hàng — "+ky+"• "+tien(t.giaVon())+ghiChu(a.ky(),today);
            default -> tong(a,today);
        };
    }
    private static List<MatHang> matHangHienThi(BaoCao a,boolean theoSL){
        if(!theoSL)return a.matHang().stream().limit(5).toList();
        var maxima=new TreeMap<String,BigDecimal>();
        for(var m:a.matHang())maxima.merge(m.donVi(),m.soLuong(),BigDecimal::max);
        return a.matHang().stream().filter(m->m.soLuong().compareTo(maxima.get(m.donVi()))==0)
            .sorted(Comparator.comparing(MatHang::donVi).thenComparingInt(MatHang::id)).limit(15).toList();
    }
    private static String banChay(BaoCao a,boolean theoSL,LocalDate today){
        if(a.matHang().isEmpty())return "Không có sản phẩm đã bán trong "+thoiGian(a.ky())+"."+ghiChu(a.ky(),today);
        var b=new StringBuilder("Sản phẩm bán chạy — "+thoiGian(a.ky())+"\n");
        if(theoSL){
            b.append("Đứng đầu theo số lượng trong từng đơn vị tính (không so kg với hộp/lon):\n");
            for(var m:matHangHienThi(a,true)){
                b.append("• ").append(m.ten()).append(": ").append(so(m.soLuong())).append(" ").append(m.donVi()).append("\n");
            }
        }else{
            b.append("Tối đa 5 sản phẩm theo doanh số dòng hàng (đ):\n");
            int i=0;
            for(var m:matHangHienThi(a,false))
                b.append(++i).append(". ").append(m.ten()).append(": ").append(tien(m.doanhSoDong())).append(" | ").append(so(m.soLuong())).append(" ").append(m.donVi()).append("\n");
            b.append("Doanh số dòng hàng đã trừ giảm giá sản phẩm, chưa phân bổ giảm giá cấp hóa đơn.\n");
        }
        return b+"Chỉ tính hóa đơn đã thanh toán."+ghiChu(a.ky(),today);
    }
    private static String soSanh(BaoCao a,BaoCao b,LocalDate today){
        Tong x=a.tong(),y=b.tong();
        BigDecimal chenhlech=x.doanhThu().subtract(y.doanhThu());
        String pct=y.doanhThu().signum()>0?so(chenhlech.multiply(BigDecimal.valueOf(100)).divide(y.doanhThu(),2,RoundingMode.HALF_UP))+"%":"không tính được vì doanh thu kỳ trước bằng 0";
        String trend=chenhlech.signum()>0?"tăng":chenhlech.signum()<0?"giảm":"không đổi";
        return "So sánh kinh doanh\n"+thoiGian(a.ky())+":\n• Doanh thu "+tien(x.doanhThu())+" | Giá vốn "+tien(x.giaVon())+" | Lợi nhuận gộp "+tien(x.loiNhuanGop())+" | HĐ thanh toán "+so(x.daThanhToan())
            +"\n\n"+thoiGian(b.ky())+":\n• Doanh thu "+tien(y.doanhThu())+" | Giá vốn "+tien(y.giaVon())+" | Lợi nhuận gộp "+tien(y.loiNhuanGop())+" | HĐ thanh toán "+so(y.daThanhToan())
            +"\n\nDoanh thu "+trend+" "+tien(chenhlech.abs())+" ("+pct+")."
            +"\nChênh lệch lợi nhuận gộp: "+tien(x.loiNhuanGop().subtract(y.loiNhuanGop()))
            +".\nLợi nhuận gộp không phải lợi nhuận ròng."+ghiChu(a.ky(),today);
    }
}
