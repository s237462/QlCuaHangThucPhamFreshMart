package service;

import dao.HoiDapKhoDAO;
import model.HoiDapKho.*;
import util.PhanQuyen;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.text.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.*;

/** Hỏi đáp nội bộ theo quy tắc, đọc dữ liệu mới qua DAO; không sinh câu lệnh SQL từ người dùng. */
public final class HoiDapKhoService {
    public static final String[] CAU_HOI_NV={"Giá bán Cà rốt bao nhiêu?","Thực phẩm nào hết hàng?",
        "Lô hàng nào sắp hết hạn trong 7 ngày?","Khuyến mãi đang áp dụng?",
        "KH001 có bao nhiêu điểm?","500 điểm đổi được bao nhiêu tiền?"};
    public static final String GIOI_HAN_NV="Nhân viên chỉ hỏi đáp giá bán, thực phẩm, tồn kho, hạn sử dụng, khuyến mãi, tra cứu điểm theo mã KH và hướng dẫn thao tác. Không có quyền tra cứu doanh thu, lợi nhuận, giá nhập, nhân viên, tài khoản hay nhà cung cấp.";
    private final HoiDapKhoDAO dao=new HoiDapKhoDAO();
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final int MAX=12;
    private static String chuan(String s){return Normalizer.normalize(Objects.toString(s,"").toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
        .replaceAll("\\p{M}+","").replace('đ','d').replaceAll("\\s+"," ").strip();}
    private static boolean co(String s,String... keys){for(String k:keys)if(k.endsWith(" ")?s.contains(k):bang(s,k))return true;return false;}
    private static String so(Number n){return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(n);}
    private static String ma(int id){return String.format("SP%03d",id);}
    private static String lo(int id){return String.format("LO%03d",id);}
    private static String ngay(LocalDate d){return d.format(DATE);}
    private static boolean bang(String q,String name){
        if(name==null||name.isBlank())return false;String n=chuan(name);
        return Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(n)+"(?![\\p{L}\\p{N}])").matcher(q).find();
    }
    private static boolean nhayCam(String q){return co(q,"doanh thu","loi nhuan","gia von","gia nhap","doanh so","ban chay","ban nhieu","tong tien ban","ban duoc bao nhieu tien","kinh doanh","luong nhan vien","mat khau","tai khoan","diem khach hang","thong tin khach hang","nha cung cap","nhan vien nao");}
    private static String huongDan(String q){
        if(!co(q,"cach ","huong dan","lam sao","nhu the nao"))return null;
        if(co(q,"lap hoa don","tao hoa don","ban hang","thanh toan"))
            return "Vào Bán hàng → tìm/quét mã thực phẩm → thêm vào giỏ → chọn khách hàng nếu có → Kiểm tra hóa đơn (F9) → xác nhận thanh toán. Kiểm tra giá và số lượng trước khi lưu.";
        if(co(q,"them khach hang","dang ky khach hang"))
            return "Vào Khách hàng → Thêm khách hàng → điền thông tin bắt buộc, kiểm tra số điện thoại → Lưu. Chỉ nhập dữ liệu khi khách đồng ý.";
        if(co(q,"kiem tra kho","xem ton kho","tra cuu ton kho"))
            return "Vào Kho hàng → nhập mã hoặc tên thực phẩm → xem cột Có thể bán → chọn Xem các lô để kiểm tra hạn dùng.";
        if(co(q,"kiem tra han","xem han su dung"))
            return "Vào Hạn sử dụng → chọn bộ lọc → kiểm tra lô, số lượng tồn và hạn dùng. Báo quản lý khi phát hiện hàng đã hết hạn.";
        return null;
    }
    /** null: không thuộc phạm vi kho; chỉ quản lý được chuyển sang mô-đun khác. */
    public String traLoi(String question,boolean mau)throws SQLException{
        if(!PhanQuyen.mo("Trợ lý AI"))throw new SecurityException("Không có quyền sử dụng AI.");
        String q=chuan(question);boolean admin=PhanQuyen.quanLy();
        // Với nhân viên, không chuyển bất kỳ câu hỏi nào sang mô-đun kinh doanh/LLM.
        if(!admin&&nhayCam(q))return GIOI_HAN_NV;
        String faq=huongDan(q);if(faq!=null)return faq;
        if(co(q,"nha cung cap")){
            if(!admin)return GIOI_HAN_NV;
            if(co(q,"gia nhap","doanh thu","loi nhuan","cua san pham","cung cap cho","nhap hang","so dien thoai","email","dia chi","cong no"))
                return "Hiện chỉ tra cứu danh sách nhà cung cấp đang hoạt động; chưa hỗ trợ báo cáo chi tiết theo nhà cung cấp.";
            if(mau)return "Đang dùng dữ liệu mô phỏng. Chọn Làm mới dữ liệu để tra cứu nhà cung cấp thật.";
            var ds=dao.nhaCungCap();
            return "Nhà cung cấp đang hoạt động: "+ds.size()+"\n"+ds.stream().limit(MAX).map(s->"• "+s).reduce("",(a,b)->a+b+"\n")+
                (ds.size()>MAX?"Chỉ hiển thị "+MAX+" nhà cung cấp đầu tiên.":"");
        }
        if(nhayCam(q))return null;
        // Giữ mô hình dự báo/rủi ro của quản lý; chỉ dành câu hỏi tra cứu thực tế cho mô-đun này.
        if(co(q,"du bao","nhap them","nen nhap","can nhap","rui ro","can xu ly truoc","tin cay","sai so"))return null;
        boolean km=co(q,"khuyen mai","uu dai","giam gia");
        boolean han=co(q,"han su dung","het han","han dung","lo hang","sap het han")||Pattern.compile("\\blo\\s*\\d+\\b").matcher(q).find();
        boolean gia=co(q,"gia ban","gia niem yet","gia bao nhieu","bao nhieu tien","don gia");
        boolean ton=co(q,"ton kho","ton hang","con hang","het hang","sap het hang","con bao nhieu","so luong ton","co the ban","duoi muc ton");
        boolean sp=co(q,"thuc pham","san pham")||Pattern.compile("\\bsp\\s*\\d+\\b").matcher(q).find();
        if(!km&&!han&&!gia&&!ton&&!sp)return null;
        if(mau)return "Đang dùng dữ liệu mô phỏng. Chọn Làm mới dữ liệu để tra cứu giá, tồn kho, hạn sử dụng và khuyến mãi thật.";
        // Không trả kết quả 'hiện tại' khi người dùng hỏi lịch sử hay ngày tương lai.
        if(co(q,"hom qua","tuan truoc","thang truoc","ngay mai","tuan sau","thang sau","nam truoc","lich su","tu ngay","den ngay")||Pattern.compile("\\d{1,2}/\\d{1,2}/\\d{4}").matcher(q).find())
            return "Bước 2 chỉ tra cứu tồn kho, giá bán, hạn dùng và khuyến mãi tại thời điểm hiện tại.";
        DuLieu d=dao.tai();
        var ds=new ArrayList<SanPham>();
        boolean maCuThe=Pattern.compile("\\bsp\\s*\\d+\\b").matcher(q).find();
        for(var p:d.sp())if(bang(q,p.ten())||bang(q,p.maVach())||bang(q,ma(p.id()))||Pattern.compile("\\bsp\\s*0*"+p.id()+"\\b").matcher(q).find())ds.add(p);
        boolean cuThe=!ds.isEmpty()||maCuThe;
        if(maCuThe&&ds.isEmpty())return "Không tìm thấy mã thực phẩm được hỏi.";
        if(!cuThe&&co(q,"cua ","gia ban ","ton kho ")&&!co(q,"cua hang","gia ban bao nhieu","ton kho hien tai","ton kho bao nhieu","ton kho nao","ton kho thuc pham","ton kho san pham")&&!q.equals("ton kho")&&!q.equals("gia ban"))
            return "Chưa nhận diện được tên thực phẩm. Hãy dùng mã SP hoặc tên đầy đủ.";
        if(!cuThe)ds.addAll(d.sp().stream().filter(p->han||p.dangBan()).toList());
        // Tránh gom nhiều loại hàng không đồng đơn vị thành một tổng.
        var ids=new HashSet<Integer>();for(var p:ds)ids.add(p.id());
        StringBuilder b=new StringBuilder();
        if(km){
            var list=d.km().stream().filter(x->ids.contains(x.sp())).toList();
            if(list.isEmpty())return "Không có chương trình khuyến mãi đang áp dụng "+(cuThe?"cho thực phẩm được hỏi.":"trong danh sách đang bán.");
            b.append("Khuyến mãi sản phẩm đang áp dụng — ").append(ngay(d.ngay())).append("\n");
            for(var x:list.stream().limit(MAX).toList())b.append("• ").append(x.ten()).append(" — ").append(ten(d,x.sp())).append(": ")
                .append(so(x.giam())).append("%, đến ").append(ngay(x.den())).append("\n");
            b.append("Không cộng dồn các mức giảm. Giảm theo lô và giá thanh toán thực tế kiểm tra tại Bán hàng.");
            return b+them(list.size());
        }
        if(han){
            boolean sap=co(q,"sap het han","can het han","con lai","trong ");
            boolean homNay=co(q,"het han hom nay");
            boolean het=co(q,"het han")&&!sap&&!homNay;
            boolean maLo=Pattern.compile("\\blo\\s*\\d+\\b").matcher(q).find();
            int days=7;
            Matcher m=Pattern.compile("\\b(\\d+)\\s+ngay\\b").matcher(q);
            if(m.find()){try{days=Integer.parseInt(m.group(1));}catch(NumberFormatException e){days=-1;}if(days<1||days>365)return "Chọn khoảng cảnh báo từ 1 đến 365 ngày.";}
            final int maxDays=days;
            var list=d.lo().stream().filter(x->ids.contains(x.sp())||(maLo&&!cuThe))
                .filter(x->!maLo||Pattern.compile("\\blo\\s*0*"+x.id()+"\\b").matcher(q).find())
                .filter(x->!het||x.han().isBefore(d.ngay()))
                .filter(x->!homNay||x.han().equals(d.ngay()))
                .filter(x->!sap||(!x.han().isBefore(d.ngay())&&!x.han().isAfter(d.ngay().plusDays(maxDays))))
                .toList();
            b.append(homNay?"Lô hết hạn hôm nay":het?"Lô đã hết hạn":sap?"Lô còn hạn từ 0 đến "+days+" ngày":"Lô còn tồn").append(" — ").append(ngay(d.ngay())).append("\n");
            if(list.isEmpty())return b+"Không có lô phù hợp.";
            for(var x:list.stream().limit(MAX).toList()){
                long n=ChronoUnit.DAYS.between(d.ngay(),x.han());
                b.append("• ").append(lo(x.id())).append(" ").append(ten(d,x.sp())).append(" | HSD ").append(ngay(x.han()))
                    .append(" | ").append(n<0?"Quá hạn "+(-n)+" ngày":n==0?"Hết hạn hôm nay":"Còn "+n+" ngày")
                    .append(" | Tồn ").append(so(x.ton())).append(" ").append(dv(d,x.sp())).append("\n");
            }
            return b+"Không bán hàng đã hết hạn. Kiểm tra tình trạng thực tế và báo quản lý."+them(list.size());
        }
        boolean sapHet=co(q,"sap het hang","duoi muc ton","ton thap");
        boolean hetHang=co(q,"het hang")&&!sapHet;
        boolean conHang=co(q,"con hang")&&!hetHang&&!sapHet;
        if(hetHang)ds.removeIf(p->!p.dangBan()||p.banDuoc().signum()>0);
        if(sapHet)ds.removeIf(p->!p.dangBan()||p.banDuoc().signum()<=0||p.banDuoc().compareTo(p.toiThieu())>0);
        if(conHang)ds.removeIf(p->!p.dangBan()||p.banDuoc().signum()<=0);
        b.append(hetHang?"Thực phẩm hết hàng có thể bán":sapHet?"Thực phẩm sắp hết hàng":gia?"Giá bán niêm yết":"Thông tin thực phẩm / tồn kho").append(" — ").append(ngay(d.ngay())).append("\n");
        if(ds.isEmpty())return b+"Không có thực phẩm phù hợp.";
        for(var p:ds.stream().limit(MAX).toList()){
            b.append("• ").append(ma(p.id())).append(" ").append(p.ten()).append(" | ").append(so(p.giaBan())).append(" đ/").append(p.dv())
                .append(" | Tồn ").append(so(p.ton())).append(" ").append(p.dv()).append(" | Có thể bán ").append(so(p.banDuoc())).append(" ").append(p.dv());
            if(!p.dangBan())b.append(" | Ngừng bán");
            b.append("\n");
        }
        return b+"Tồn thực tế có thể bao gồm hàng hết hạn; số có thể bán loại hàng quá hạn và ngừng bán. Giá niêm yết chưa trừ khuyến mãi."+them(ds.size());
    }
    private static String ten(DuLieu d,int id){return d.sp().stream().filter(p->p.id()==id).map(SanPham::ten).findFirst().orElse(ma(id));}
    private static String dv(DuLieu d,int id){return d.sp().stream().filter(p->p.id()==id).map(SanPham::dv).findFirst().orElse("");}
    private static String them(int n){return n>MAX?"\nHiển thị "+MAX+"/"+n+" mục; xem trang nghiệp vụ để biết đầy đủ.":"";}
}
