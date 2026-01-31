package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import model.User;

/**
 * Servlet implementation class UserDAO
 */
public class UserDAO {

    private Connection db;
    private PreparedStatement ps;
    private ResultSet rs;

    private void getConnection() throws NamingException, SQLException {
        Context context = new InitialContext();
        DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
        this.db = ds.getConnection();
    }

    private void disconnect() {
        try {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (db != null) db.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
	public List<User> findAll(){
		List<User> userList=new ArrayList<>();
		try {
			this.getConnection();
			ps=db.prepareStatement("SELECT * FROM users ORDER BY id DESC");
			rs=ps.executeQuery();
			while(rs.next()){
				int id=rs.getInt("id");
				String department=rs.getString("department");
				String name=rs.getString("name");
				String pin=rs.getString("pin");
				
				User userlist = new User(id,department,name,pin);
				
				userList.add(userlist);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return userList;
	}
	
	public List<User> searchOne(String search) {
		List<User> userList=new ArrayList<>();
	    try {
	        this.getConnection();
	        ps = db.prepareStatement("SELECT * FROM users WHERE department LIKE ? OR name LIKE ? OR pin LIKE ?");

	        String searchPattern = "%" + search + "%";

	        // プリペアードステートメントのパラメータを設定
	        for (int i = 1; i <= 3; i++) {
	            ps.setString(i, searchPattern);
	        }

	        rs = ps.executeQuery();
	        while (rs.next()) {
				int id = rs.getInt("id");
				String department=rs.getString("department");
				String name=rs.getString("name");
				String pin=rs.getString("pin");
				
				User user = new User(id,department,name,pin);
				
				userList.add(user);
	        }
	    } catch (SQLException | NamingException e) {
	        e.printStackTrace();
	    } finally {
	        this.disconnect();
	    }
	    return userList;
	}
	
	public boolean deleteOne(int id){

		try{
			this.getConnection();
			ps=db.prepareStatement("DELETE FROM users WHERE id=?");
			ps.setInt(1, id);
			int result=ps.executeUpdate();
			if(result != 1){
				return false;
			}
		}catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return true;
	}

	public User findOne(int id) {
		User user=null;
		try {
			this.getConnection();
			ps=db.prepareStatement("SELECT * FROM users WHERE id=?");
			ps.setInt(1, id);
			rs=ps.executeQuery();
			if(rs.next()){
		
				String department=rs.getString("department");
				String name=rs.getString("name");
				String pin=rs.getString("pin");
				
				user =new User(id,department,name,pin);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return user;
	}
	
	public boolean updateOne(User user){
		try{
			this.getConnection();
			ps=db.prepareStatement("UPDATE users SET department=?,name=?,pin=? WHERE id=?");
			
			ps.setString(1, user.getDepartment());
			ps.setString(2, user.getName());
			ps.setString(3, user.getPin());

			ps.setInt(4, user.getId());
			int result=ps.executeUpdate();
			if(result != 1){
				return false;
			}
		}catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return true;
	}
	
	public boolean insertOne(User user){
		try{
			this.getConnection();
			ps=db.prepareStatement("INSERT INTO users (department, name, pin) VALUES (?, ?, ?)");
			
			ps.setString(1, user.getDepartment());
			ps.setString(2, user.getName());
			ps.setString(3, user.getPin());
			
			int result=ps.executeUpdate();
			if(result != 1){
				return false;
			}
		}catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return true;
	}

    /* =========================
     * pin(3桁)でユーザー取得
     * ========================= */
    public User findByPin(String pin)
            throws NamingException, SQLException {

        User user = null;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                "SELECT id, pin, department, name FROM users WHERE pin = ?"
            );
            ps.setString(1, pin);   // ★ 必ず先にセット

            rs = ps.executeQuery();

            if (rs.next()) {
                user = new User();
                user.setId(rs.getInt("id"));
                user.setDepartment(rs.getString("department"));
                user.setName(rs.getString("name"));
                user.setPin(rs.getString("pin")); 
            }

        } finally {
            this.disconnect();
        }

        return user;
    }
}