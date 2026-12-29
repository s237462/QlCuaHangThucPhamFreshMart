package service;

import dao.HoiDapKhachHangDAO;
import model.HoiDapKhachHang.*;
import util.PhanQuyen;
import java.math.*;
import java.sql.SQLException;
import java.text.*;
import java.time.*;
import java.time.format.*;
import java.time.temporal.*;
import java.util.*;
import java.util.regex.*;

/** Hỏi đáp có quy tắc. Toàn bộ nhánh khách hàng, điểm và khuyến mãi nâng cao ở nội bộ, không chuyển sang API. */
public final class HoiDapKhachHangService {
    private final HoiDapKhachHangDAO dao=new HoiDapKhachHangDAO();
    public static final String GIOI_HAN_NV="Nhân viên không có quyền xem thống kê khách hàng, chi tiêu, xếp hạng hoặc đề xuất khuyến mãi. Chỉ tra cứu điểm theo mã KH, quy tắc tích/đổi điểm và khuyến mãi.";
    private static final Pattern KH=Pattern.compile("\\bkh\\s*([0-9]+)\\b");
    private static final Pattern SO_DIEM=Pattern.compile("(?<![\\d.,+-])([+-]?\\d[\\d.,]*)\\s*diem\\b");
    private static final Pattern SO_TIEN=Pattern.compile("(?<![\\d.,+-])([+-]?\\d[\\d.,]*)\\s*(?:dong|vnd|d)\\b");
    private static final Pattern SO_NGAY=Pattern.compile("(?<![\\d.,+-])([+-]?\\d[\\d.,]*)\\s+ngay\\b");
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter INPUT=DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern NGAY_CT=Pattern.compile("(?<!\\d)\\d{1,2}/\\d{1,2}/\\d{4}(?!\\d)");
    private static String chuan(String s){return Normalizer.normalize(Objects.toString(s,"").toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
        .replaceAll("\\p{M}+","").replace('đ','d').replaceAll("\\s+"," ").strip();}
    private static boolean co(String q,String... keys){
        for(String k:keys)if(Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(k)+"(?![\\p{L}\\p{N}])").matcher(q).find())return true;
        return false;
    }
    private static boolean kmNangCao(String q){
        return co(q,"khuyen mai","uu dai")&&co(q,"sap ket thuc","het han","ket thuc hom nay","de xuat","goi y","nen","trien khai","sap het han");
    }
    public static boolean noiBo(String question){
        String q=chuan(question);
        return co(q,"khach hang","khach moi","khach dang ky","khach nao mua","thanh vien","tich diem","doi diem","diem tich luy","so du diem","diem thuong","diem")||KH.matcher(q).find()||kmNangCao(q);
    }
    private static String so(Number n){return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(n);}
    private static String ngay(LocalDate n){return n.format(DATE);}
    private static String ma(int id){return String.format("KH%03d",id);}
    private static String sp(int id){return String.format("SP%03d",id);}
    private static long soNguyen(String raw,long max){
        if(raw==null||!raw.matches("(?:[0-9]+|[0-9]{1,3}(?:\\.[0-9]{3})+)"))
            throw new IllegalArgumentException("Chỉ nhập số nguyên không âm, không dùng số thập phân.");
        try{
            long n=Long.parseLong(raw.replace(".",""));
            if(n>max)throw new IllegalArgumentException("Giá trị quá lớn.");
            return n;
        }catch(NumberFormatException e){throw new IllegalArgumentException("Giá trị quá lớn.");}
    }
    private static Integer maKh(String q){
        Matcher m=KH.matcher(q);
        if(!m.find())return null;
        int id=(int)soNguyen(m.group(1),Integer.MAX_VALUE);
        if(id<=0||m.find())throw new IllegalArgumentException("Chỉ nhập một mã khách hàng hợp lệ, ví dụ KH001.");
        return id;
    }
    private static boolean huongDan(String q){return co(q,"cach","huong dan","lam sao","nhu the nao");}
    private static String qt(QuyTac qt){
        if(!qt.bat())return "Chương trình tích điểm đang tắt. Không tích hoặc đổi điểm trong giao dịch mới.";
        return "Quy tắc hiện tại:\n• Mỗi "+so(qt.tienTich())+" đ thanh toán đủ điều kiện = "+so(qt.diemTich())+" điểm.\n• Mỗi "+so(qt.diemDoi())+" điểm = "+so(qt.tienDoi())+" đ giảm giá.\nĐổi theo bội số; phải đủ số dư và không vượt giá trị hóa đơn.";
    }
    private record Ky(LocalDate tu,LocalDate den){}
    private static Ky ky(String q,LocalDate n){
        Matcher m=NGAY_CT.matcher(q);var ds=new ArrayList<LocalDate>();
        while(m.find())ds.add(LocalDate.parse(m.group(),INPUT));
        LocalDate a,b;
        if(ds.size()==2){a=ds.get(0);b=ds.get(1);}
        else if(ds.size()==1){a=b=ds.get(0);}
        else if(ds.size()>2)throw new IllegalArgumentException("Chỉ chọn một hoặc hai ngày.");
        else if(co(q,"hom nay")){a=b=n;}
        else if(co(q,"hom qua")){a=b=n.minusDays(1);}
        else if(co(q,"thang nay")){a=n.withDayOfMonth(1);b=n;}
        else if(co(q,"thang truoc")){a=n.withDayOfMonth(1).minusMonths(1);b=n.withDayOfMonth(1).minusDays(1);}
        else if(co(q,"tuan nay")){a=n.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));b=n;}
        else if(co(q,"tuan truoc")){b=n.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusDays(1);a=b.minusDays(6);}
        else if(co(q,"nam nay")){a=n.withDayOfYear(1);b=n;}
        else if(co(q,"nam truoc")){b=n.withDayOfYear(1).minusDays(1);a=b.withDayOfYear(1);}
        else{
            Matcher d=SO_NGAY.matcher(q);
            if(d.find()){int days=(int)soNguyen(d.group(1),366);if(days==0)throw new IllegalArgumentException("Số ngày phải từ 1 đến 366.");a=n.minusDays(days-1);b=n;}
            else if(co(q,"ngay mai","tuan sau","thang sau","nam sau","quy","nam","thang","tuan","ngay")||q.contains("/"))
                throw new IllegalArgumentException("Hỗ trợ hôm nay, hôm qua, tuần/tháng/năm này hoặc trước, số ngày gần đây, ngày dd/MM/yyyy.");
            else{a=n.minusDays(29);b=n;}
        }
        if(a.getYear()<1900||a.isAfter(b)||b.isAfter(n)||ChronoUnit.DAYS.between(a,b)>365)
            throw new IllegalArgumentException("Khoảng hợp lệ tối đa 366 ngày và không được ở tương lai.");
        return new Ky(a,b);
    }
    public String traLoi(String question,boolean mau)throws SQLException{
        if(!PhanQuyen.mo("Trợ lý AI"))throw new SecurityException("Không có quyền sử dụng AI.");
        if(!noiBo(question))return null;
        String q=chuan(question);boolean admin=PhanQuyen.quanLy();
        boolean km=kmNangCao(q),goiY=km&&co(q,"de xuat","goi y","nen","trien khai");
        boolean xep=co(q,"mua nhieu nhat","chi tieu","xep hang","than thiet nhat","top","so lan mua","khach hang nao mua","khach nao mua")||(co(q,"doanh thu")&&co(q,"cao nhat","nhieu nhat"));
        boolean thongKe=co(q,"thong ke","bao nhieu khach hang","khach hang moi","khach moi","khach dang ky","tong so khach hang","so luong khach hang","bao nhieu thanh vien")||((co(q,"dang ky moi","dang ky")&&!huongDan(q))&&co(q,"khach hang"));
        boolean nhayCam=co(q,"mat khau","tai khoan","gia von","loi nhuan","gia nhap","so dien thoai","email","dia chi","so cccd","thong tin ca nhan","nha cung cap");
        if(!admin&&(goiY||xep||thongKe||nhayCam||co(q,"doanh thu","tong tien","so hoa don")))return GIOI_HAN_NV;
        if(nhayCam)return "Trợ lý không cung cấp thông tin liên lạc, bí mật tài khoản hoặc dữ liệu ngoài phạm vi câu hỏi khách hàng.";
        if(huongDan(q)&&!km&&co(q,"them khach hang","dang ky khach hang"))
            return "Vào Khách hàng → Thêm khách hàng → điền thông tin bắt buộc, kiểm tra số điện thoại → Lưu. Chỉ nhập dữ liệu khi khách đồng ý.";
        if(co(q,"doanh thu")&&!xep)return "Hiện chưa hỗ trợ doanh thu riêng theo khách hàng; quản lý có thể hỏi xếp hạng khách hàng theo chi tiêu.";
        if(mau)return "Đang dùng dữ liệu mô phỏng. Chọn Làm mới dữ liệu để tra cứu khách hàng, điểm thành viên và khuyến mãi từ SQL Server.";
        try{
            if(km){
                if(!goiY&&co(q,"da het han","da ket thuc","thang sau","thang truoc","hom qua","lich su"))
                    return "Hiện chỉ tra cứu chương trình đang áp dụng sắp kết thúc trong số ngày tới.";
                LocalDate n=dao.ngayHienTai();
                if(goiY){
                    var ds=dao.goiY(n);
                    if(ds.isEmpty())return "Chưa có sản phẩm phù hợp tiêu chí gợi ý: đang bán, còn tồn, chưa giảm giá, còn hạn qua hôm nay và nằm trong ngưỡng cảnh báo.";
                    var b=new StringBuilder("Gợi ý ưu đãi cần quản lý xem xét — "+ngay(n)+"\n");
                    for(var x:ds)b.append("• ").append(sp(x.id())).append(" ").append(x.ten()).append(": ").append(so(x.ton())).append(" ").append(x.dv()).append(" ở lô gần hạn, hạn sớm nhất ").append(ngay(x.han())).append("\n");
                    return b+"Tiêu chí: lô còn hạn qua hôm nay, chưa giảm giá, còn tồn, chưa thuộc chương trình đang chạy; theo ngưỡng cảnh báo cài đặt. Kiểm tra chất lượng, điều kiện bảo quản, giá vốn và biên lợi nhuận trước khi chọn mức giảm. Không tự tạo khuyến mãi hoặc bán hàng hết hạn.";
                }
                Matcher md=SO_NGAY.matcher(q);
                int days=md.find()?(int)soNguyen(md.group(1),365):7;
                if(days<1)throw new IllegalArgumentException("Chọn 1 đến 365 ngày.");
                var ds=dao.sapKetThuc(n,days);
                if(co(q,"ket thuc hom nay"))ds=ds.stream().filter(x->x.den().equals(n)).toList();
                if(ds.isEmpty())return "Không có chương trình đang áp dụng kết thúc "+(co(q,"ket thuc hom nay")?"hôm nay.":"trong "+days+" ngày tới.");
                var b=new StringBuilder("Khuyến mãi "+(co(q,"ket thuc hom nay")?"kết thúc hôm nay":"sắp kết thúc trong "+days+" ngày")+" — tối đa 20 chương trình\n");
                for(var x:ds)b.append("• KM").append(String.format("%03d",x.id())).append(" ").append(x.ten()).append(" | giảm ").append(so(x.muc())).append("% | đến ").append(ngay(x.den())).append("\n");
                return b+"Chỉ liệt kê chương trình đang áp dụng.";
            }
            Integer id=maKh(q);
            if(xep||thongKe){
                if(!admin)return GIOI_HAN_NV;
                if(id!=null)return "Bước 3 chưa thống kê chi tiêu riêng từng mã KH. Có thể hỏi bảng xếp hạng khách hàng theo kỳ.";
                LocalDate n=dao.ngayHienTai();
                Ky ky=ky(q,n);
                if(xep){
                    boolean luot=co(q,"so lan mua","theo luot","luot mua","so hoa don");
                    var ds=dao.xepHang(ky.tu(),ky.den(),luot);
                    if(ds.isEmpty())return "Không có hóa đơn đã thanh toán của khách hàng đăng ký trong kỳ "+ngay(ky.tu())+" – "+ngay(ky.den())+".";
                    var b=new StringBuilder("Top khách hàng theo "+(luot?"số hóa đơn":"chi tiêu")+" — "+ngay(ky.tu())+" – "+ngay(ky.den())+"\n");
                    int i=0;for(var x:ds)b.append(++i).append(". ").append(ma(x.id())).append(" | ").append(so(x.chiTieu())).append(" đ | ").append(so(x.hoaDon())).append(" hóa đơn\n");
                    return b+"Tối đa 10 khách; chỉ tính hóa đơn đã thanh toán, sau giảm giá; không tính khách lẻ. Mã KH dùng thay thông tin nhận dạng.";
                }
                var t=dao.tong(ky.tu(),ky.den());
                return "Thống kê khách hàng\n• Tổng khách hàng đang lưu: "+so(t.tatCa())+"\n• Đăng ký mới từ "+ngay(ky.tu())+" đến "+ngay(ky.den())+": "+so(t.moi())+"\nKhông tính khách lẻ và không tính hồ sơ đã xóa.";
            }
            boolean diem=co(q,"diem","tich diem","doi diem","diem tich luy","so du diem","diem thuong");
            if(!diem)return "Chỉ hỗ trợ tra cứu số dư điểm theo mã KH, thống kê khách hàng (quản lý) và quy tắc điểm. Không hiển thị tên/điện thoại/email/địa chỉ.";
            Matcher md=SO_DIEM.matcher(q);
            Long doi=null;
            if(co(q,"doi","quy doi","giam","doi duoc")&&md.find())doi=soNguyen(md.group(1),Integer.MAX_VALUE);
            if(doi!=null){
                SoDu balance=null;QuyTac qt;
                if(id!=null){
                    var a=dao.soDu(id);if(a.isEmpty())return "Không tìm thấy "+ma(id)+".";
                    balance=a.get();qt=balance.quyTac();
                }else qt=dao.quyTac();
                if(!qt.bat())return qt(qt);
                if(doi==0||doi%qt.diemDoi()!=0)return "Số điểm đổi phải là bội số dương của "+so(qt.diemDoi())+" điểm.";
                if(balance!=null&&doi>balance.diem())return ma(id)+" không đủ số dư: hiện có "+so(balance.diem())+" điểm.";
                BigDecimal money=BigDecimal.valueOf(doi/qt.diemDoi()).multiply(BigDecimal.valueOf(qt.tienDoi()));
                return (id!=null?ma(id)+": ":"")+so(doi)+" điểm = "+so(money)+" đ giảm giá theo cấu hình hiện tại. "+(id==null?"Chưa kiểm tra số dư của một khách cụ thể. ":"Đủ điểm tại thời điểm tra cứu. ")+"Giảm thực tế không vượt giá trị hóa đơn; trợ lý không thực hiện đổi điểm.";
            }
            if(id!=null){
                var a=dao.soDu(id);if(a.isEmpty())return "Không tìm thấy "+ma(id)+".";
                var sd=a.get();
                return ma(id)+" hiện có "+so(sd.diem())+" điểm tích lũy.\n"+qt(sd.quyTac())+"\nChỉ tra cứu; không tự trừ hoặc cộng điểm.";
            }
            Matcher mt=SO_TIEN.matcher(q);
            if(co(q,"tich diem","tich duoc","duoc bao nhieu diem","cong diem")&&mt.find()){
                long money=soNguyen(mt.group(1),1_000_000_000_000L);
                QuyTac qt=dao.quyTac();
                if(!qt.bat())return qt(qt);
                BigInteger points=BigInteger.valueOf(money/qt.tienTich()).multiply(BigInteger.valueOf(qt.diemTich()));
                if(points.compareTo(BigInteger.valueOf(Integer.MAX_VALUE))>0)throw new IllegalArgumentException("Số điểm vượt giới hạn chương trình.");
                return so(money)+" đ thanh toán đủ điều kiện = "+so(points)+" điểm theo quy tắc hiện tại. Làm tròn xuống theo từng mức tích; không tự ghi điểm.";
            }
            if(co(q,"khach hang","so du","diem cua","bao nhieu diem")&&!co(q,"doi diem","tich diem","quy tac","quy doi"))
                return "Hãy nhập đúng một mã khách hàng, ví dụ: KH001 có bao nhiêu điểm?";
            return qt(dao.quyTac());
        }catch(IllegalArgumentException|DateTimeException e){
            return "Câu hỏi chưa hợp lệ. "+Objects.toString(e.getMessage(),"Kiểm tra mã, số hoặc ngày.");
        }
    }
}
