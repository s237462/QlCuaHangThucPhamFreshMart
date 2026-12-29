package view;

import model.DuBaoAI.*;
import service.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.datatransfer.StringSelection;
import java.time.LocalTime;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/** Trang quản lý AI, dùng các thành phần Swing và màu sắc hiện có của FreshMart. */
@SuppressWarnings("serial")
public final class TroLyAIPanel extends JPanel {
    static final Color BG=new Color(0xEDF3F1), INK=new Color(0x183B31), GREEN=new Color(0x0B7557),
        MUTED=new Color(0x61766F), LINE=new Color(0xD8E4DF), MINT=new Color(0xDDF3E5);
    private final util.Session session=util.Session.get();
    private final boolean admin=util.PhanQuyen.quanLy();
    private final DuBaoAIService service=new DuBaoAIService();
    private final TroLyAIService troLy=new TroLyAIService();
    private NguCanhHoiThoaiAI.NguCanh nguCanh=NguCanhHoiThoaiAI.NguCanh.rong();
    final JTabbedPane tabs=new JTabbedPane();
    final JComboBox<Integer> ky=new JComboBox<>(new Integer[]{7,14,30});
    final JButton refresh=button("Làm mới dữ liệu",true), demo=button("Dữ liệu mẫu",false);
    final JLabel trangThai=label("Chọn Làm mới dữ liệu để bắt đầu.",12,MUTED,false);
    final JLabel[] cards={label("—",25,GREEN,true),label("—",25,GREEN,true),label("—",25,INK,true)};
    final DefaultTableModel duBaoModel=tableModel(new String[]{"Mã SP","Tên thực phẩm","Đơn vị","Tồn bán","Dự báo bán","Đề xuất nhập","MAE","Mô hình"},
        new Class<?>[]{String.class,String.class,String.class,Number.class,Number.class,Number.class,Number.class,String.class});
    final DefaultTableModel ruiRoModel=tableModel(new String[]{"Mã lô","Thực phẩm","ĐVT","Hạn sử dụng","Còn ngày","Tồn hiện tại","Tồn dự kiến","Nguy cơ"},
        new Class<?>[]{String.class,String.class,String.class,java.time.LocalDate.class,Long.class,Number.class,Number.class,String.class});
    final JTable duBao=table(duBaoModel), ruiRo=table(ruiRoModel);
    final JTextArea moTa=area(), hanMoTa=area();
    private final ChatHistory history=new ChatHistory();
    private final JScrollPane chatScroll=new JScrollPane(history);
    private final JLabel charCount=label("0 / 500",11,MUTED,false);
    final JTextField question=new JTextField();
    final JCheckBox api=new JCheckBox("Dùng mô hình AI qua API");
    final JButton send=button("Gửi câu hỏi",true), clear=button("Xóa hội thoại",false);
    final JLabel apiStatus=label("",12,MUTED,false);
    final ForecastChart chart=new ForecastChart();
    final JPanel chatPage=new JPanel(new BorderLayout(0,8));
    // Khi hỏi đáp, thu gọn khu vực thống kê để ưu tiên nội dung hội thoại.
    private final JPanel summaryCards=panel(new GridLayout(1,3,12,0));
    final JPanel choices=panel(new GridLayout(0,2,8,5));
    final JButton toggleChoices=button("Ẩn gợi ý",false);
    final java.util.List<JButton> suggestionButtons=new java.util.ArrayList<>();
    KetQua data;
    boolean busy, asking, opened, dataMau;
    private javax.swing.Timer thinkingTimer;

