package model;

import java.math.BigDecimal;
import java.util.*;
import model.BanHang.*;

public class GioHang {
    private final Map<Integer,BigDecimal> ds=new LinkedHashMap<>();
    public Map<Integer,BigDecimal> danhSach(){return new LinkedHashMap<>(ds);}
    public BigDecimal lay(int id){return ds.getOrDefault(id,BigDecimal.ZERO);}
    public void xoa(int id){ds.remove(id);}
    public void xoaHet(){ds.clear();}
    public void dat(SP sp,BigDecimal sl){
        chiaLo(sp,sl);
        ds.put(sp.id(),sl);
    }

    // DAO đã sắp lô theo hạn sử dụng gần nhất, sau đó theo mã lô.
    public static List<Dong> chiaLo(SP sp,BigDecimal sl){
        if(sp==null)throw new IllegalArgumentException("Sản phẩm đã ngừng bán hoặc bị xóa.");
        if(sl==null || sl.signum()<=0 || sl.stripTrailingZeros().scale()>3)
            throw new IllegalArgumentException("Nhập số lượng dương, tối đa 3 chữ số lẻ.");
        if(!sp.canLe() && sl.stripTrailingZeros().scale()>0)
            throw new IllegalArgumentException("Đơn vị "+sp.dv()+" cần số lượng nguyên.");
        List<Dong> kq=new ArrayList<>();
        BigDecimal con=sl;
        for(Lo lo:sp.ds()){
            if(con.signum()==0)break;
            BigDecimal x=con.min(lo.ton());
            if(x.signum()<=0)continue;
            kq.add(new Dong(sp.id(),sp.ten(),sp.dv(),lo.id(),lo.han(),x.stripTrailingZeros(),sp.gia(),lo.giam()));
            con=con.subtract(x);
        }
        if(con.signum()>0)throw new IllegalArgumentException(sp.ten()+" chỉ còn "+sp.ton().stripTrailingZeros().toPlainString()+" "+sp.dv()+" có thể bán.");
        return kq;
    }
    public static List<Dong> tinh(Map<Integer,SP> sp,Map<Integer,BigDecimal> gio){
        List<Dong> ds=new ArrayList<>();
        for(var e:gio.entrySet())ds.addAll(chiaLo(sp.get(e.getKey()),e.getValue()));
        return ds;
    }
}
