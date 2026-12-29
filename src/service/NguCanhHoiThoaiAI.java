package service;

import model.DuBaoAI.KetQua;
import model.HoiDapKinhDoanh.Ky;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Bộ nhớ ngữ cảnh nhỏ, theo từng cuộc trò chuyện. Chỉ giữ chủ đề, kỳ đã
 * tra cứu và mã/tên thực phẩm từ dữ liệu hệ thống; không lưu toàn văn chat,
 * nội dung trả lời API, thông tin khách hàng, điểm hay khóa API.
 */
public final class NguCanhHoiThoaiAI {
    private NguCanhHoiThoaiAI() {}
    public enum ChuDe {
        KHONG_RO(""), DOANH_THU("Doanh thu"), LOI_NHUAN("Lợi nhuận gộp"),
        HOA_DON("Số hóa đơn"), GIA_VON("Giá vốn"), KINH_DOANH("Tình hình kinh doanh"),
        BAN_CHAY("Sản phẩm bán chạy"), TON_KHO("Tồn kho"), GIA_BAN("Giá bán"),
        HAN_DUNG("Hạn sử dụng"), KHUYEN_MAI("Khuyến mãi đang áp dụng"),
        RIENG_TU("");
        final String tuKhoa;
        ChuDe(String tuKhoa){this.tuKhoa=tuKhoa;}
        public boolean kinhDoanh(){
            return this==DOANH_THU||this==LOI_NHUAN||this==HOA_DON||this==GIA_VON||this==KINH_DOANH||this==BAN_CHAY;
        }
        boolean theoSanPham(){return this==TON_KHO||this==GIA_BAN||this==HAN_DUNG||this==KHUYEN_MAI;}
    }
    public record SanPham(int id,String ten){
        public String ma(){return String.format(Locale.ROOT,"SP%03d",id);}
        public SanPham {
            if(id<=0)throw new IllegalArgumentException("Mã thực phẩm không hợp lệ.");
            ten=Objects.toString(ten,"").strip();
        }
    }
    public record NguCanh(ChuDe chuDe,Ky ky,List<SanPham> sanPham,Integer daChon,
                          boolean theoSoLuong,boolean hoiHangDau){
        public NguCanh(ChuDe chuDe,Ky ky,List<SanPham> sanPham,Integer daChon){
            this(chuDe,ky,sanPham,daChon,false,false);
        }
        public NguCanh{
            Objects.requireNonNull(chuDe);
            sanPham=List.copyOf(sanPham);
            if(daChon!=null){
                boolean valid=false;
                for(var p:sanPham)if(p.id()==daChon){valid=true;break;}
                if(!valid)daChon=null;
            }
        }
        public static NguCanh rong(){return new NguCanh(ChuDe.KHONG_RO,null,List.of(),null);}
        static NguCanh riengTu(){return new NguCanh(ChuDe.RIENG_TU,null,List.of(),null);}
    }
    public record YeuCau(String cauHoi, NguCanh nguCanh,
                         boolean chiNoiBo, String canLamRo, boolean daNoiTiep){}
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final Pattern CODE=Pattern.compile("\\bsp\\s*0*([1-9]\\d*)\\b");
    private static final Pattern THOI_GIAN=Pattern.compile(
        "\\b(?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|nam nay|nam truoc|thang\\s+\\d{1,2}(?:(?:\\s+nam\\s+|/)\\d{4})?|nam\\s+\\d{4}|\\d+\\s+ngay(?:\\s+(?:qua|gan day))?)\\b|(?<!\\d)\\d{1,2}/\\d{1,2}/\\d{4}(?!\\d)");
    private static final Pattern CHI_THOI_GIAN=Pattern.compile(
        "^(?:(?:vay|con|the|thi|va)\\s+)*(?:(?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|nam nay|nam truoc|thang\\s+\\d{1,2}(?:(?:\\s+nam\\s+|/)\\d{4})?|nam\\s+\\d{4}|\\d+\\s+ngay(?:\\s+(?:qua|gan day))?|(?:tu\\s+(?:ngay\\s+)?)?\\d{1,2}/\\d{1,2}/\\d{4}(?:\\s+(?:den|toi)\\s+(?:ngay\\s+)?\\d{1,2}/\\d{1,2}/\\d{4})?))(?:\\s+(?:thi sao|sao|the nao))?[?!. ]*$");
    static String chuan(String s){
        return Normalizer.normalize(Objects.toString(s,"").toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replace('đ','d').replaceAll("\\s+"," ").strip();
    }
    private static boolean co(String q,String...tu){
        for(String t:tu)if(Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(t)+"(?![\\p{L}\\p{N}])").matcher(q).find())return true;
        return false;
    }
    public static boolean biMat(String q){
        return co(chuan(q),"mat khau","api key","khoa api","token","ma otp","so cccd","cccd","so dien thoai","email","dia chi","thong tin ca nhan","tai khoan","so tai khoan","so the");
    }
    public static boolean chiNoiBo(String q){
        return PhanTichAIService.nhanDien(q)||HoiDapNghiepVuService.nhanDien(q)||HoiDapKhachHangService.noiBo(q)||biMat(q)||co(chuan(q),"nha cung cap","nhan vien","thu ngan");
    }
    static ChuDe chuDe(String q){
        q=chuan(q);
        if(co(q,"ban chay","ban nhieu nhat","ban nhieu","ban tot nhat","doanh so cao nhat","doanh thu cao nhat","doanh so lon nhat","doanh thu lon nhat","top san pham","top thuc pham","ban it nhat"))return ChuDe.BAN_CHAY;
        if(co(q,"kinh doanh")||(co(q,"doanh thu","doanh so")&&co(q,"loi nhuan","gia von","hoa don")))return ChuDe.KINH_DOANH;
        if(co(q,"loi nhuan"))return ChuDe.LOI_NHUAN;
        if(co(q,"gia von"))return ChuDe.GIA_VON;
        if(co(q,"doanh thu","doanh so","tong tien ban","ban duoc bao nhieu tien","tien ban hang"))return ChuDe.DOANH_THU;
        if(co(q,"hoa don"))return ChuDe.HOA_DON;
        if(co(q,"kinh doanh"))return ChuDe.KINH_DOANH;
        if(co(q,"khuyen mai","uu dai","giam gia"))return ChuDe.KHUYEN_MAI;
        if(co(q,"han su dung","han dung","het han","sap het han","lo hang","han bao lau","con han bao lau"))return ChuDe.HAN_DUNG;
        if(co(q,"ton kho","trong kho","ton hang","so luong ton","co the ban","het hang","con hang","sap het hang"))return ChuDe.TON_KHO;
        if(co(q,"gia ban","gia niem yet","gia bao nhieu","bao nhieu tien","don gia","gia cua no","gia no","gia cua san pham do"))return ChuDe.GIA_BAN;
        return ChuDe.KHONG_RO;
    }
    private static boolean tiep(String s){
        return s.matches("^(?:vay|the|con|va|no|cai do|loai do|san pham do|mat hang do|san pham nay|mat hang nay)(?:\\b.*)?")
            ||co(s,"thi sao","cua no","cua san pham do","cua mat hang do","cung ky","ky do","ky nay","dau tien","trong do","vua roi","vua hoi");
    }
    private static boolean coNgay(String q){return THOI_GIAN.matcher(q).find();}
    private static boolean ngayKhac(String q){
        return coNgay(q)||co(q,"ngay mai","tuan sau","thang sau","nam sau","lich su","quy")||q.contains("/");
    }
    static boolean chiHienTai(String query){
        String x=chuan(query);
        var m=THOI_GIAN.matcher(x);
        while(m.find())if(!m.group().equals("hom nay"))return false;
        return !co(x,"ngay mai","tuan sau","thang sau","nam sau","lich su","quy")&&!x.contains("/");
    }
    private static String khoang(Ky k){return " từ "+DATE.format(k.tu())+" đến "+DATE.format(k.den());}
    private static String kyMoi(String q){return q.replaceFirst("^(?:(?:vay|con|the|thi|va)\\s+)*","").replaceFirst("(?:\\s+(?:thi sao|sao|the nao))?[?!. ]*$","").strip();}
    private static boolean donGian(String q){
        return !co(q,"so sanh","so voi","chenh lech","luong nhan vien","gia nhap","gia von","doanh thu","loi nhuan","nha cung cap","theo tung","danh muc","nhap them","du bao","rui ro","can xu ly truoc","so dien thoai","tat ca","nao","danh sach","hang nao","thuc pham nao","san pham nao","nhieu nhat","it nhat");
    }
    private static List<SanPham> tim(String q,KetQua k,NguCanh cu){
        Map<Integer,SanPham> all=new LinkedHashMap<>();
        if(k!=null)for(var p:k.duBao())if(p.id()>0&&p.ten()!=null&&!p.ten().isBlank())all.put(p.id(),new SanPham(p.id(),p.ten()));
        for(var p:cu.sanPham())all.putIfAbsent(p.id(),p);
        var ids=new LinkedHashSet<Integer>();var m=CODE.matcher(q);
        while(m.find()){
            try{int id=Integer.parseInt(m.group(1));if(id>0)ids.add(id);}catch(NumberFormatException ignored){}
        }
        if(!ids.isEmpty()){
            var out=new ArrayList<SanPham>();
            for(int id:ids)out.add(all.getOrDefault(id,new SanPham(id,"")));
            return List.copyOf(out);
        }
        var matches=new ArrayList<SanPham>();
        for(var p:all.values())if(!p.ten().isBlank()&&co(q,chuan(p.ten())))matches.add(p);
        // 'Sữa tươi Vinamilk' không được vừa tính là 'Sữa tươi' vừa tính là một mặt hàng khác.
        return matches.stream().filter(p->matches.stream().noneMatch(o->o.id()!=p.id()&&
            chuan(o.ten()).length()>chuan(p.ten()).length()&&co(chuan(o.ten()),chuan(p.ten())))).toList();
    }
    private static YeuCau clarify(String q,NguCanh n,String msg){return new YeuCau(q,n,true,msg,true);}
    private static String chon(List<SanPham> ds){
        var b=new StringBuilder("Bạn đang hỏi thực phẩm nào? Hãy chọn một mã hoặc tên thực phẩm:\n");
        for(var p:ds)b.append("• ").append(p.ma()).append(" — ").append(p.ten()).append("\n");
        return b.toString().stripTrailing();
    }
    private static boolean motMatHang(String q){
        return co(q,"ban chay nhat","ban nhieu nhat","ban tot nhat","doanh so cao nhat","doanh thu cao nhat","doanh so lon nhat","doanh thu lon nhat");
    }
    /** Kết quả xếp hạng đã hiển thị đến người dùng; không suy ra mã SP từ văn bản AI. */
    static NguCanh sauKinhDoanh(YeuCau yc,HoiDapKinhDoanhService.ChiTietTraCuu detail){
        if(detail==null)return new NguCanh(yc.nguCanh().chuDe(),null,List.of(),null);
        var ds=detail.matHang().stream().map(p->new SanPham(p.id(),p.ten())).toList();
        Integer selected=null;
        if(ds.size()==1)selected=ds.get(0).id();
        else if(ds.size()>1&&motMatHang(chuan(yc.cauHoi()))&&!detail.theoSoLuong()
            &&detail.matHang().get(0).doanhSoDong().compareTo(detail.matHang().get(1).doanhSoDong())>0)selected=ds.get(0).id();
        return new NguCanh(yc.nguCanh().chuDe(),detail.ky(),ds,selected,detail.theoSoLuong(),motMatHang(chuan(yc.cauHoi())));
    }
    public static YeuCau chuanBi(String raw,KetQua k,NguCanh previous){
        if(raw==null||raw.isBlank()||raw.strip().length()>500)throw new IllegalArgumentException("Câu hỏi từ 1 đến 500 ký tự.");
        String q=raw.strip(),x=chuan(q);
        NguCanh cu=previous==null?NguCanh.rong():previous;
        boolean follow=tiep(x);
        ChuDe topic=chuDe(x);
        if(biMat(x))return clarify(q,NguCanh.riengTu(),"Trợ lý không xử lý mật khẩu, khóa API hoặc thông tin cá nhân. Hãy hỏi về dữ liệu kinh doanh không chứa thông tin nhạy cảm.");
        if(chiNoiBo(x))return new YeuCau(q,NguCanh.riengTu(),true,null,false);
        var found=tim(x,k,cu);
        boolean onlyProduct=found.size()==1&&(x.replaceAll("[?!. ]+$","").equals(chuan(found.get(0).ten()))||CODE.matcher(x.replaceAll("[?!. ]+$","")).matches());
        if(cu.chuDe()==ChuDe.RIENG_TU&&(follow||topic==ChuDe.KHONG_RO)&&found.isEmpty()
            &&!co(x,"toan cua hang","tong cua hang"))
            return clarify(q,NguCanh.riengTu(),"Câu trước liên quan dữ liệu nội bộ. Hãy ghi rõ câu hỏi mới (ví dụ: mã HD, PN, NV, KH hoặc doanh thu toàn cửa hàng hôm nay). Tôi không chuyển ngữ cảnh nội bộ sang API.");
        // Câu hỏi chỉ có kỳ mới: giữ nguyên chỉ tiêu đã hỏi (không dùng kỳ cũ).
        if(topic==ChuDe.KHONG_RO&&CHI_THOI_GIAN.matcher(x).matches()){
            if(!cu.chuDe().kinhDoanh())
                return clarify(q,cu,"Bạn muốn tra cứu chỉ tiêu nào trong kỳ này? Ví dụ: doanh thu, lợi nhuận gộp hoặc sản phẩm bán chạy.");
            String key=cu.chuDe().tuKhoa;
            if(cu.chuDe()==ChuDe.BAN_CHAY){
                if(cu.hoiHangDau())key+=" nhất";
                if(cu.theoSoLuong())key+=" theo số lượng";
            }
            return new YeuCau(key+" "+kyMoi(x),new NguCanh(cu.chuDe(),null,List.of(),null),false,null,true);
        }
        if(topic==ChuDe.KHONG_RO&&found.size()==1&&co(x,"con bao nhieu","con lai bao nhieu"))topic=ChuDe.TON_KHO;
        if(topic==ChuDe.KHONG_RO&&(onlyProduct||follow&&found.size()==1)&&cu.chuDe().theoSanPham())topic=cu.chuDe();
        if(topic==ChuDe.KHONG_RO&&follow&&found.isEmpty())
            return clarify(q,cu,"Bạn muốn hỏi cụ thể về giá bán, tồn kho, hạn sử dụng hay doanh thu? Hãy nêu chỉ tiêu cần tra cứu.");
        if(topic.theoSanPham()&&donGian(x)){
            boolean refer=follow||onlyProduct||co(x,"con bao nhieu trong kho","con bao nhieu hang","gia ban bao nhieu","ton kho bao nhieu","bao nhieu trong kho","han su dung bao lau");
            if(found.isEmpty()&&refer&&cu.sanPham().size()>0){
                if(co(x,"dau tien"))found=List.of(cu.sanPham().get(0));
                else if(cu.daChon()!=null)found=cu.sanPham().stream().filter(p->p.id()==cu.daChon()).toList();
                else if(cu.sanPham().size()==1)found=cu.sanPham();
                else return clarify(q,new NguCanh(topic,null,cu.sanPham(),null),chon(cu.sanPham()));
            }
            if(found.size()==1){
                SanPham p=found.get(0);
                NguCanh next=new NguCanh(topic,null,List.of(p),p.id());
                // Không đổi câu hỏi lịch sử/tương lai thành tồn kho hiện tại.
                if(!chiHienTai(x)){
                    if(topic==ChuDe.TON_KHO||topic==ChuDe.GIA_BAN)
                        return clarify(q,next,"FreshMart hiện chỉ tra cứu tồn kho và giá bán ở thời điểm hiện tại; chưa hỗ trợ lịch sử hoặc tương lai theo thực phẩm.");
                    return new YeuCau(q,next,false,null,false);
                }
                if(refer){
                    String effective=topic.tuKhoa+" "+p.ma();
                    // Hạn dùng có bộ lọc ngày, hết hạn, sắp hết hạn: giữ điều kiện rõ ràng.
                    if(topic==ChuDe.HAN_DUNG&&co(x,"sap het han","het han"))effective+=(co(x,"sap het han")?" sắp hết hạn":" đã hết hạn");
                    return new YeuCau(effective,next,false,null,true);
                }
                return new YeuCau(q,next,false,null,false);
            }
            if(found.size()>1)return new YeuCau(q,new NguCanh(topic,null,found,null),false,null,false);
            if(refer&&follow)return clarify(q,cu,"Hãy cho biết mã SP hoặc tên thực phẩm để tra cứu chính xác.");
        }
        if(topic.kinhDoanh()){
            if(topic!=ChuDe.BAN_CHAY&&follow&&!cu.sanPham().isEmpty()&&(!cu.chuDe().kinhDoanh()||cu.chuDe()==ChuDe.BAN_CHAY)
                &&!co(x,"toan cua hang","tong cua hang")&&!coNgay(x))
                return clarify(q,cu,"Bạn muốn hỏi doanh thu/lợi nhuận toàn cửa hàng hay riêng thực phẩm vừa hỏi? FreshMart hiện hỗ trợ số liệu toàn cửa hàng theo kỳ; hãy nêu rõ kỳ cần tra cứu.");
            if(topic!=ChuDe.BAN_CHAY&&co(x,"cua no","cua san pham do","cua mat hang do","cua san pham nay"))
                return clarify(q,cu,"FreshMart chưa hỗ trợ doanh thu hoặc lợi nhuận riêng của thực phẩm này. Bạn có thể hỏi số liệu toàn cửa hàng hoặc danh sách thực phẩm bán chạy.");
            boolean metricFollow=follow||x.matches("^(?:doanh thu|loi nhuan(?: gop)?|gia von|so hoa don)(?:\\s+bao nhieu)?[?!. ]*$");
            if(metricFollow&&cu.ky()!=null&&cu.chuDe().kinhDoanh()&&!ngayKhac(x)&&found.isEmpty()&&!co(x,"so sanh","so voi","chenh lech","cua no","san pham do","mat hang do")){
                String base=q.replaceFirst("[?!. ]+$","").stripTrailing();
                if(x.matches("^(?:(?:vay|con|the|va) )*(?:doanh thu|loi nhuan(?: gop)?|gia von|so hoa don)(?: bao nhieu| thi sao)?[?!. ]*$"))
                    base=topic.tuKhoa;
                String effective=base+khoang(cu.ky());
                if(effective.length()<=500)return new YeuCau(effective,new NguCanh(topic,cu.ky(),List.of(),null),false,null,true);
            }
            if(follow&&cu.ky()==null&&cu.chuDe().kinhDoanh()&&!ngayKhac(x))
                return clarify(q,cu,"Hãy nêu rõ kỳ cần tra cứu (hôm nay, hôm qua, tháng này hoặc một khoảng ngày).");
        }
        return new YeuCau(q,new NguCanh(topic,null,List.of(),null),false,null,false);
    }
}
