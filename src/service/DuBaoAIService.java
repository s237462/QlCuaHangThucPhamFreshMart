package service;

import dao.AIDAO;
import model.DuBaoAI.*;
import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.sql.SQLException;

/** Dự báo thống kê/hồi quy, kiểm định theo thời gian. Không tạo phiếu nhập hoặc đổi giá. */
public final class DuBaoAIService {
    private final AIDAO dao = new AIDAO();
    private static final int MIN_NGAY=21, HOLDOUT=7;
    public KetQua tai(int ky) throws SQLException { return tinh(dao.tai(),ky); }

    /** Bộ số liệu minh họa, không kết nối hoặc ghi cơ sở dữ liệu. */
    public static DuLieu duLieuMau(LocalDate ngay){
        String[] names={"Cà chua","Cà rốt","Thịt heo","Sữa Vinamilk","Coca Cola","Chuối","Bông cải xanh"};
        String[] units={"kg","kg","kg","Hộp","Lon","kg","kg"};
        double[] daily={6,4,5,12,9,3,2};
        int[][] ton={{18,8},{20,9},{5,9},{45,20},{100,0},{0,0},{3,6}};
        int[][] hsd={{2,15},{4,17},{1,10},{3,25},{45,0},{0,0},{-1,2}};
        var sp=new ArrayList<SanPham>();var lo=new ArrayList<Lo>();int id=1;
        for(int i=0;i<names.length;i++){
            Map<LocalDate,Double> ban=new HashMap<>();
            for(int t=60;t>0;t--){
                LocalDate d=ngay.minusDays(t);
                if(i==6&&t>10)continue;
                ban.put(d,Math.max(0,daily[i]+((t+i)%5-2)+(d.getDayOfWeek().getValue()>=6?2:0)));
            }
            double valid=0;
            for(int j=0;j<2;j++)if(ton[i][j]>0){
                lo.add(new Lo(id++,i+1,ngay.plusDays(hsd[i][j]),BigDecimal.valueOf(ton[i][j]),BigDecimal.ZERO));
                if(hsd[i][j]>=0)valid+=ton[i][j];
            }
            sp.add(new SanPham(i+1,names[i],units[i],BigDecimal.valueOf(valid),BigDecimal.valueOf(5),true,
                ngay.minusDays(i==6?10:60),Map.copyOf(ban)));
        }
        return new DuLieu(ngay,List.copyOf(sp),List.copyOf(lo),
            new KinhDoanh(142,BigDecimal.valueOf(12540000),BigDecimal.valueOf(3650000)));
    }
    private record Mau(LocalDate ngay,double sl) {}
    private interface Ham { double duBao(LocalDate d); }
    private record Khop(String ten,Ham ham,double mae) {}
    private static final List<String> MO_HINH=List.of("Trung bình", "Hồi quy tuyến tính", "Trung bình theo thứ");
    private static double so(BigDecimal x){return x==null?0:Math.max(0,x.doubleValue());}
    private static double tron(double x){return Math.round(Math.max(0,x)*1000d)/1000d;}
    private static double len(double x,String unit){
        String u=unit==null?"":unit.strip().toLowerCase(Locale.ROOT);
        int scale=Set.of("hộp","lon","chai","gói","cái","quả","bịch","túi","hũ","thùng","vỉ","chiếc").contains(u)?0:3;
        return BigDecimal.valueOf(Math.max(0,x)).setScale(scale,RoundingMode.CEILING).doubleValue();
    }
    private static double tb(List<Mau> a){return a.stream().mapToDouble(Mau::sl).average().orElse(0);}
    private static Ham hoc(int model,List<Mau> a) {
        double avg=tb(a);
        if(model==0)return d->avg;
        if(model==2){
            double[] s=new double[7];int[] n=new int[7];
            for(Mau m:a){int i=m.ngay().getDayOfWeek().getValue()-1;s[i]+=m.sl();n[i]++;}
            return d->{int i=d.getDayOfWeek().getValue()-1;return n[i]==0?avg:s[i]/n[i];};
        }
        LocalDate goc=a.get(0).ngay();
        double mx=a.stream().mapToLong(m->ChronoUnit.DAYS.between(goc,m.ngay())).average().orElse(0);
        double xy=0,xx=0;
        for(Mau m:a){double x=ChronoUnit.DAYS.between(goc,m.ngay())-mx;xy+=x*(m.sl()-avg);xx+=x*x;}
        double slope=xx==0?0:xy/xx;
        return d->Math.max(0,avg+slope*(ChronoUnit.DAYS.between(goc,d)-mx));
    }
    private static Khop chon(List<Mau> a){
        var train=a.subList(0,a.size()-HOLDOUT);var val=a.subList(a.size()-HOLDOUT,a.size());
        int best=0;double mae=Double.POSITIVE_INFINITY;
        for(int i=0;i<MO_HINH.size();i++){
            Ham h=hoc(i,train);
            double e=val.stream().mapToDouble(m->Math.abs(h.duBao(m.ngay())-m.sl())).average().orElse(0);
            if(e<mae-1e-9){best=i;mae=e;}
        }
        return new Khop(MO_HINH.get(best),hoc(best,a),mae);
    }
    private static class TonLo{
        final Lo lo; double sl;
        TonLo(Lo l){lo=l;sl=so(l.ton());}
    }
    public static KetQua tinh(DuLieu d,int ky){
        if(d==null||!(ky==7||ky==14||ky==30))throw new IllegalArgumentException("Chọn kỳ dự báo 7, 14 hoặc 30 ngày.");
        var db=new ArrayList<DuBao>();var rr=new ArrayList<RuiRo>();
        var loSP=new HashMap<Integer,List<Lo>>();
        for(Lo l:d.lo())loSP.computeIfAbsent(l.sp(),k->new ArrayList<>()).add(l);
        for(SanPham sp:d.sp()){
            List<Mau> hist=new ArrayList<>();
            if(sp.batDau()!=null){
                LocalDate tu=sp.batDau().isAfter(d.ngay().minusDays(AIDAO.LICH_SU))?sp.batDau():d.ngay().minusDays(AIDAO.LICH_SU);
                for(LocalDate n=tu;n.isBefore(d.ngay());n=n.plusDays(1))
                    hist.add(new Mau(n,Math.max(0,sp.ban().getOrDefault(n,0d))));
            }
            int coBan=(int)hist.stream().filter(m->m.sl()>0).count();
            Khop m=sp.dangBan()&&hist.size()>=MIN_NGAY&&coBan>=3
                &&hist.subList(0,hist.size()-HOLDOUT).stream().anyMatch(x->x.sl()>0)?chon(hist):null;
            List<Double> duKien=new ArrayList<>();
            if(m!=null)for(int i=1;i<=30;i++)duKien.add(tron(m.ham().duBao(d.ngay().plusDays(i))));
            List<TonLo> lots=loSP.getOrDefault(sp.id(),List.of()).stream()
                .sorted(Comparator.comparing(Lo::hetHan).thenComparingInt(Lo::id))
                .map(TonLo::new).toList();
            var duHet=new HashMap<Integer,Double>();
            // Mô phỏng FEFO, hết hạn hôm nay không tính vào lượng có thể bán ngày mai.
            for(TonLo l:lots) if(!l.lo.hetHan().isAfter(d.ngay()))duHet.put(l.lo.id(),l.sl);
            double unmet=0,duCuoi=0;
            for(int i=1;m!=null&&i<=30;i++){
                LocalDate date=d.ngay().plusDays(i);
                double can=duKien.get(i-1);
                for(TonLo l:lots){
                    if(l.lo.hetHan().isBefore(date))continue;
                    double take=Math.min(can,l.sl);can-=take;l.sl-=take;
                }
                if(i<=ky)unmet+=can;
                for(TonLo l:lots)if(l.lo.hetHan().equals(date))duHet.put(l.lo.id(),l.sl);
                if(i==ky)duCuoi=lots.stream().filter(l->l.lo.hetHan().isAfter(date)).mapToDouble(l->l.sl).sum();
            }
            if(sp.dangBan()){
                Double nhu=m==null?null:tron(duKien.subList(0,ky).stream().mapToDouble(Double::doubleValue).sum());
                Double nhap=m==null?null:len(unmet+Math.max(0,so(sp.tonMin())-duCuoi),sp.dv());
                db.add(new DuBao(sp.id(),sp.ten(),sp.dv(),hist.size(),coBan,m==null?"Chưa đủ dữ liệu":m.ten(),
                    m==null?null:tron(m.mae()),nhu,sp.tonBan(),nhap,
                    m==null?List.of():List.copyOf(duKien.subList(0,ky))));
            }
            for(TonLo l:lots){
                long con=ChronoUnit.DAYS.between(d.ngay(),l.lo.hetHan());
                if(con>30)continue;
                Double du=con<=0?Double.valueOf(so(l.lo.ton())):m==null?null:duHet.get(l.lo.id());
                String muc,goiY;
                if(con<0){muc="Đã hết hạn";goiY="Cách ly, kiểm tra và lập phiếu hủy. Không bán.";}
                else if(con==0){muc="Hết hạn hôm nay";goiY="Kiểm tra ngay, không tính vào tồn bán ngày mai.";}
                else if(!sp.dangBan()){muc="Ngừng bán";goiY="Kiểm tra tồn và xử lý theo quy định cửa hàng.";}
                else if(du==null){muc="Thiếu dữ liệu";goiY="Kiểm tra thủ công, ưu tiên lô có hạn gần nhất.";}
                else if(du>0.0005){
                    muc=con<=3?"Cao":"Có nguy cơ";
                    goiY="Ưu tiên bán FEFO; cân nhắc khuyến mãi theo quy định, không tự đổi giá.";
                }else{muc="Thấp";goiY="Theo dõi, ưu tiên bán lô hết hạn trước.";}
                rr.add(new RuiRo(l.lo.id(),sp.id(),sp.ten(),sp.dv(),l.lo.hetHan(),con,
                    l.lo.ton(),du==null?null:tron(du),muc,goiY));
            }
        }
        db.sort(Comparator.comparingInt((DuBao x)->x.nhap()==null?2:x.nhap()>0?0:1).thenComparing(DuBao::ten));
        rr.sort(Comparator.comparingLong(RuiRo::conNgay).thenComparing(RuiRo::ten));
        return new KetQua(d.ngay(),ky,d.kinhDoanh(),List.copyOf(db),List.copyOf(rr));
    }
}
