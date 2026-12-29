package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PhieuHuy(int id, LocalDateTime ngay, String nguoi, String lyDo, List<Dong> ds){
    public String ma(){return String.format("PH%03d",id);}
    public record Nguoi(int id,String ten){
        public String toString(){return ten+" • NV"+id;}
    }
    public record Dong(int id,String ten,String donVi,BigDecimal sl,BigDecimal gia){
        public String ma(){return String.format("LH%03d",id);}
        public BigDecimal tien(){return sl.multiply(gia);}
    }
    public BigDecimal tong(){
        BigDecimal t=BigDecimal.ZERO;
        for(Dong d:ds)t=t.add(d.tien());
        return t;
    }
}
