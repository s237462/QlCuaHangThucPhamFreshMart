package service;

import dao.PhanTichAIDAO;
import model.PhanTichAI.*;
import model.HoiDapKinhDoanh.Ky;
import model.DuBaoAI.KetQua;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/** Bước 3: thống kê chuyên sâu và tư vấn dựa trên dữ liệu. Không gửi API. */
public final class PhanTichAIService {
    private final PhanTichAIDAO dao;
    public PhanTichAIService(){this(new PhanTichAIDAO());}
    PhanTichAIService(PhanTichAIDAO dao){this.dao=Objects.requireNonNull(dao);}

    private enum Loai { KHONG,NCC,HANG_HUY,GIAM_GIA,LOI_NHUAN,TU_VAN }
    private static final Pattern CODE=Pattern.compile("\\b(ncc|sp|km|ph)\\s*(\\d+)\\b");
    private static final Pattern DATE=Pattern.compile("(?<!\\d)\\d{1,2}/\\d{1,2}/\\d{4}(?!\\d)");
    private static final Pattern TIME=Pattern.compile("\\b(?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|nam nay|nam truoc|thang \\d{1,2}(?:(?: nam |/)\\d{4})?|nam \\d{4}|\\d+ ngay)\\b");
    private static final DateTimeFormatter NGAY=DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static boolean co(String q,String...tu){
        for(String t:tu)if(Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(t)+"(?![\\p{L}\\p{N}])").matcher(q).find())return true;
        return false;
    }
    private static boolean code(String q,String prefix){
        return Pattern.compile("\\b"+prefix+"\\s*\\d+\\b").matcher(q).find();
    }
    private static boolean rank(String q){
        return co(q,"cao nhat","lon nhat","nhieu nhat","thap nhat","it nhat","xep hang","top","theo tung","theo san pham","theo mat hang","theo thuc pham","theo nha cung cap","tung san pham","tung mat hang","tung nha cung cap");
    }
    private static boolean product(String q){
        return code(q,"sp")||co(q,"thuc pham","san pham","mat hang");
    }
    private static Loai loai(String q){
        // Không lấn sang các câu tra chứng từ, khách hàng, nhân viên trước đây.
        if(Pattern.compile("\\b(?:hd|pn|nv|kh)\\s*\\d+\\b").matcher(q).find()
           ||co(q,"nhan vien","thu ngan","khach hang","doi diem","tich diem","diem thuong","diem tich luy"))return Loai.KHONG;

        if(co(q,"tu van kinh doanh","giai phap kinh doanh","cai thien kinh doanh","cai thien doanh thu","tang doanh thu","nang cao doanh thu","toi uu doanh thu","cai thien loi nhuan","nang cao loi nhuan","toi uu loi nhuan","tang loi nhuan","giam that thoat","giam lang phi")
           &&(co(q,"tu van","nen","lam gi","giai phap","cach","de xuat","goi y")||q.matches("^(?:tu van|giai phap|cai thien|tang|giam)\\b.*")))
            return Loai.TU_VAN;

        if((co(q,"nha cung cap")||code(q,"ncc"))&&
             (rank(q)||co(q,"gia tri nhap","tien nhap","nhap hang","tong tien","gia tri","so phieu","phieu nhap","thong ke","chi phi nhap","da nhap","nhap tu")))
            return Loai.NCC;

        if(co(q,"huy thuc pham","huy hang","hang huy","thuc pham bi huy","thuc pham da huy","san pham bi huy","san pham da huy","phieu huy","that thoat","thiet hai")||code(q,"ph")||(product(q)&&co(q,"bi huy","da huy")))
            return Loai.HANG_HUY;

        if((co(q,"khuyen mai","uu dai")&&co(q,"su dung","hieu qua","da ap dung","nhieu nhat","xep hang","tong giam","tien giam","chi phi","doanh thu","loi nhuan"))
          ||(co(q,"giam gia","tien giam")&&(co(q,"da giam","da ap dung","thong ke","tong","nhieu nhat","hoa don","doanh thu","hieu qua")||rank(q))))
            return Loai.GIAM_GIA;

        if(co(q,"loi nhuan")&&(product(q)||(co(q,"loi nhuan cua","loi nhuan gop cua")&&
            !co(q,"cua hang","cua thang","cua nam","cua tuan","cua hom nay","cua hom qua","cua quy","cua ky"))))return Loai.LOI_NHUAN;
        return Loai.KHONG;
    }

    public static boolean nhanDien(String question){
        return loai(NguCanhHoiThoaiAI.chuan(question))!=Loai.KHONG;
    }

    public String traLoi(String question,boolean mau,KetQua snapshot)throws SQLException{
        if(!util.PhanQuyen.quanLy())throw new SecurityException("Chỉ quản lý được sử dụng phân tích kinh doanh.");
        if(NguCanhHoiThoaiAI.biMat(question))return "Không hỗ trợ thông tin cá nhân, mật khẩu, khóa API hoặc tài khoản.";
        String q=NguCanhHoiThoaiAI.chuan(question);
        Loai l=loai(q);
        if(l==Loai.KHONG)return null;
        if(co(q,"xoa","sua gia","sua hoa don","sua so lieu","sua thong tin","cap nhat","tao moi","lap phieu","ngung ban","thay doi gia","tu dong dat hang"))
            return "Phân tích AI chỉ đọc dữ liệu và đưa ra gợi ý. Hãy thực hiện nghiệp vụ trên màn hình quản lý tương ứng.";
        if(co(q,"so sanh","so voi","chenh lech","tung ngay","tung thang","theo gio","theo ngay","theo thang","tang truong"))
            return "Phân tích chuyên sâu hiện hỗ trợ mỗi lần một kỳ; hãy hỏi riêng từng kỳ.";
        if(co(q,"loi nhuan rong","loi nhuan sau thue","loi nhuan thuan","loi nhuan sau chi phi"))
            return "Chưa tính được lợi nhuận ròng vì chưa có đầy đủ chi phí hoạt động và thuế. Hệ thống hỗ trợ lợi nhuận gộp.";

        if(l==Loai.TU_VAN){
            if(snapshot==null)return "Hãy bấm Làm mới dữ liệu trước khi hỏi tư vấn.";
            var m=TIME.matcher(q);
            if(q.contains("/")|| (m.find()&&(!m.group().equals("30 ngay")||m.find())))
                return "Tư vấn mặc định dùng 30 ngày đã hoàn tất và dự báo theo kỳ đang chọn. Nếu muốn số liệu kỳ khác, hãy hỏi riêng thống kê doanh thu, hàng hủy hoặc lợi nhuận.";
            return tuVan(snapshot,mau);
        }
        if(mau)return "DỮ LIỆU MÔ PHỎNG — bộ mẫu không có chi tiết nhà cung cấp, thiệt hại thực tế, giảm giá hoặc giá vốn theo sản phẩm. Bấm Làm mới dữ liệu để phân tích SQL Server.";

        // Giới hạn truy vấn và phạm vi: không lấy tổng cửa hàng cho câu hỏi một SP/NCC.
        var matcher=CODE.matcher(q);Integer id=null;String prefix=null;
        while(matcher.find()){
            if(id!=null)return "Hãy hỏi từng mã trong một câu để tránh nhầm phạm vi.";
            prefix=matcher.group(1);
            try{id=Integer.parseInt(matcher.group(2));if(id<=0)throw new NumberFormatException();}
            catch(NumberFormatException e){return "Mã không hợp lệ. Ví dụ NCC001 hoặc SP001.";}
        }
        List<Integer> known=timSanPham(q,snapshot);
        if(l==Loai.NCC){
            if(co(q,"cong no","no","thanh toan nha cung cap","lien he","chat luong","giao tre","gia ban","loi nhuan","so luong","it nhat","thap nhat","theo san pham","tung san pham")||product(q)||!known.isEmpty()||(id!=null&&!"ncc".equals(prefix)))
                return "Hiện hỗ trợ giá trị nhập hàng và số phiếu nhập theo nhà cung cấp, chưa hỗ trợ công nợ, chất lượng hay số liệu riêng theo sản phẩm.";
            if(id==null&&!rank(q)&&!co(q,"nha cung cap nao","thong ke nha cung cap","thong ke cac nha cung cap","cac nha cung cap","danh sach nha cung cap"))
                return "Hãy ghi mã NCC (ví dụ NCC001) hoặc hỏi nhà cung cấp có giá trị nhập hàng lớn nhất theo kỳ.";
        }
        if(l==Loai.HANG_HUY){
            if(id!=null||!known.isEmpty()||co(q,"can huy","nen huy","se huy","sap huy","lo hang nao","hoa don","don hang","ly do","danh muc","nha cung cap","theo lo","thap nhat","it nhat"))
                return "Hỗ trợ tổng thiệt hại theo giá nhập và danh sách thực phẩm có thiệt hại cao, chưa lọc từng mã, lô, nhóm hàng hoặc lý do.";
            if(co(q,"bao nhieu kg","bao nhieu cai","bao nhieu chai","bao nhieu hop","tong so luong"))
                return "Không cộng số lượng thực phẩm có đơn vị khác nhau. Có thể hỏi tổng thiệt hại hoặc số phiếu hủy.";
        }
        if(l==Loai.GIAM_GIA){
            if((id!=null&&!"km".equals(prefix))||!known.isEmpty()||co(q,"danh muc","theo lo","it nhat","thap nhat"))
                return "Chỉ hỗ trợ thống kê tổng tiền giảm giá dòng hàng và các sản phẩm giảm giá nổi bật; chưa lọc dữ liệu riêng từng sản phẩm, lô hoặc nhóm.";
        }
        if(l==Loai.LOI_NHUAN){
            if(id!=null&&!"sp".equals(prefix))return "Hãy dùng mã SP hoặc hỏi thực phẩm có lợi nhuận gộp cao nhất.";
            if(co(q,"danh muc","nha cung cap","theo lo","theo hoa don","binh quan","trung binh","ty le","bien loi nhuan","phan tram"))
                return "Hiện hỗ trợ số tiền lợi nhuận gộp ước tính theo sản phẩm, chưa hỗ trợ tỷ lệ hoặc các nhóm khác.";
            if(known.size()>1)return "Nhận diện nhiều thực phẩm. Vui lòng chọn một mã SP.";
            if(id!=null&&known.size()==1&&!known.contains(id))return "Mã SP và tên thực phẩm không khớp. Vui lòng kiểm tra lại.";
            if(id==null&&!known.isEmpty())id=known.get(0);
            if(id==null&&!rank(q)&&!co(q,"san pham nao","thuc pham nao","mat hang nao"))
                return "Hãy ghi mã SP hoặc hỏi thực phẩm mang lại lợi nhuận gộp cao nhất.";
        }
        if(co(q,"ngay mai","tuan sau","thang sau","nam sau","ngay toi","tuan toi","thang toi","nam toi","tuong lai"))
            return "Đây là thống kê dữ liệu đã ghi nhận, không truy vấn kỳ tương lai. Hãy chọn kỳ đã qua hoặc hôm nay.";
        if(co(q,"hom kia","tuan vua qua","thang vua qua","nam vua qua","quy","quy nay","quy truoc"))
            return "Cách chọn kỳ này chưa được hỗ trợ. Hãy ghi khoảng từ dd/MM/yyyy đến dd/MM/yyyy.";
        // Không âm thầm chọn một trong hai kỳ mơ hồ.
        var times=TIME.matcher(q);int dem=0;while(times.find())dem++;
        if(dem>1)return "Hãy chọn một kỳ hoặc ghi khoảng ngày cụ thể.";
        var dates=DATE.matcher(q);int d=0;while(dates.find())d++;
        if((d==1&&dem>0)||d>2)return "Khoảng thời gian chưa rõ. Hãy chọn một ngày hoặc một khoảng ngày.";
        if(d==2&&!co(q,"tu","den","toi"))return "Hãy ghi rõ khoảng từ ngày bắt đầu đến ngày kết thúc.";
        Ky k;
        try {k=HoiDapKinhDoanhService.ky(q,dao.ngayHienTai());}
        catch(IllegalArgumentException|DateTimeException ex){
            return "Khoảng thời gian không hợp lệ. Hãy dùng hôm nay, hôm qua, tuần này, tháng này, 7 ngày qua hoặc từ dd/MM/yyyy đến dd/MM/yyyy.";
        }
        return switch(l){
            case NCC -> nhaCungCap(k,id,q);
            case HANG_HUY -> hangHuy(k);
            case GIAM_GIA -> giamGia(k,q);
            case LOI_NHUAN -> loiNhuan(k,id,q);
            default -> "Chưa hỗ trợ câu hỏi này.";
        };
    }

    private static List<Integer> timSanPham(String q,KetQua k){
        if(k==null)return List.of();
        var ds=k.duBao().stream().filter(p->p.ten()!=null&&!p.ten().isBlank()&&co(q,NguCanhHoiThoaiAI.chuan(p.ten()))).toList();
        return ds.stream().filter(p->ds.stream().noneMatch(o->o.id()!=p.id()&&o.ten().length()>p.ten().length()&&co(NguCanhHoiThoaiAI.chuan(o.ten()),NguCanhHoiThoaiAI.chuan(p.ten()))))
            .map(model.DuBaoAI.DuBao::id).distinct().toList();
    }
    private static String ky(Ky k){return NGAY.format(k.tu())+" – "+NGAY.format(k.den())+" ("+k.ten()+")";}
    private static String so(Number x){var f=NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));f.setMaximumFractionDigits(6);return x==null?"chưa có dữ liệu":f.format(x);}
    private static String tien(BigDecimal x){return so(x)+" đ";}
    private static String ma(String p,int id){return p+String.format(Locale.ROOT,"%03d",id);}

    private String nhaCungCap(Ky k,Integer id,String q)throws SQLException{
        boolean theoPhieu=co(q,"nhieu phieu nhap","so phieu nhap cao nhat","so phieu nhap nhieu nhat","xep hang theo so phieu","theo so phieu");
        var ds=dao.nhaCungCap(k,id,theoPhieu);
        if(ds.isEmpty())return id==null?"Không có phiếu nhập trong kỳ "+ky(k)+".":"Không tìm thấy nhà cung cấp "+ma("NCC",id)+".";
        var b=new StringBuilder("Phân tích nhà cung cấp • "+ky(k)+"\n");
        if(id==null)b.append("Tối đa 10 nhà cung cấp, xếp theo ").append(theoPhieu?"số phiếu nhập":"giá trị nhập").append(":\n");
        int i=1;
        for(var a:ds)b.append(id==null?(i++)+". ":"• ").append(ma("NCC",a.id())).append(" — ").append(a.ten())
            .append(": ").append(tien(a.giaTri())).append(" • ").append(so(a.soPhieu())).append(" phiếu nhập\n");
        return b+"Giá trị nhập dựa trên phiếu nhập đã lưu, không phải số tiền đã trả hoặc công nợ.";
    }
    private String hangHuy(Ky k)throws SQLException{
        var a=dao.hangHuy(k);
        var b=new StringBuilder("Phân tích thực phẩm đã hủy • "+ky(k)+"\n");
        b.append("• Số phiếu hủy: ").append(so(a.soChungTu())).append("\n• Số dòng hủy: ").append(so(a.soDong()))
            .append("\n• Tổng thiệt hại theo giá nhập: ").append(tien(a.giaTri())).append("\n");
        if(a.hang().isEmpty())b.append("Không ghi nhận hàng hủy trong kỳ.\n");
        else{
            b.append("\nThực phẩm có giá trị hủy cao (tối đa 10):\n");
            int i=1;
            for(var x:a.hang())b.append(i++).append(". ").append(ma("SP",x.id())).append(" ").append(x.ten())
                .append(": ").append(so(x.sl())).append(" ").append(x.dv()).append(" — ").append(tien(x.giaTri())).append("\n");
        }
        return b+"Chỉ tính phiếu hủy đã ghi nhận, không tính tồn hết hạn chưa lập phiếu hoặc giá bán bị mất.";
    }
    private String giamGia(Ky k,String q)throws SQLException{
        boolean theoDem=co(q,"su dung nhieu nhat","ap dung nhieu nhat","theo so hoa don","nhieu hoa don","duoc su dung","su dung");
        var a=dao.giamGia(k,theoDem);
        var b=new StringBuilder("Phân tích giảm giá thực tế toàn cửa hàng • "+ky(k)+"\n");
        b.append("Chưa thể xác định hiệu quả riêng từng chương trình vì hóa đơn không lưu mã KM. Dưới đây là số liệu giảm giá dòng hàng thực tế:\n");
        b.append("• Hóa đơn đã thanh toán có giảm giá dòng hàng: ").append(so(a.soChungTu()))
            .append("\n• Số dòng hàng có giảm giá: ").append(so(a.soDong()))
            .append("\n• Tổng tiền giảm ở cấp dòng hàng: ").append(tien(a.giaTri())).append("\n");
        if(a.hang().isEmpty())b.append("Không ghi nhận giảm giá dòng hàng trong kỳ.\n");
        else{
            b.append("\nTối đa 10 thực phẩm theo ").append(theoDem?"số hóa đơn có giảm giá":"tổng tiền giảm giá").append(":\n");
            int i=1;
            for(var x:a.hang())b.append(i++).append(". ").append(x.ten()).append(" — ").append(so(x.soChungTu())).append(" hóa đơn, giảm ").append(tien(x.giaTri())).append("\n");
        }
        return b+"\nGiới hạn: hóa đơn chỉ lưu % giảm giá, không lưu mã chương trình KM. Số tiền này có thể gồm khuyến mãi hoặc giảm theo hạn sử dụng (không gồm đổi điểm ở cấp hóa đơn). Không xác định được chương trình nào được dùng nhiều nhất hoặc mức tăng doanh thu do một chương trình tạo ra.";
    }
    private String loiNhuan(Ky k,Integer id,String q)throws SQLException{
        List<LoiNhuan> ds=dao.loiNhuan(k);
        if(id!=null){int sp=id;ds=ds.stream().filter(a->a.id()==sp).toList();}
        if(ds.isEmpty())return "Không có dữ liệu bán đã thanh toán"+(id==null?"":" của "+ma("SP",id))+" trong kỳ "+ky(k)+".";
        boolean thap=co(q,"thap nhat","it nhat","lo nhat");
        Comparator<LoiNhuan> cmp=Comparator.comparing(LoiNhuan::lai);
        if(!thap)cmp=cmp.reversed();
        var b=new StringBuilder("Lợi nhuận gộp ước tính theo thực phẩm • "+ky(k)+"\n");
        if(id==null)b.append("Tối đa 10 thực phẩm có lợi nhuận ").append(thap?"thấp nhất":"cao nhất").append(":\n");
        int i=1;
        for(var a:ds.stream().sorted(cmp.thenComparingInt(LoiNhuan::id)).limit(10).toList()){
            b.append(id==null?(i++)+". ":"• ").append(ma("SP",a.id())).append(" ").append(a.ten())
                .append("\n   Doanh thu phân bổ: ").append(tien(a.thu()))
                .append(" | Giá vốn phân bổ: ").append(tien(a.von()))
                .append("\n   Lợi nhuận gộp: ").append(tien(a.lai())).append("\n");
        }
        return b+"\nDoanh thu và giá vốn thật của từng hóa đơn được phân bổ theo tỷ trọng giá trị sau giảm giá dòng hàng và tỷ trọng giá nhập từng sản phẩm. Đây là ước tính, không phải lợi nhuận ròng hay số tiền thực tế riêng từng sản phẩm.";
    }
    private String tuVan(KetQua k,boolean mau)throws SQLException{
        var a=k.kinhDoanh();
        Ky ky=new Ky(k.ngay().minusDays(30),k.ngay().minusDays(1),"30 ngày đã hoàn tất");
        var b=new StringBuilder(mau?"DỮ LIỆU MÔ PHỎNG — Gợi ý điều hành\n":"Gợi ý điều hành dựa trên dữ liệu cửa hàng\n");
        b.append("Kỳ doanh thu: ").append(ky(ky)).append("\n• Hóa đơn: ").append(so(a.hoaDon()))
          .append("\n• Doanh thu thuần: ").append(tien(a.doanhThu())).append("\n• Lợi nhuận gộp: ").append(tien(a.laiGop())).append("\n");
        if(a.doanhThu().signum()>0){
            var margin=a.laiGop().multiply(BigDecimal.valueOf(100)).divide(a.doanhThu(),2,RoundingMode.HALF_UP);
            b.append("• Biên lợi nhuận gộp: ").append(so(margin)).append("%\n");
            if(a.laiGop().signum()<=0)b.append("→ Rà soát giá bán, giá vốn và các mức giảm giá trước khi triển khai ưu đãi mới.\n");
        }else b.append("→ Doanh thu bằng 0 hoặc chưa có giao dịch; kiểm tra dữ liệu bán, giờ mở cửa và tồn có thể bán. Không suy ra tỷ suất lợi nhuận.\n");
        b.append("\n1. Kiểm soát hàng hủy và hạn sử dụng.\n");
        if(!mau){
            var huy=dao.hangHuy(ky);
            b.append("• Thiệt hại đã ghi nhận: ").append(tien(huy.giaTri())).append(" (").append(so(huy.soChungTu())).append(" phiếu hủy).\n");
            if(!huy.hang().isEmpty())b.append("• Kiểm tra nguyên nhân ở ").append(huy.hang().getFirst().ten()).append(" — thực phẩm có giá trị hủy cao theo dữ liệu kỳ này.\n");
        }else b.append("• Chưa có số liệu thiệt hại thật trong bộ mẫu.\n");
        var expired=k.ruiRo().stream().filter(x->x.conNgay()<0).toList();
        if(!expired.isEmpty())b.append("• Có ").append(expired.size()).append(" lô tồn đã hết hạn: cách ly, không bán; quản lý kiểm tra để xử lý theo quy định.\n");
        var risk=k.ruiRo().stream().filter(x->x.conNgay()>=0&&co(NguCanhHoiThoaiAI.chuan(x.muc()),"cao","co nguy co","het han hom nay"))
            .sorted(Comparator.comparingLong(model.DuBaoAI.RuiRo::conNgay)).limit(3).toList();
        if(!risk.isEmpty()){
            b.append("• Kiểm tra trước các lô gần hạn sau (snapshot đến ").append(NGAY.format(k.ngay())).append("):\n");
            for(var x:risk)b.append("  – ").append(x.ten()).append(" / LO").append(x.id()).append(": ").append(x.conNgay()).append(" ngày còn lại; tồn ").append(so(x.ton())).append(" ").append(x.dv()).append("\n");
        }
        b.append("\n2. Bảo đảm còn hàng cho nhu cầu dự báo ").append(k.ky()).append(" ngày.\n");
        var canNhap=k.duBao().stream().filter(x->x.duDuLieu()&&x.nhap()!=null&&x.nhap()>0).limit(3).toList();
        if(canNhap.isEmpty())b.append("• Chưa có đề xuất nhập dương đủ dữ liệu để nêu; kiểm tra tồn và lịch sử bán.\n");
        else for(var x:canNhap){
            boolean coRuiRo=k.ruiRo().stream().anyMatch(r->r.sp()==x.id()&&!r.muc().equals("Thấp"));
            b.append("• ").append(x.ten()).append(": gợi ý ").append(so(x.nhap())).append(" ").append(x.dv())
                .append(coRuiRo?" — kiểm tra rủi ro tồn cũ trước khi nhập.":" — xác minh tồn, hạn dùng, đơn vị nhập và ngân sách.").append("\n");
        }
        b.append("\n3. Cải thiện doanh thu và lợi nhuận.\n• Đối chiếu danh sách bán chạy với lợi nhuận gộp từng sản phẩm; ưu tiên trưng bày hàng còn hạn, sẵn có và có biên lợi nhuận phù hợp.\n")
         .append("• Thử ưu đãi quy mô nhỏ với hàng còn hạn và đo doanh thu, tiền giảm giá, giá vốn trước/sau. Không bán hàng hết hạn.\n")
         .append("• Theo dõi cùng kỳ hàng tuần: doanh thu, hóa đơn, lợi nhuận gộp, giá trị hủy. Chưa thể khẳng định mức tăng doanh thu từ các gợi ý này.\n")
         .append("\nĐây là tư vấn nội bộ theo quy tắc và dữ liệu tổng hợp; không tự lập phiếu, sửa giá hoặc áp dụng khuyến mãi.");
        return b.toString();
    }
}
