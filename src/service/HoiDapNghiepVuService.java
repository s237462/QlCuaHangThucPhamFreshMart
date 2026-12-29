package service;

import dao.HoiDapNghiepVuDAO;
import model.HoiDapNghiepVu.*;
import model.HoiDapKinhDoanh.Ky;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

/** Nhận diện một số câu hỏi chứng từ, nhập hàng, nhân sự; luôn trả lời nội bộ. */
public final class HoiDapNghiepVuService {
    private final HoiDapNghiepVuDAO dao;
    public HoiDapNghiepVuService(){this(new HoiDapNghiepVuDAO());}
    // Cho phép kiểm thử dịch vụ với DAO giả lập, không cần kết nối cơ sở dữ liệu.
    HoiDapNghiepVuService(HoiDapNghiepVuDAO dao){this.dao=Objects.requireNonNull(dao);}
    private enum Loai { KHONG, HOA_DON, THANH_TOAN, PHIEU_NHAP, NHAP_TONG, NHAN_SU, NHAN_VIEN, NGOAI_PHAM_VI }
    private static final Pattern MA=Pattern.compile("\\b(hd|pn|nv)\\s*(\\d+)\\b");
    private static final DateTimeFormatter NGAY=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter GIO=DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private static boolean co(String q,String...tu){
        for(String t:tu)if(Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(t)+"(?![\\p{L}\\p{N}])").matcher(q).find())return true;
        return false;
    }
    private static Loai loai(String q){
        var m=MA.matcher(q);
        if(m.find())return switch(m.group(1)){
            case "hd" -> Loai.HOA_DON; case "pn" -> Loai.PHIEU_NHAP; default -> Loai.NHAN_VIEN;
        };
        // Không để câu hỏi dự báo nhập hàng rơi vào truy vấn phiếu nhập lịch sử.
        if(co(q,"du bao","nhap them","nen nhap","can nhap","de xuat nhap","goi y nhap","se nhap","sap nhap"))return Loai.KHONG;
        if(HoiDapKhachHangService.noiBo(q))return Loai.KHONG;
        if(co(q,"nhan vien","thu ngan","nhan su")){
            if(co(q,"doanh so","doanh thu","ban chay","ban hang","hoa don","ban nhieu nhat","ban duoc"))return Loai.NHAN_VIEN;
            if(co(q,"bao nhieu","so luong","tong so","thong ke")&&
               !co(q,"tien luong","muc luong","thuong","ngay cong","gio lam","doanh thu","so tien","cham cong"))return Loai.NHAN_SU;
            return Loai.NGOAI_PHAM_VI;
        }
        if(co(q,"hoa don","thanh toan","doanh thu")&&co(q,"tien mat","chuyen khoan","phuong thuc thanh toan","hinh thuc thanh toan","thanh toan bang"))return Loai.THANH_TOAN;
        if(co(q,"chi tiet hoa don","ma hoa don","hoa don nao")||q.matches(".*\\bhoa don\\s+\\d+\\b.*"))return Loai.HOA_DON;
        if(co(q,"phieu nhap","nhap hang","tien nhap hang","tien hang da nhap","tien hang nhap")||
           (co(q,"nhap")&&co(q,"bao nhieu tien","tien hang","tong tien","gia tri","so phieu","bao nhieu phieu","bao nhieu lo"))){
            if(co(q,"chi tiet phieu nhap","phieu nhap nao","ma phieu nhap")||q.matches(".*\\bphieu nhap\\s+\\d+\\b.*"))return Loai.PHIEU_NHAP;
            if(co(q,"bao nhieu","tong","thong ke","gia tri","chi phi","tong tien","so phieu","so lo"))return Loai.NHAP_TONG;
            return Loai.KHONG;
        }
        return Loai.KHONG;
    }
    public static boolean nhanDien(String question){return loai(NguCanhHoiThoaiAI.chuan(question))!=Loai.KHONG;}

    public String traLoi(String question,boolean mau)throws SQLException{
        return traLoi(question,mau,null);
    }
    public String traLoi(String question,boolean mau,model.DuBaoAI.KetQua snapshot)throws SQLException{
        if(!util.PhanQuyen.quanLy())throw new SecurityException("Chỉ quản lý được tra cứu nghiệp vụ AI.");
        if(NguCanhHoiThoaiAI.biMat(question))return "Không hỗ trợ thông tin cá nhân, mật khẩu, khóa API hoặc tài khoản.";
        String q=NguCanhHoiThoaiAI.chuan(question);Loai l=loai(q);
        if(l==Loai.KHONG)return null;
        if(mau)return "DỮ LIỆU MÔ PHỎNG — chưa có chi tiết hóa đơn, phiếu nhập và nhân viên. Bấm Làm mới dữ liệu để tra cứu dữ liệu thật từ SQL Server.";
        if(co(q,"so sanh","so voi","chenh lech","tung ngay","tung thang","loi nhuan","gia von",
            "tien luong","muc luong","cham cong","thuong nhan vien","chi phi van hanh","khach hang","sua","xoa","huy hoa don","tao hoa don","tao phieu nhap"))
            return "Hiện chỉ hỗ trợ tra cứu chứng từ và số liệu nghiệp vụ theo một kỳ; không sửa, xóa hoặc truy vấn dữ liệu cá nhân qua trợ lý.";
        var m=MA.matcher(q);Integer id=null;int dem=0;
        while(m.find()){
            dem++;
            try{id=Integer.parseInt(m.group(2));if(id<=0)throw new NumberFormatException();}
            catch(NumberFormatException e){return "Mã không hợp lệ. Ví dụ: HD001, PN001, NV001.";}
        }
        if(dem>1)return "Hãy hỏi từng mã chứng từ hoặc nhân viên một lần.";
        if(l==Loai.HOA_DON||l==Loai.PHIEU_NHAP){
            if(co(q,"hom nay","hom qua","tuan nay","tuan truoc","thang nay","thang truoc","nam nay","nam truoc")||q.contains("/"))
                return "Khi tra cứu một mã chứng từ, ngày lập lấy trực tiếp từ chứng từ. Hãy hỏi bằng mã HD hoặc PN, không kèm điều kiện ngày.";
            if(id==null)return l==Loai.HOA_DON?"Vui lòng ghi rõ mã hóa đơn, ví dụ: HD001 gồm những sản phẩm nào?":"Vui lòng ghi rõ mã phiếu nhập, ví dụ: PN001 nhập những thực phẩm nào?";
            return chungTu(l==Loai.HOA_DON?dao.hoaDon(id):dao.phieuNhap(id),l==Loai.HOA_DON,id);
        }
        if(l==Loai.NGOAI_PHAM_VI)return "Chưa hỗ trợ nghiệp vụ này. Hãy hỏi số nhân viên hiện tại, doanh số một mã NV hoặc nhân viên bán hàng nhiều nhất theo kỳ.";
        if(l==Loai.NHAN_SU){
            if(co(q,"luong nhan vien")&&!co(q,"so luong nhan vien"))return "Không hỗ trợ tra cứu tiền lương.";
            if(co(q,"hom qua","tuan truoc","thang truoc","nam truoc","thang nay","nam nay","tuan nay")||q.contains("/")||q.matches(".*\\b(?:thang|nam) \\d+\\b.*")||q.matches(".*\\b\\d+ ngay\\b.*"))
                return "Chỉ thống kê trạng thái nhân viên tại thời điểm hiện tại, không có lịch sử trạng thái theo kỳ.";
            NhanSu a=dao.nhanSu();
            return "Nhân sự hiện tại:\n• Tổng nhân viên: "+so(a.tong())+"\n• Đang làm việc: "+so(a.dangLam())+"\n• Ngừng làm việc: "+so(a.ngungLam());
        }
        if(l==Loai.NHAP_TONG && (co(q,"nha cung cap","san pham","thuc pham","mat hang","danh muc","so luong","kg","chai","hop","loai")||
           Pattern.compile("\\b(?:sp|ncc)\\s*\\d+\\b").matcher(q).find()))
            return "Hiện hỗ trợ tổng giá trị nhập hàng toàn cửa hàng và chi tiết từng phiếu theo mã PN. Chưa hỗ trợ lọc riêng sản phẩm/nhà cung cấp.";
        if(l==Loai.NHAP_TONG&&snapshot!=null&&snapshot.duBao().stream().anyMatch(p->p.ten()!=null&&!p.ten().isBlank()&&co(q,NguCanhHoiThoaiAI.chuan(p.ten()))))
            return "Chưa hỗ trợ tổng nhập riêng theo sản phẩm. Hãy hỏi tổng toàn cửa hàng hoặc chi tiết một mã PN.";
        if((l==Loai.NHAN_VIEN||l==Loai.THANH_TOAN)&&co(q,"da huy","chua thanh toan","huy nhieu","bi huy"))
            return "Phân tích doanh số và phương thức thanh toán chỉ tính hóa đơn đã thanh toán. Chưa có thống kê riêng hóa đơn hủy theo tiêu chí này.";
        if(l==Loai.THANH_TOAN&&co(q,"the tin dung","the ngan hang","tien ao","vi dien tu","momo","zalopay","the")){
            // "theo" không khớp từ "the" nhờ so khớp theo ranh giới từ.
            return "FreshMart hiện hỗ trợ thống kê thanh toán tiền mặt và chuyển khoản. Hãy hỏi một trong hai phương thức.";
        }
        if(l==Loai.NHAN_VIEN && co(q,"san pham","thuc pham","mat hang","ban it nhat","thap nhat","it nhat","so luong"))
            return "Hiện hỗ trợ xếp hạng nhân viên theo doanh thu thuần hoặc số hóa đơn đã thanh toán, không cộng số lượng hàng khác đơn vị.";
        boolean rank=co(q,"cao nhat","nhieu nhat","lon nhat","xep hang","top","nhan vien nao","thu ngan nao");
        if(l==Loai.NHAN_VIEN&&id==null&&!rank)return "Hãy ghi mã NV (ví dụ: doanh số NV001 tháng này) hoặc hỏi nhân viên có doanh số cao nhất.";
        Ky k;
        try {
            k=HoiDapKinhDoanhService.ky(q,dao.ngayHienTai());
        }catch(IllegalArgumentException|DateTimeException e){
            return "Khoảng thời gian không hợp lệ hoặc chưa được hỗ trợ. Hãy dùng hôm nay, hôm qua, tuần này, tháng này, 7 ngày qua hoặc từ dd/MM/yyyy đến dd/MM/yyyy.";
        }
        String head=NGAY.format(k.tu())+" – "+NGAY.format(k.den())+" ("+k.ten()+")";
        return switch(l){
            case THANH_TOAN -> thanhToan(q,k,head);
            case NHAP_TONG -> {
                NhapTong a=dao.nhapTong(k);
                yield "Tình hình nhập hàng • "+head+"\n• Số phiếu nhập: "+so(a.soPhieu())
                    +"\n• Số lô nhập: "+so(a.soLo())+"\n• Tổng giá trị nhập: "+tien(a.tongTien())
                    +"\nGiá trị nhập hàng không phải chi phí hàng đã bán.";
            }
            case NHAN_VIEN -> nhanVien(q,k,head,id);
            default -> "Chưa hỗ trợ câu hỏi này.";
        };
    }
    private String thanhToan(String q,Ky k,String head)throws SQLException{
        boolean cash=co(q,"tien mat"), bank=co(q,"chuyen khoan");
        var ds=dao.thanhToan(k);
        var b=new StringBuilder("Hóa đơn đã thanh toán theo phương thức • "+head+"\n");
        if(cash||bank){
            if(cash)b.append(tongPhuongThuc(ds,"tien mat","Tiền mặt"));
            if(bank)b.append(tongPhuongThuc(ds,"chuyen khoan","Chuyển khoản"));
        }else if(ds.isEmpty())b.append("Không có hóa đơn đã thanh toán trong kỳ.\n");
        else for(var a:ds)b.append("• ").append(Objects.toString(a.phuongThuc(),"Chưa xác định")).append(": ")
            .append(so(a.soHoaDon())).append(" hóa đơn — ").append(tien(a.tong())).append("\n");
        return b+"Không tính hóa đơn đã hủy.";
    }
    private static String tongPhuongThuc(List<ThanhToan> ds,String key,String ten){
        long count=0;BigDecimal total=BigDecimal.ZERO;
        for(var a:ds)if(NguCanhHoiThoaiAI.chuan(a.phuongThuc()).equals(key)){
            count+=a.soHoaDon();total=total.add(a.tong());
        }
        return "• "+ten+": "+so(count)+" hóa đơn — "+tien(total)+"\n";
    }
    private String nhanVien(String q,Ky k,String head,Integer id)throws SQLException{
        boolean theoHoaDon=co(q,"so hoa don","hoa don nhieu nhat","nhieu hoa don","lap hoa don","lap nhieu");
        List<XepHang> ds=dao.doanhSoNhanVien(k,id,theoHoaDon);
        if(ds.isEmpty())return id!=null?"Không tìm thấy nhân viên "+ma("NV",id)+".":"Không có hóa đơn đã thanh toán trong kỳ "+head+".";
        var b=new StringBuilder("Doanh số nhân viên • "+head+"\n");
        if(id==null)b.append("Xếp hạng theo ").append(theoHoaDon?"số hóa đơn":"doanh thu thuần").append(" (tối đa 20 nhân viên):\n");
        int i=1;
        for(var a:ds)b.append(id==null?(i++)+". ":"• ").append(ma("NV",a.id())).append(" — ").append(a.ten())
            .append(": ").append(tien(a.tongTien())).append(" • ").append(so(a.soPhieu())).append(" hóa đơn\n");
        return b+"Chỉ tính hóa đơn đã thanh toán; đây là doanh số theo người lập hóa đơn, không phải lợi nhuận hay tiền lương.";
    }
    private static String chungTu(ChungTu a,boolean hd,int id){
        String code=ma(hd?"HD":"PN",id);
        if(a==null)return "Không tìm thấy "+(hd?"hóa đơn ":"phiếu nhập ")+code+". Hãy kiểm tra lại mã.";
        var b=new StringBuilder((hd?"Hóa đơn ":"Phiếu nhập ")+code+"\n• Ngày lập: "+GIO.format(a.ngay()));
        if(hd)b.append("\n• Trạng thái: ").append(a.trangThai()).append("\n• Phương thức: ").append(a.phuongThuc());
        else b.append("\n• Nhà cung cấp: ").append(a.nhaCungCap());
        b.append("\n• ").append(hd?"Tổng giá trị hóa đơn: ":"Tổng giá trị nhập: ").append(tien(a.tong()));
        b.append("\n• Số mặt hàng: ").append(so(a.soMatHang())).append("\n");
        if(a.matHang().isEmpty())b.append("Không có dòng hàng chi tiết.\n");
        for(var x:a.matHang())b.append("– ").append(ma("SP",x.id())).append(" ").append(x.ten()).append(": ")
            .append(so(x.soLuong())).append(" ").append(x.donVi()).append(" — ").append(tien(x.thanhTien())).append("\n");
        if(a.soMatHang()>a.matHang().size())b.append("Hiển thị tối đa 20 mặt hàng. Xem chi tiết chứng từ đầy đủ tại trang quản lý.\n");
        if(hd)b.append("Tổng hóa đơn đã trừ giảm giá cấp hóa đơn; nếu đã hủy thì không tính vào doanh thu.");
        return b.toString().stripTrailing();
    }
    private static String ma(String prefix,int id){return prefix+String.format(Locale.ROOT,"%03d",id);}
    private static String so(Number x){
        var f=NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));f.setMaximumFractionDigits(6);
        return x==null?"không có dữ liệu":f.format(x);
    }
    private static String tien(BigDecimal x){return so(x)+" đ";}
}