    public TroLyAIPanel(){
        super(new BorderLayout(0,14));setBackground(BG);setBorder(new EmptyBorder(20,22,16,22));
        if(!util.PhanQuyen.mo("Trợ lý AI")){add(label("Không có quyền sử dụng Trợ lý AI.",17,INK,true));return;}
        if(admin){
            add(top(),BorderLayout.NORTH);
            tabs.addTab("Dự báo nhập hàng",forecastPage());
            tabs.addTab("Phân tích hạn sử dụng",riskPage());
        } else {
            JPanel heading=panel(new BorderLayout(8,4));
            heading.add(label("Hỗ trợ nghiệp vụ bán hàng",21,INK,true),BorderLayout.NORTH);
            heading.add(label("Tra cứu thực phẩm, tồn kho, hạn dùng, điểm thành viên và khuyến mãi",13,MUTED,false));
            add(heading,BorderLayout.NORTH);
        }
        tabs.addTab("Hỏi đáp AI",assistantPage());
        tabs.addChangeListener(e->{
            summaryCards.setVisible(tabs.getSelectedComponent()!=chatPage);
            revalidate();repaint();
        });
        tabs.setFont(tabs.getFont().deriveFont(Font.BOLD,14f));
        add(tabs,BorderLayout.CENTER);
        add(trangThai,BorderLayout.SOUTH);
        refresh.addActionListener(e->tai());
        demo.addActionListener(e->xemMau());
        ky.addActionListener(e->{if(opened&&!busy&&!asking){if(dataMau)xemMau();else tai();}});
        duBao.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())forecastDetail();});
        ruiRo.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())riskDetail();});
        send.addActionListener(e->ask());question.addActionListener(e->ask());
        clear.addActionListener(e->{
            resetChat((dataMau?"DỮ LIỆU MÔ PHỎNG — không phải số liệu thật.\n\n":"")+greeting());
            hienGoiY(true);
        });
        toggleChoices.addActionListener(e->hienGoiY(!choices.isVisible()));
        api.addActionListener(e->showApiStatus());
        question.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){updateCount();}
            public void removeUpdate(DocumentEvent e){updateCount();}
            public void changedUpdate(DocumentEvent e){updateCount();}
        });
        showApiStatus();capNhatNut();
    }
    public void onOpen(){if(!active())return;capNhatNut();if(!opened){
        opened=true;
        if(admin)tai();else {trangThai.setText("Tra cứu dữ liệu hiện tại • Không truy cập doanh thu, lợi nhuận hoặc API");capNhatNut();}
    }}
    private static JLabel label(String s,int size,Color c,boolean bold){
        JLabel l=new JLabel(s);l.setForeground(c);
        l.setFont(l.getFont().deriveFont(bold?Font.BOLD:Font.PLAIN,(float)size));return l;
    }
    private static JButton button(String s,boolean primary){
        JButton b=new JButton(s);b.setFont(b.getFont().deriveFont(Font.BOLD,13f));
        b.setBackground(primary?GREEN:Color.WHITE);b.setForeground(primary?Color.WHITE:INK);
        b.setMargin(new Insets(9,15,9,15));return b;
    }
    private static JPanel panel(LayoutManager lm){JPanel p=new JPanel(lm);p.setOpaque(false);return p;}
    private static JPanel card(LayoutManager lm){JPanel p=new JPanel(lm);p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(13,15,13,15)));return p;}
    private static JTextArea area(){JTextArea a=new JTextArea();a.setEditable(false);a.setLineWrap(true);a.setWrapStyleWord(true);
        a.setForeground(INK);a.setBackground(Color.WHITE);a.setFont(a.getFont().deriveFont(13f));
        a.setBorder(new EmptyBorder(8,8,8,8));return a;}
    private static JScrollPane scroll(Component c){JScrollPane s=new JScrollPane(c);s.setBorder(new LineBorder(LINE));if(c instanceof JTable t)s.setColumnHeaderView(t.getTableHeader());return s;}
    private static DefaultTableModel tableModel(String[] cols,Class<?>[] classes){
        return new DefaultTableModel(cols,0){
            public boolean isCellEditable(int r,int c){return false;}
            public Class<?> getColumnClass(int c){return classes[c];}
        };
    }
    private static String num(Number n){return n==null?"—":NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(n);}
    private static JTable table(DefaultTableModel model){
        JTable t=new JTable(model);t.setFillsViewportHeight(true);t.setRowHeight(37);t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.setShowVerticalLines(false);t.setShowHorizontalLines(true);
        t.setGridColor(new Color(0xE6EFEB));t.setForeground(INK);t.setSelectionBackground(MINT);t.setSelectionForeground(INK);
        t.getTableHeader().setBackground(new Color(0xE9F3EE));t.getTableHeader().setForeground(INK);
        t.getTableHeader().setFont(t.getFont().deriveFont(Font.BOLD,12f));t.getTableHeader().setReorderingAllowed(false);
        t.setDefaultRenderer(Number.class,new DefaultTableCellRenderer(){
            protected void setValue(Object v){setHorizontalAlignment(RIGHT);setText(v instanceof Number n?num(n):"—");}
            public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                setBackground(selected?MINT:Color.WHITE);setForeground(INK);return this;
            }
        });
        t.setDefaultRenderer(Long.class,t.getDefaultRenderer(Number.class));
        t.setDefaultRenderer(java.time.LocalDate.class,new DefaultTableCellRenderer(){
            protected void setValue(Object v){setText(v instanceof java.time.LocalDate d?d.format(DateTimeFormatter.ofPattern("dd/MM/uuuu")):"—");}
            public Component getTableCellRendererComponent(JTable t,Object val,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,val,selected,focus,row,col);setBackground(selected?MINT:Color.WHITE);setForeground(INK);return this;
            }
        });
        t.setDefaultRenderer(String.class,new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable tab,Object val,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(tab,val,selected,focus,row,col);
                setBackground(selected?MINT:Color.WHITE);setForeground(INK);if("Nguy cơ".equals(tab.getColumnName(col))&&
                    ("Đã hết hạn".equals(val)||"Cao".equals(val)||"Hết hạn hôm nay".equals(val)))setForeground(new Color(0xA84637));
                return this;
            }
        });
        return t;
    }
    private JPanel top(){
        JPanel wrap=panel(new BorderLayout(0,12)), heading=panel(new BorderLayout());
        heading.add(label("Phân tích thông minh",21,INK,true));JPanel controls=panel(new FlowLayout(FlowLayout.RIGHT,8,2));
        controls.add(label("Kỳ (ngày)",12,MUTED,false));controls.add(ky);controls.add(demo);controls.add(refresh);
        heading.add(controls,BorderLayout.EAST);wrap.add(heading,BorderLayout.NORTH);
        JPanel grid=summaryCards;
        String[] titles={"Sản phẩm cần nhập thêm","Lô hết hạn / nguy cơ","Sản phẩm đủ dữ liệu"};
        String[] captions={"Theo dự báo và tồn kho","Theo tốc độ bán và hạn dùng","≥ 21 ngày, ≥ 3 ngày có bán"};
        for(int i=0;i<3;i++){JPanel c=card(new BorderLayout(0,1));c.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(8,14,8,14)));c.setPreferredSize(new Dimension(0,94));c.add(label(titles[i],12,INK,true),BorderLayout.NORTH);
            c.add(cards[i]);c.add(label(captions[i],11,MUTED,false),BorderLayout.SOUTH);grid.add(c);}
        wrap.add(grid);return wrap;
    }
    private static void widths(JTable t,int... sizes){
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for(int i=0;i<sizes.length;i++)t.getColumnModel().getColumn(i).setPreferredWidth(sizes[i]);
    }
    private static JPanel adaptive(JPanel parent,JPanel child,int height){
        JPanel p=new JPanel(new BorderLayout()){
            public Dimension getPreferredSize(){return new Dimension(0,parent.getHeight()>0&&parent.getHeight()<365?90:height);}
        };
        p.setOpaque(false);p.add(child);return p;
    }
    private JPanel forecastPage(){
        JPanel p=panel(new BorderLayout(0,10));p.setBorder(new EmptyBorder(12,0,0,0));
        JPanel c=card(new BorderLayout(0,8));
        c.add(label("Danh sách dự báo nhu cầu và đề xuất nhập hàng",17,INK,true),BorderLayout.NORTH);
        c.add(scroll(duBao));p.add(c);
        widths(duBao,90,190,75,100,120,125,93,180);
        JPanel detail=card(new BorderLayout(12,0));detail.setPreferredSize(new Dimension(0,148));
        JPanel left=panel(new BorderLayout(0,4));left.add(label("Giải thích dự báo",14,INK,true),BorderLayout.NORTH);
        left.add(scroll(moTa));detail.add(left);
        chart.setPreferredSize(new Dimension(325,120));detail.add(chart,BorderLayout.EAST);
        p.add(adaptive(p,detail,168),BorderLayout.SOUTH);
        moTa.setText("Chọn một thực phẩm trong bảng để xem phương pháp, sai số và dự báo theo ngày.");
        return p;
    }
    private JPanel riskPage(){
        JPanel p=panel(new BorderLayout(0,10));p.setBorder(new EmptyBorder(12,0,0,0));
        JPanel c=card(new BorderLayout(0,8));c.add(label("Lô hàng có hạn sử dụng trong 30 ngày",17,INK,true),BorderLayout.NORTH);
        c.add(scroll(ruiRo));p.add(c);
        widths(ruiRo,90,185,80,125,100,115,125,155);
        JPanel d=card(new BorderLayout(0,7));d.setPreferredSize(new Dimension(0,126));
        d.add(label("Đề xuất xử lý",14,INK,true),BorderLayout.NORTH);d.add(scroll(hanMoTa));p.add(adaptive(p,d,148),BorderLayout.SOUTH);
        hanMoTa.setText("Chọn một lô để xem đề xuất. Không tự động giảm giá hoặc hủy hàng.");
        return p;
    }
    private String greeting(){
        if(!admin)return "Chào bạn! Tôi có thể hỗ trợ tra cứu giá bán, tồn kho, hạn sử dụng, điểm thành viên theo mã khách hàng và khuyến mãi.\nKhông có quyền xem doanh thu, giá vốn hoặc lợi nhuận.\n\nChọn một câu hỏi gợi ý hoặc nhập câu hỏi bên dưới.";
        return "Chào bạn! Tôi có thể hỗ trợ dự báo nhập hàng, phân tích hạn sử dụng, tra cứu doanh thu, lợi nhuận gộp, hóa đơn, sản phẩm bán chạy, tồn kho, khách hàng, điểm thành viên và khuyến mãi.\n\nChọn một câu hỏi gợi ý hoặc nhập câu hỏi bên dưới.";
    }
    private JPanel assistantPage(){
        chatPage.setOpaque(false);chatPage.setBorder(new EmptyBorder(8,0,0,0));
        JPanel h=card(new BorderLayout(0,8));
        h.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(12,16,10,16)));
        JPanel title=panel(new BorderLayout(10,0));
        JPanel heading=panel(new BorderLayout(0,3));
        heading.add(label(admin?"Trợ lý kinh doanh":"Trợ lý nghiệp vụ",19,INK,true),BorderLayout.NORTH);
        heading.add(label("Hỏi đáp dữ liệu FreshMart · Nhớ sản phẩm và kỳ tra cứu trong cuộc trò chuyện",12,MUTED,false));
        title.add(heading);
        JPanel actions=panel(new FlowLayout(FlowLayout.RIGHT,8,0));
        clear.setText("Cuộc trò chuyện mới");
        clear.setMargin(new Insets(7,12,7,12));
        actions.add(clear);
        title.add(actions,BorderLayout.EAST);h.add(title,BorderLayout.NORTH);
        JPanel mode=panel(new BorderLayout(12,0));
        api.setText("Sử dụng mô hình AI qua API");
        api.setForeground(INK);api.setOpaque(false);
        if(admin)mode.add(api,BorderLayout.WEST);
        mode.add(apiStatus,BorderLayout.CENTER);
        h.add(mode);
        chatPage.add(h,BorderLayout.NORTH);

        chatScroll.setBorder(new LineBorder(LINE));
        chatScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        chatScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        chatScroll.getViewport().setBackground(ChatHistory.SURFACE);
        chatScroll.getVerticalScrollBar().setUnitIncrement(24);
        chatScroll.getViewport().addComponentListener(new ComponentAdapter(){
            @Override public void componentResized(ComponentEvent e){history.revalidate();history.repaint();}
        });
        chatPage.add(chatScroll,BorderLayout.CENTER);
        resetChat(greeting());

        JPanel f=card(new BorderLayout(0,9));
        f.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(10,14,10,14)));
        JPanel suggested=panel(new BorderLayout(0,6));
        JPanel suggestionsHeader=panel(new BorderLayout(8,0));
        suggestionsHeader.add(label("Câu hỏi gợi ý",12,INK,true),BorderLayout.WEST);
        toggleChoices.setMargin(new Insets(4,10,4,10));
        suggestionsHeader.add(toggleChoices,BorderLayout.EAST);
        suggested.add(suggestionsHeader,BorderLayout.NORTH);
        for(String q:admin?TroLyAIService.CAU_HOI:HoiDapKhoService.CAU_HOI_NV){
            var b=button(q,false);b.setMargin(new Insets(6,10,6,10));b.setFont(b.getFont().deriveFont(12f));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setToolTipText("Gửi: "+q);
            b.addActionListener(e->{if(send.isEnabled()){question.setText(q);ask();}});
            choices.add(b);suggestionButtons.add(b);
        }
        suggested.add(choices,BorderLayout.CENTER);
        f.add(suggested,BorderLayout.NORTH);
        JPanel input=panel(new BorderLayout(8,0));
        question.putClientProperty("JTextField.placeholderText","Nhập câu hỏi về cửa hàng...");
        question.getAccessibleContext().setAccessibleName("Câu hỏi cho trợ lý AI");
        question.setFont(question.getFont().deriveFont(14f));
        question.setPreferredSize(new Dimension(100,43));
        send.setText("Gửi câu hỏi");
        send.setPreferredSize(new Dimension(145,43));
        input.add(question);input.add(send,BorderLayout.EAST);
        JPanel tail=panel(new BorderLayout(0,6));tail.add(input,BorderLayout.NORTH);
        JPanel end=panel(new BorderLayout(8,0));
        end.add(label(admin?"Ngữ cảnh chỉ lưu trong phiên. Dữ liệu khách hàng và điểm được xử lý nội bộ.":"Chỉ đọc dữ liệu nghiệp vụ theo quyền nhân viên.",11,MUTED,false));
        end.add(charCount,BorderLayout.EAST);
        tail.add(end);f.add(tail);chatPage.add(f,BorderLayout.SOUTH);
        return chatPage;
    }
    private void hienGoiY(boolean visible){
        choices.setVisible(visible);
        toggleChoices.setText(visible?"Ẩn gợi ý":"Hiện gợi ý");
        chatPage.revalidate();chatPage.repaint();
    }
    private void updateCount(){
        int size=question.getText().length();
        charCount.setText(size+" / 500");charCount.setForeground(size>500?new Color(0xA84637):MUTED);
    }
    private void stopThinking(){
        if(thinkingTimer!=null){thinkingTimer.stop();thinkingTimer=null;}
    }
    private void resetChat(String text){
        stopThinking();nguCanh=NguCanhHoiThoaiAI.NguCanh.rong();history.reset(text);scrollToNewest();
    }
    private void scrollToNewest(){
        history.revalidate();history.repaint();
        // Tin mới được thêm cuối danh sách. Đợi layout cập nhật chiều cao
        // (kể cả khi câu trả lời chuyển từ "Đang phân tích" sang nhiều dòng).
        SwingUtilities.invokeLater(()->{
            JViewport viewport=chatScroll.getViewport();
            if(viewport.getExtentSize().height<=0)return;
            chatScroll.validate();
            chatScroll.doLayout();
            viewport.doLayout();
            history.doLayout();
            int bottom=Math.max(0,history.getHeight()-viewport.getExtentSize().height);
            viewport.setViewPosition(new Point(0,bottom));
        });
    }
    private void showApiStatus(){
        apiStatus.setForeground(MUTED);
        if(!admin){api.setSelected(false);api.setEnabled(false);apiStatus.setText("● Nội bộ  ·  Không gửi dữ liệu ra ngoài");return;}
        if(dataMau){api.setSelected(false);api.setEnabled(false);apiStatus.setForeground(new Color(0x99601F));apiStatus.setText("● Mô phỏng  ·  Không sử dụng API");return;}
        try{boolean yes=CauHinhAIService.hienTai(session)!=null;if(!yes)api.setSelected(false);
            api.setEnabled(yes&&!asking&&!busy);
            apiStatus.setForeground(yes?GREEN:MUTED);
            apiStatus.setText(api.isSelected()?"● API đã bật  ·  Gửi dữ liệu tổng hợp sau xác nhận":
                yes?"● Nội bộ  ·  API đã cấu hình":"● Nội bộ  ·  Chưa cấu hình API");
        }catch(RuntimeException ex){api.setSelected(false);api.setEnabled(false);apiStatus.setText("Cấu hình API chưa hợp lệ; vẫn dùng được nội bộ.");}
    }
    private boolean active(){return util.Session.active(session)&&util.PhanQuyen.mo("Trợ lý AI")&&admin==util.PhanQuyen.quanLy();}
    private void capNhatNut(){refresh.setEnabled(admin&&!busy&&!asking);demo.setEnabled(admin&&!busy&&!asking);ky.setEnabled(admin&&!busy&&!asking);
        boolean ready=(!admin||data!=null)&&!busy&&!asking;
        question.setEnabled(ready);send.setEnabled(ready);clear.setEnabled(!asking);
        for(var b:suggestionButtons)b.setEnabled(ready);
        toggleChoices.setEnabled(!asking);showApiStatus();}
    private void tai(){
        if(!admin||busy||asking||!active())return;
        opened=true;busy=true;dataMau=false;data=null;resetChat(greeting());hienGoiY(true);duBaoModel.setRowCount(0);ruiRoModel.setRowCount(0);
        for(var x:cards)x.setText("—");moTa.setText("Đang phân tích dữ liệu...");hanMoTa.setText("");
        chart.pick(null);capNhatNut();trangThai.setText("Đang tải dữ liệu và chạy mô hình...");
        int period=(Integer)ky.getSelectedItem();
        new SwingWorker<KetQua,Void>(){
            protected KetQua doInBackground()throws Exception{return service.tai(period);}
            protected void done(){
                busy=false;if(!active())return;
                try{hienThi(get());}catch(Exception e){data=null;moTa.setText("Không tải được dữ liệu. Hãy kiểm tra kết nối SQL Server và thử lại.");
                    hanMoTa.setText(moTa.getText());trangThai.setText("Không tải được dữ liệu. Không sử dụng dự báo cũ.");
                    resetChat("Không tải được dữ liệu thật. Hãy kiểm tra kết nối SQL Server rồi chọn Làm mới dữ liệu.\nBạn có thể chọn Dữ liệu mẫu để thử chức năng dự báo và hỏi đáp mô phỏng.");}
                capNhatNut();
            }
        }.execute();
    }
    void xemMau(){
        if(!admin||busy||asking||!active())return;
        opened=true;dataMau=true;resetChat("DỮ LIỆU MÔ PHỎNG — không phải số liệu thật.\n\n"+greeting());hienGoiY(true);
        hienThi(DuBaoAIService.tinh(DuBaoAIService.duLieuMau(java.time.LocalDate.now()),(Integer)ky.getSelectedItem()));
    }
    void hienThi(KetQua k){
        if(!admin||!active())return;
        data=k;duBaoModel.setRowCount(0);ruiRoModel.setRowCount(0);
        for(DuBao x:k.duBao())duBaoModel.addRow(new Object[]{String.format("SP%03d",x.id()),x.ten(),x.dv(),x.ton(),x.nhuCau(),x.nhap(),x.mae(),x.moHinh()});
        for(RuiRo x:k.ruiRo())ruiRoModel.addRow(new Object[]{String.format("LO%03d",x.id()),x.ten(),x.dv(),x.hetHan(),x.conNgay(),x.ton(),x.tonDuKien(),x.muc()});
        cards[0].setText(""+k.duBao().stream().filter(x->x.nhap()!=null&&x.nhap()>0).count());
        cards[1].setText(""+k.ruiRo().stream().filter(x->!x.muc().equals("Thấp")&&!x.muc().equals("Thiếu dữ liệu")).count());
        cards[2].setText(k.duBao().stream().filter(DuBao::duDuLieu).count()+" / "+k.duBao().size());
        if(duBao.getRowCount()>0)duBao.setRowSelectionInterval(0,0);else forecastDetail();
        if(ruiRo.getRowCount()>0)ruiRo.setRowSelectionInterval(0,0);else riskDetail();
        trangThai.setText((dataMau?"MÔ PHỎNG — không dùng để quyết định nhập hàng thật • ":"Dự báo đến ")+k.ngay().format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))+
            " • Dự báo dùng tối đa 90 ngày hoàn tất • Hỏi đáp kinh doanh tra cứu theo kỳ");
        capNhatNut();
    }
    private void forecastDetail(){
        DuBao x=null;if(data!=null&&duBao.getSelectedRow()>=0)x=data.duBao().get(duBao.convertRowIndexToModel(duBao.getSelectedRow()));
        chart.pick(x);
        if(x==null){moTa.setText("Không có sản phẩm để phân tích.");return;}
        if(!x.duDuLieu()){moTa.setText(x.ten()+" — Chưa đủ dữ liệu. Có "+x.soNgay()+" ngày lịch sử, "+x.ngayCoBan()+" ngày có bán. Không đưa ra số lượng nhập tự động.");return;}
        moTa.setText(x.ten()+" • "+x.dv()+"\nMô hình: "+x.moHinh()+" | "+x.soNgay()+" ngày lịch sử | MAE kiểm định: "+num(x.mae())+
            "\nDự báo "+data.ky()+" ngày: "+num(x.nhuCau())+" "+x.dv()+" • Đề xuất nhập: "+num(x.nhap())+" "+x.dv()+
            "\nTính nhu cầu thiếu khi bán theo FEFO và tồn tối thiểu cuối kỳ. Ngày hết hàng có thể làm dự báo thấp hơn nhu cầu thật. Kiểm tra quy cách đóng gói trước khi nhập.");
        moTa.setCaretPosition(0);
    }
    private void riskDetail(){
        if(data==null||ruiRo.getSelectedRow()<0){hanMoTa.setText("Không có lô trong danh sách phân tích.");return;}
        RuiRo x=data.ruiRo().get(ruiRo.convertRowIndexToModel(ruiRo.getSelectedRow()));
        hanMoTa.setText(x.ten()+" • LO"+x.id()+" • "+x.muc()+"\nTồn hiện tại: "+num(x.ton())+" "+x.dv()+
            " | Tồn dự kiến tại hạn dùng: "+num(x.tonDuKien())+" "+x.dv()+"\n"+x.deXuat()+
            "\nKết quả dựa trên tốc độ bán dự kiến và thứ tự FEFO; quản lý phải kiểm tra thực phẩm thực tế.");
        hanMoTa.setCaretPosition(0);
    }
    private void ask(){
        if((admin&&data==null)||busy||asking||!active())return;
        String q=question.getText().strip();
        if(q.isEmpty()||question.getText().length()>500){charCount.setText("Nhập từ 1 đến 500 ký tự");charCount.setForeground(new Color(0xA84637));question.requestFocusInWindow();return;}
        final var previous=nguCanh;
        final var prepared=NguCanhHoiThoaiAI.chuanBi(q,admin?data:null,previous);
        boolean remote=admin&&!dataMau&&api.isSelected()&&!prepared.chiNoiBo()
            &&prepared.canLamRo()==null&&!NguCanhHoiThoaiAI.chiNoiBo(q)
            &&!NguCanhHoiThoaiAI.chiNoiBo(prepared.cauHoi());
        if(remote&&JOptionPane.showConfirmDialog(this,
            "Gửi câu hỏi đã xác định và dữ liệu kinh doanh tổng hợp đến API đã cấu hình?\n"
            +(prepared.daNoiTiep()?"Câu hỏi được hiểu: "+prepared.cauHoi()+"\n":"")
            +"Không gửi toàn bộ lịch sử hội thoại. Không nhập thông tin cá nhân hoặc mật khẩu.",
            "Xác nhận gửi API",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        question.setText("");asking=true;hienGoiY(false);capNhatNut();
        KetQua snapshot=data;boolean mau=dataMau;
        String mode=mau?"Mô phỏng":remote?"API":"Nội bộ";
        ChatBubble answer=history.begin(q,mode);
        scrollToNewest();
        final int[] step={0};
        stopThinking();
        thinkingTimer=new javax.swing.Timer(450,e->{
            if(!active()||!asking){stopThinking();return;}
            answer.text("Đang phân tích"+".".repeat(1+step[0]++%3));
            history.repaint();
        });
        thinkingTimer.start();
        new SwingWorker<TroLyAIService.TraLoi,Void>(){
            protected TroLyAIService.TraLoi doInBackground()throws Exception{
                return troLy.hoiTiep(q,snapshot,remote,session,mau,previous);
            }
            protected void done(){
                stopThinking();asking=false;if(!active()){nguCanh=NguCanhHoiThoaiAI.NguCanh.rong();return;}
                try{
                    var result=get();nguCanh=result.nguCanh();
                    answer.finish(result.noiDung(),false,result.cheDo());
                }
                catch(Exception e){nguCanh=NguCanhHoiThoaiAI.NguCanh.rong();Throwable x=e instanceof ExecutionException?e.getCause():e;String msg=x instanceof IllegalArgumentException||x instanceof java.io.IOException?x.getMessage():"Không thực hiện được câu hỏi. Hãy thử lại.";
                    answer.finish("Không thể trả lời: "+msg,true);}
                scrollToNewest();capNhatNut();question.requestFocusInWindow();
            }
        }.execute();
    }

    // Hội thoại dạng bong bóng, văn bản thuần (không thực thi HTML từ API).
    private static final class ChatHistory extends JPanel implements Scrollable{
        static final Color SURFACE=new Color(0xF4F8F6);
        private static final int PAD=18,GAP=11;
        private boolean welcome=true;
        ChatHistory(){setLayout(null);setBackground(SURFACE);setOpaque(true);}
        void reset(String text){
            removeAll();welcome=true;
            ChatBubble intro=new ChatBubble(false,"Hướng dẫn",text,false);
            add(intro);revalidate();repaint();
        }
        ChatBubble begin(String q,String mode){
            if(welcome){removeAll();welcome=false;}
            ChatBubble user=new ChatBubble(true,"",q,false);
            ChatBubble answer=new ChatBubble(false,mode,"Đang phân tích...",false);
            add(user);add(answer);revalidate();repaint();
            return answer;
        }
        private int viewportWidth(){
            if(getParent() instanceof JViewport v&&v.getExtentSize().width>0)return v.getExtentSize().width;
            return getWidth()>0?getWidth():950;
        }
        // Giới hạn bề rộng để văn bản dễ đọc; màn hình nhỏ thì dùng hết phần còn lại.
        private int bubbleWidth(ChatBubble b,int width){
            int available=Math.max(1,width-2*PAD);
            int optimal=b.user?Math.min(Math.min(620,Math.max(250,(int)(available*.64))),b.naturalWidth()):
                Math.min(920,Math.max(460,(int)(available*.86)));
            return Math.min(available,optimal);
        }
        public Dimension getPreferredSize(){
            int w=viewportWidth(),h=PAD;
            for(Component c:getComponents()){
                ChatBubble b=(ChatBubble)c;h+=b.heightFor(bubbleWidth(b,w))+GAP;
                if(!b.user)h+=8;
            }
            return new Dimension(w,Math.max(1,h+PAD-GAP));
        }
        public void doLayout(){
            int w=getWidth(),y=PAD;
            for(Component c:getComponents()){
                ChatBubble b=(ChatBubble)c;int bw=bubbleWidth(b,w),bh=b.heightFor(bw);
                b.setBounds(b.user?Math.max(PAD,w-PAD-bw):PAD,y,bw,bh);
                b.doLayout();y+=bh+GAP+(b.user?0:8);
            }
        }
        public Dimension getPreferredScrollableViewportSize(){return new Dimension(950,400);}
        public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction){return 24;}
        public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction){return Math.max(24,r.height-24);}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private static final class ChatBubble extends JPanel{
        private static final Color ERROR_BG=new Color(0xFFF2F0),ERROR_INK=new Color(0xA84637);
        final boolean user;
        private boolean error;
        private final String mode;
        private final String time=LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        final JTextArea body=area();
        final JLabel who;
        final JButton copy=button("Sao chép",false);
        private final JPanel meta=panel(new BorderLayout(6,0));
        ChatBubble(boolean user,String mode,String text,boolean copyable){
            super(new BorderLayout(0,7));this.user=user;this.mode=mode;
            setOpaque(false);setBorder(new EmptyBorder(12,16,12,16));
            who=label(user?"Bạn  ·  "+time:"FreshMart AI  ·  "+mode,13,GREEN,true);
            meta.add(who,BorderLayout.WEST);
            if(!user){
                copy.setMargin(new Insets(3,7,3,7));
                copy.setPreferredSize(new Dimension(108,27));
                copy.setFont(copy.getFont().deriveFont(Font.PLAIN,12f));
                copy.setToolTipText("Sao chép nội dung câu trả lời");
                copy.setVisible(copyable);copy.addActionListener(e->copyAnswer());
                meta.add(copy,BorderLayout.EAST);
            }
            add(meta,BorderLayout.NORTH);
            body.setOpaque(false);body.setBorder(null);body.setFont(body.getFont().deriveFont(14f));
            body.setForeground(INK);body.setSelectionColor(new Color(0xADDCC3));body.setSelectedTextColor(INK);
            body.setText(text);body.setCaretPosition(0);add(body,BorderLayout.CENTER);
        }
        void text(String text){body.setText(text);body.setCaretPosition(0);}
        void finish(String answer,boolean failed){finish(answer,failed,mode);}
        void finish(String answer,boolean failed,String actualMode){
            error=failed;text(answer);who.setText(failed?"FreshMart AI  ·  Lỗi": "FreshMart AI  ·  "+actualMode);
            who.setForeground(failed?ERROR_INK:GREEN);copy.setVisible(!failed);
            revalidate();repaint();
        }
        int naturalWidth(){
            FontMetrics fm=body.getFontMetrics(body.getFont());int width=0;
            for(String line:body.getText().split("\n",-1))width=Math.max(width,fm.stringWidth(line));
            return Math.max(220,width+getInsets().left+getInsets().right+8);
        }
        int heightFor(int width){
            Insets in=getInsets();int content=Math.max(1,width-in.left-in.right);
            // Tính chiều cao văn bản theo bề rộng, không đặt kích thước component giả.
            javax.swing.text.View root=body.getUI().getRootView(body);
            root.setSize(content,1000000);
            int textHeight=Math.max(body.getFontMetrics(body.getFont()).getHeight(),(int)Math.ceil(root.getPreferredSpan(javax.swing.text.View.Y_AXIS)));
            return in.top+in.bottom+Math.max(27,meta.getPreferredSize().height)+7+textHeight;
        }
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(error?ERROR_BG:user?MINT:Color.WHITE);g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);
            g.setColor(error?new Color(0xEAC6C1):user?new Color(0xBCE3C9):LINE);g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);
            g.dispose();
        }
        private void copyAnswer(){
            if(!copy.isVisible()||error)return;
            try{
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(body.getText()),null);
                copy.setText("Đã sao chép");
            }catch(RuntimeException ex){copy.setText("Thử lại");}
            javax.swing.Timer t=new javax.swing.Timer(1600,e->copy.setText("Sao chép"));t.setRepeats(false);t.start();
        }
    }
    private static final class ForecastChart extends JPanel{
        private DuBao x;
        ForecastChart(){setBackground(Color.WHITE);}
        void pick(DuBao d){x=d;repaint();}
        protected void paintComponent(Graphics gg){
            super.paintComponent(gg);Graphics2D g=(Graphics2D)gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(INK);g.setFont(getFont().deriveFont(Font.BOLD,13f));g.drawString("Dự báo theo ngày",8,16);
            if(x==null||!x.duDuLieu()){g.setColor(MUTED);g.drawString("Chưa có dự báo",8,44);g.dispose();return;}
            if(getHeight()<90||getWidth()<180){g.setColor(MUTED);g.setFont(getFont().deriveFont(11f));g.drawString("Phóng to để xem biểu đồ",8,36);g.dispose();return;}
            int w=getWidth()-55,h=getHeight()-60,ox=37,oy=getHeight()-26;
            double max=Math.max(1,x.tungNgay().stream().mapToDouble(Double::doubleValue).max().orElse(0));
            g.setFont(getFont().deriveFont(10f));
            for(int j=0;j<=3;j++){int y=oy-j*h/3;g.setColor(LINE);g.drawLine(ox,y,ox+w,y);g.setColor(MUTED);g.drawString(num(max*j/3),3,y+4);}
            double step=(double)w/x.tungNgay().size();g.setColor(GREEN);
            for(int i=0;i<x.tungNgay().size();i++){int bar=(int)Math.round(h*x.tungNgay().get(i)/max);
                int bx=ox+(int)(step*i)+2;g.fillRoundRect(bx,oy-bar,Math.max(2,(int)step-4),bar,4,4);
                if(i==0||i==x.tungNgay().size()-1||x.tungNgay().size()==7){g.setColor(MUTED);g.drawString("+"+(i+1),bx,oy+14);g.setColor(GREEN);}
            }g.dispose();
        }
    }
}
