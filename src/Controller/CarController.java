package Controller;
import Project.database;
import java.sql.*;
import javax.sql.rowset.*;
public class CarController {
    private final database db;
    public CarController(Object db) {this.db=(database)db;}
    private PreparedStatement prepare(String sql,Object... args) throws SQLException {
        PreparedStatement p=db.getConnection().prepareStatement(sql);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;
    }
    private boolean update(String sql,Object... args){try(PreparedStatement p=prepare(sql,args)){return p.executeUpdate()>0;}catch(SQLException e){throw new IllegalStateException("Vehicle update failed",e);}}
    private ResultSet query(String sql,Object... args){try(PreparedStatement p=prepare(sql,args);ResultSet r=p.executeQuery()){CachedRowSet rows=RowSetProvider.newFactory().createCachedRowSet();rows.populate(r);return rows;}catch(SQLException e){throw new IllegalStateException("Vehicle query failed",e);}}
    public boolean addCar(String id,String brand,String model,double price,String status){return update("INSERT INTO cars (ID,Brand,Model,PricePerDay,Status) VALUES (?,?,?,?,?)",id,brand,model,price,status);}
    public boolean removeCar(String id){return update("DELETE FROM cars WHERE ID=?",id);}
    public boolean deleteCar(String id){return removeCar(id);}
    public boolean updateCarStatus(String id,String status){return update("UPDATE cars SET Status=? WHERE ID=?",status,id);}
    public ResultSet getAllCars(){return query("SELECT * FROM cars ORDER BY ID");}
    public ResultSet getCarsByStatus(String status){return query("SELECT * FROM cars WHERE Status=?",status);}
    public boolean updateCar(String id,String brand,String model,double price,String status){return update("UPDATE cars SET Brand=?,Model=?,PricePerDay=?,Status=? WHERE ID=?",brand,model,price,status,id);}
    public String generateCarId(){int max=0;try(ResultSet r=query("SELECT ID FROM cars WHERE ID LIKE 'C%'")){while(r.next())try{max=Math.max(max,Integer.parseInt(r.getString(1).replaceAll("[^0-9]","")));}catch(NumberFormatException ignored){}}catch(SQLException e){throw new IllegalStateException(e);}return String.format("C%03d",max+1);}
}
