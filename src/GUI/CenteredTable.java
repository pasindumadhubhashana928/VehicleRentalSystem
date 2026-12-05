package GUI;
import java.awt.Component;
import javax.swing.*;
import javax.swing.table.*;
/** Center text in every rendered cell, including after model structure updates.
 * Existing custom image/status renderers and selection styling are preserved.
 */
final class CenteredTable extends JTable {
    CenteredTable(TableModel model) {
        super(model);
        JTableHeader header=new JTableHeader(getColumnModel());
        TableCellRenderer original=header.getDefaultRenderer();
        header.setDefaultRenderer((table,value,selected,focus,row,column)->{
            Component component=original.getTableCellRendererComponent(table,value,selected,focus,row,column);
            return centered(component);
        });
        setTableHeader(header);
    }
    private static Component centered(Component component){
        if(component instanceof JLabel label){
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setVerticalAlignment(SwingConstants.CENTER);
        } else if(component instanceof AbstractButton button){
            button.setHorizontalAlignment(SwingConstants.CENTER);
            button.setVerticalAlignment(SwingConstants.CENTER);
        }
        return component;
    }
    private final StatusBadge statusBadge = new StatusBadge();
    @Override public TableCellRenderer getCellRenderer(int row,int column){
        if(statusBadge!=null && "Status".equalsIgnoreCase(getColumnName(column)))return statusBadge;
        return super.getCellRenderer(row,column);
    }
    @Override public Component prepareRenderer(TableCellRenderer renderer,int row,int column){
        return centered(super.prepareRenderer(renderer,row,column));
    }
}
