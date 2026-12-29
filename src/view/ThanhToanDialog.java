package view;

import static view.BanHangPanel.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.*;
import model.BanHang;
import model.BanHang.*;
import model.GioHang;
import service.BanHangService;

@SuppressWarnings("serial")
public class ThanhToanDialog extends JDialog {
    private final BanHangService service;
    private final Map<Integer,BigDecimal> gio;
    private final List<Dong> ds;
    private final Nguoi kh;
    private final BigDecimal tong;
    private final JComboBox<Nguoi> nv;
    private final JComboBox<String> cach=new JComboBox<>(new String[]{"Tiền mặt","Chuyển khoản"});
    private final JTextField nhan=new JTextField();
    private final JCheckBox ck=new JCheckBox("Đã kiểm tra tài khoản và nhận đủ tiền");
    private final JLabel thua=chu("",15,XANH);
    private final JButton ok=nut("Xác nhận đã thu tiền",XANH,Color.WHITE),huy=nut("Quay lại",NEN,CHU);
    private final JTextArea giay=new JTextArea();
    boolean daLuu,canTai;
    private boolean ban;

    ThanhToanDialog(BanHangPanel cha,BanHangService service,DuLieu data,Map<Integer,BigDecimal> gio,Nguoi kh){
        super(SwingUtilities.getWindowAncestor(cha),"FreshMart • Thanh toán",ModalityType.APPLICATION_MODAL);
        this.service=service;this.gio=gio;this.kh=kh;
        ds=GioHang.tinh(data.sp(),gio);tong=BanHang.tong(ds,false);
        nv=new JComboBox<>(data.nv().toArray(new Nguoi[0]));nguoi(nv,"Chọn thu ngân");nv.setSelectedIndex(nv.getItemCount()==1?0:-1);nv.setEnabled(false);
        JPanel root=hop(new BorderLayout(0,12),18);setContentPane(root);
        root.add(cap(chu("Kiểm tra hóa đơn",20,CHU),chu(ten(kh),14,MO)),BorderLayout.NORTH);
        giay.setEditable(false);giay.setFont(giay.getFont().deriveFont(14f));giay.setLineWrap(true);giay.setWrapStyleWord(true);
        giay.setText(noiDung(ds));giay.setCaretPosition(0);
        JScrollPane sc=cuon(giay);sc.setPreferredSize(new Dimension(580,240));root.add(sc);
        JPanel bot=hop(new BorderLayout(0,10),0);
        JPanel form=hop(new GridLayout(4,2,10,7),0);
        form.add(chu("Thu ngân",14,CHU));form.add(nv);
        form.add(chu("Phương thức",14,CHU));form.add(cach);
        form.add(chu("Khách cần trả",16,CHU));form.add(chu(tien(tong),19,XANH));
        JLabel lbl=chu("Tiền khách đưa (đ)",14,CHU);form.add(lbl);
        nhan.putClientProperty("JTextField.placeholderText","Ví dụ 200000");
        CardLayout card=new CardLayout();JPanel field=hop(card,0);field.add(nhan,"tm");field.add(ck,"ck");form.add(field);
        bot.add(form,BorderLayout.NORTH);bot.add(thua);
        JPanel nut=hop(new GridLayout(1,2,8,0),0);nut.add(huy);nut.add(ok);bot.add(nut,BorderLayout.SOUTH);
        root.add(bot,BorderLayout.SOUTH);
        cach.addActionListener(e->{boolean tm=cach.getSelectedIndex()==0;lbl.setText(tm?"Tiền khách đưa (đ)":"Xác nhận thủ công");card.show(field,tm?"tm":"ck");ck.setSelected(false);capNhat();});
        nv.addActionListener(e->capNhat());ck.addActionListener(e->capNhat());
        nhan.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){capNhat();}
            public void removeUpdate(DocumentEvent e){capNhat();}
            public void changedUpdate(DocumentEvent e){capNhat();}
        });
        huy.addActionListener(e->{if(!ban)dispose();});ok.addActionListener(e->luu());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){if(!ban)dispose();}});
        capNhat();pack();setLocationRelativeTo(cha);
    }

    static String noiDung(List<Dong> ds){
        StringBuilder b=new StringBuilder();
        for(Dong d:ds){
            b.append(d.ten()).append(String.format("    •    LH%03d    •    HSD ",d.lo()))
             .append(d.han().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("\n")
             .append(so(d.sl())).append(" ").append(d.dv()).append(" × ").append(tien(d.gia()));
            if(d.giam().signum()>0)b.append("   giảm ").append(so(d.giam())).append("%");
            b.append("    =    ").append(tien(d.tien())).append("\n\n");
        }
        BigDecimal goc=BanHang.tong(ds,true),t=BanHang.tong(ds,false);
        return b+"Tạm tính     "+tien(goc)+"\nGiảm giá     "+tien(goc.subtract(t))+"\nTỔNG CỘNG     "+tien(t);
    }
    private BigDecimal soTien(){
        if(cach.getSelectedIndex()==1)return ck.isSelected()?tong:null;
        String s=nhan.getText().trim().replace(',','.');
        return s.matches("[0-9]{1,20}([.][0-9]{1,2})?")?new BigDecimal(s):null;
    }
    private void capNhat(){
        BigDecimal t=soTien();boolean du=t!=null&&t.compareTo(tong)>=0;
        ok.setEnabled(!ban && nv.getSelectedIndex()>=0 && du);
        thua.setForeground(du?XANH:DO);
        if(cach.getSelectedIndex()==1)thua.setText(du?"Đã xác nhận thủ công":"Kiểm tra tiền vào tài khoản trước khi lưu.");
        else if(t==null)thua.setText("Nhập số tiền, không dùng dấu phân cách hàng nghìn.");
        else thua.setText(du?"Tiền thừa    "+tien(t.subtract(tong)):"Còn thiếu    "+tien(tong.subtract(t)));
    }
    private void luu(){
        if(ban||!ok.isEnabled())return;
        Nguoi nguoi=(Nguoi)nv.getSelectedItem();String pt=(String)cach.getSelectedItem();BigDecimal t=soTien();
        ban=true;
        for(Component c:new Component[]{nv,cach,nhan,ck,ok,huy})c.setEnabled(false);
        thua.setText("Đang lưu hóa đơn…");
        new SwingWorker<HoaDon,Void>(){
            protected HoaDon doInBackground()throws Exception{return service.luu(gio,ds,nguoi,kh,pt,t);}
            protected void done(){
                HoaDon hd;
                try{hd=get();}
                catch(Exception e){
                    canTai=true;ban=false;
                    Throwable loi=e.getCause()==null?e:e.getCause();
                    ThongBaoDialog.showMessageDialog(ThanhToanDialog.this,loi.getMessage()+"\nKiểm tra lịch sử trước khi thử lại nếu mất kết nối.","Chưa xác nhận được hóa đơn",JOptionPane.WARNING_MESSAGE);
                    dispose();return;
                }
                daLuu=true;ban=false;
                String ma=String.format("HD%03d",hd.id());
                setTitle("Đã thanh toán • "+ma);
                giay.setText("FRESHMART     "+ma+"\n"+hd.ngay().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
                    +"\nThu ngân    "+ten(nguoi)+"\nKhách    "+ten(kh)+"\n\n"+noiDung(ds)+"\n"+pt+"    "+tien(t)
                    +"\nTiền thừa    "+tien(t.subtract(tong))+"\n\nCảm ơn quý khách!");
                giay.setCaretPosition(0);
                JPanel p=hop(new BorderLayout(0,10),16);p.add(chu("Đã thanh toán • "+ma,19,XANH),BorderLayout.NORTH);
                p.add(cuon(giay));
                JButton in=nut("In hóa đơn",XANH,Color.WHITE),dong=nut("Đơn tiếp theo",NEN,CHU);
                in.addActionListener(e->{try{giay.print();}catch(Exception ex){ThongBaoDialog.showMessageDialog(ThanhToanDialog.this,"Đã lưu đơn. Không in được: "+ex.getMessage());}});
                dong.addActionListener(e->dispose());p.add(cap(in,dong),BorderLayout.SOUTH);
                setContentPane(p);revalidate();repaint();
            }
        }.execute();
    }
}
