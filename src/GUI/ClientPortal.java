package GUI;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.math.BigDecimal;

final class ClientPortal {
    private ClientPortal(){}
    static JPanel wrap(String title,ProfessionalTools.DataPanel d){JPanel p=ProfessionalTools.panel(title);p.add(d,BorderLayout.CENTER);return p;}
    static String selected(ProfessionalTools.DataPanel d){int i=d.table.getSelectedRow();return i<0?null:String.valueOf(d.table.getValueAt(i,0));}
    static void listen(JTextField f,Runnable r){f.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){r.run();}public void removeUpdate(DocumentEvent e){r.run();}public void changedUpdate(DocumentEvent e){r.run();}});}
    static JPanel explore(String email,java.util.function.Consumer<String> reserve){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"ID","Brand","Model","Daily LKR","Fuel","Transmission","Seats","Saved"},()->ProfessionalTools.rows("SELECT c.ID,c.Brand,c.Model,c.PricePerDay,v.fuel,v.transmission,v.seats,CASE WHEN f.car_id IS NULL THEN 'No' ELSE 'Yes' END FROM cars c LEFT JOIN luxe_vehicle_details v ON v.car_id=c.ID LEFT JOIN luxe_favourites f ON f.car_id=c.ID AND f.email=? ORDER BY c.Brand,c.Model",email));
        JPanel p=wrap("Explore the fleet",d);
        JTextField search=new JTextField(10),max=new JTextField(7),seats=new JTextField(3);
        JComboBox<String> fuel=new JComboBox<>(new String[]{"Any fuel","Petrol","Diesel","Hybrid","Electric"});
        JComboBox<String> gear=new JComboBox<>(new String[]{"Any transmission","Automatic","Manual"});
        JCheckBox saved=new JCheckBox("Saved only");
        JPanel filters=new JPanel(new GridLayout(2,1,0,4));JPanel a=new JPanel(new FlowLayout(FlowLayout.LEFT)),b=new JPanel(new FlowLayout(FlowLayout.LEFT));
        a.add(new JLabel("Search"));a.add(search);a.add(new JLabel("Max Rs/day"));a.add(max);a.add(new JLabel("Min seats"));a.add(seats);
        b.add(fuel);b.add(gear);b.add(saved);JButton toggle=ProfessionalTools.button("Save / remove");b.add(toggle);JButton choose=ProfessionalTools.button("Reserve selected");b.add(choose);DashboardMotion.button(choose,LuxeTheme.BLUE,false);choose.addActionListener(e->{String id=selected(d);if(id!=null)reserve.accept(id);});filters.add(a);filters.add(b);
        JPanel top=new JPanel(new BorderLayout());d.remove(d.actions);top.add(d.actions,BorderLayout.NORTH);top.add(filters,BorderLayout.SOUTH);d.add(top,BorderLayout.NORTH);
        Runnable filter=()->{ @SuppressWarnings("unchecked") TableRowSorter<DefaultTableModel> sorter=(TableRowSorter<DefaultTableModel>)d.table.getRowSorter();sorter.setRowFilter(new RowFilter<DefaultTableModel,Integer>(){public boolean include(Entry<? extends DefaultTableModel,? extends Integer> e){try{
            String q=search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            if(!(e.getStringValue(0)+" "+e.getStringValue(1)+" "+e.getStringValue(2)).toLowerCase(java.util.Locale.ROOT).contains(q))return false;
            if(!max.getText().isBlank()&&new BigDecimal(e.getStringValue(3)).compareTo(new BigDecimal(max.getText().trim()))>0)return false;
            if(!seats.getText().isBlank()&&Integer.parseInt(e.getStringValue(6))<Integer.parseInt(seats.getText().trim()))return false;
            if(fuel.getSelectedIndex()>0&&!e.getStringValue(4).equalsIgnoreCase(fuel.getSelectedItem().toString()))return false;
            if(gear.getSelectedIndex()>0&&!e.getStringValue(5).equalsIgnoreCase(gear.getSelectedItem().toString()))return false;
            return !saved.isSelected()||"Yes".equals(e.getStringValue(7));}catch(Exception ex){return false;}}});};
        listen(search,filter);listen(max,filter);listen(seats,filter);fuel.addActionListener(e->filter.run());gear.addActionListener(e->filter.run());saved.addActionListener(e->filter.run());d.model.addTableModelListener(e->SwingUtilities.invokeLater(filter));
        // Alternate card view shares the same filter and selection model.
        JPanel cards=new JPanel(new GridLayout(0,3,10,10));
        JScrollPane cardScroll=new JScrollPane(cards);
        JPanel views=new JPanel(new CardLayout());
        Component tableView=((BorderLayout)d.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        d.remove(tableView);views.add(tableView,"list");views.add(cardScroll,"cards");d.add(views,BorderLayout.CENTER);
        JComboBox<String> mode=new JComboBox<>(new String[]{"List view","Card view"});d.actions.add(mode);
        Runnable rebuild=()->{cards.removeAll();for(int i=0;i<d.table.getRowCount();i++){
            final String id=String.valueOf(d.table.getValueAt(i,0));
            String brand=String.valueOf(d.table.getValueAt(i,1)),model=String.valueOf(d.table.getValueAt(i,2));
            JButton card=new JButton("<html><center>"+escape(brand)+" "+escape(model)+"<br>Rs. "+escape(String.valueOf(d.table.getValueAt(i,3)))+" / day</center></html>",VehicleThumbnails.get(brand,model));
            card.setVerticalTextPosition(SwingConstants.BOTTOM);card.setHorizontalTextPosition(SwingConstants.CENTER);card.setPreferredSize(new Dimension(180,112));
            DashboardMotion.button(card,LuxeTheme.PANEL,false);
            card.addActionListener(e->{for(int row=0;row<d.table.getRowCount();row++)if(id.equals(String.valueOf(d.table.getValueAt(row,0)))){d.table.setRowSelectionInterval(row,row);break;}});
            cards.add(card);
        }cards.revalidate();cards.repaint();ThemeMode.apply(cards);};
        d.table.getRowSorter().addRowSorterListener(e->{if(mode.getSelectedIndex()==1)SwingUtilities.invokeLater(rebuild);});
        mode.addActionListener(e->{if(mode.getSelectedIndex()==1)rebuild.run();((CardLayout)views.getLayout()).show(views,mode.getSelectedIndex()==1?"cards":"list");});
        JLabel preview=new JLabel("Select a vehicle to preview",SwingConstants.CENTER);preview.setPreferredSize(new Dimension(0,90));preview.setFont(LuxeFonts.font("Dialog", Font.BOLD, 16));preview.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));d.add(preview,BorderLayout.SOUTH);
        d.table.getSelectionModel().addListSelectionListener(e->{int r=d.table.getSelectedRow();if(r<0){preview.setIcon(null);preview.setText("Select a vehicle to preview");return;}preview.setIcon(VehicleThumbnails.get(String.valueOf(d.table.getValueAt(r,1)),String.valueOf(d.table.getValueAt(r,2))));preview.setText(d.table.getValueAt(r,1)+" "+d.table.getValueAt(r,2)+"  |  Rs. "+d.table.getValueAt(r,3)+" / day");});
        toggle.addActionListener(e->{String id=selected(d);if(id==null)return;boolean was="Yes".equals(d.table.getValueAt(d.table.getSelectedRow(),7));ProfessionalTools.task(p,toggle,()->{if(was)ProfessionalTools.write("DELETE FROM luxe_favourites WHERE email=? AND car_id=?",email,id);else ProfessionalTools.write("INSERT IGNORE INTO luxe_favourites(email,car_id) SELECT ?,ID FROM cars WHERE ID=?",email,id);return true;},ok->d.reload());});return p;
    }
    static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
    static JPanel journey(String email){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Booking","Vehicle","Pickup","Return","Status","Reminder"},()->ProfessionalTools.rows("SELECT BookingID,CarID,StartDate,EndDate,Status,CASE WHEN Status IN ('Approved','Active') AND EndDate<CURRENT_DATE THEN 'Return overdue' WHEN Status IN ('Approved','Active') AND EndDate<=CURRENT_DATE+INTERVAL 2 DAY THEN 'Return soon' WHEN Status='Approved' AND StartDate<=CURRENT_DATE+INTERVAL 2 DAY THEN 'Pickup soon' WHEN Status='Pending' THEN 'Awaiting approval' ELSE '' END FROM rentals WHERE Username=? ORDER BY StartDate DESC",email));
        JPanel p=wrap("My rental journey",d);JLabel timeline=new JLabel("Select a booking to see its progress",SwingConstants.CENTER);timeline.setFont(LuxeFonts.font("Dialog", Font.BOLD, 16));timeline.setBorder(BorderFactory.createEmptyBorder(16,8,16,8));p.add(timeline,BorderLayout.SOUTH);
        d.table.getSelectionModel().addListSelectionListener(e->{int r=d.table.getSelectedRow();if(r<0){timeline.setText("Select a booking to see its progress");return;}String s=String.valueOf(d.table.getValueAt(r,4));timeline.setText(s.equals("Pending")?"● Requested  →  ○ Approved  →  ○ Completed":s.equals("Approved")||s.equals("Active")?"✓ Requested  →  ● "+s+"  →  ○ Completed":s.equals("Completed")?"✓ Requested  →  ✓ Approved  →  ✓ Completed":"Booking status: "+s);});return p;
    }
    static JPanel reviews(String email,boolean admin){
        String sql=admin?"SELECT booking_id,email,rating,comment,created_at FROM luxe_reviews ORDER BY created_at DESC":"SELECT r.BookingID,r.CarID,v.rating,v.comment FROM rentals r LEFT JOIN luxe_reviews v ON v.booking_id=r.BookingID WHERE r.Username=? AND r.Status='Completed' ORDER BY r.EndDate DESC";
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(admin?new String[]{"Booking","Customer","Rating","Review","Date"}:new String[]{"Booking","Vehicle","Rating","Review"},()->ProfessionalTools.rows(sql,admin?new Object[0]:new Object[]{email}));
        JPanel p=wrap("Verified rental reviews",d);
        if(!admin){JButton add=ProfessionalTools.button("Write review");d.actions.add(add);add.addActionListener(e->{String id=selected(d);if(id==null)return;String[] v=ProfessionalTools.form(p,"Review completed rental","Rating (1-5)","Comment");if(v==null)return;ProfessionalTools.task(p,add,()->{int rating=Integer.parseInt(v[0]);if(rating<1||rating>5||v[1].isBlank()||v[1].length()>500)throw new IllegalArgumentException("Rating 1–5 and comment up to 500 characters required.");ProfessionalTools.write("INSERT INTO luxe_reviews(booking_id,email,rating,comment) SELECT BookingID,Username,?,? FROM rentals WHERE BookingID=? AND Username=? AND Status='Completed' ON DUPLICATE KEY UPDATE rating=VALUES(rating),comment=VALUES(comment)",rating,v[1],id,email);return true;},ok->d.reload());});}return p;
    }
    static JPanel support(String email,boolean admin){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Ticket","Customer","Subject","Message","Status","Reply","Created"},()->ProfessionalTools.rows("SELECT id,email,subject,message,status,reply,created_at FROM luxe_support "+(admin?"":"WHERE email=? ")+"ORDER BY id DESC",admin?new Object[0]:new Object[]{email}));
        JPanel p=wrap(admin?"Customer support inbox":"Help and support",d);JButton action=ProfessionalTools.button(admin?"Reply & resolve":"New request");d.actions.add(action);
        action.addActionListener(e->{String id=selected(d);if(admin&&id==null)return;String[] v=admin?ProfessionalTools.form(p,"Resolve ticket","Reply"):ProfessionalTools.form(p,"New support request","Subject","Message");if(v==null)return;ProfessionalTools.task(p,action,()->{if(admin){if(v[0].isBlank()||v[0].length()>1000)throw new IllegalArgumentException("Reply required (max 1000 characters).");ProfessionalTools.write("UPDATE luxe_support SET reply=?,status='Resolved' WHERE id=?",v[0],Long.parseLong(id));}else{if(v[0].isBlank()||v[0].length()>120||v[1].isBlank()||v[1].length()>1000)throw new IllegalArgumentException("Enter subject and message within length limits.");ProfessionalTools.write("INSERT INTO luxe_support(email,subject,message) VALUES(?,?,?)",email,v[0],v[1]);}return true;},ok->d.reload());});return p;
    }
    static JPanel security(String email){
        JPanel p=ProfessionalTools.panel("Account security");
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Successful sign-in"},()->ProfessionalTools.rows("SELECT created_at FROM luxe_login_history WHERE email=? ORDER BY id DESC LIMIT 30",email));p.add(d,BorderLayout.CENTER);
        JLabel status=new JLabel("Verification: loading…");p.add(status,BorderLayout.SOUTH);
        p.addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0&&p.isShowing())ProfessionalTools.task(p,null,()->ProfessionalTools.rows("SELECT identity_checked,licence_checked FROM luxe_customer_checks WHERE email=?",email),a->status.setText(a.length==0?"Verification: not recorded":"Identity: "+(Boolean.parseBoolean(String.valueOf(a[0][0]))||"1".equals(String.valueOf(a[0][0]))?"Verified":"Not verified")+"  |  Licence: "+(Boolean.parseBoolean(String.valueOf(a[0][1]))||"1".equals(String.valueOf(a[0][1]))?"Verified":"Not verified")));});return p;
    }
}
