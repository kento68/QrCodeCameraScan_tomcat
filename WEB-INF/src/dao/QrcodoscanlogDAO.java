package dao;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.servlet.annotation.WebServlet;
import javax.sql.DataSource;

import model.Qrcodoscanlog;

/**
 * Servlet implementation class QrcodoscanlogDAO
 */
@WebServlet("/QrcodoscanlogDAO")
public class QrcodoscanlogDAO {
	private Connection db;
	private PreparedStatement ps;
	private ResultSet rs;

private void getConnection() throws NamingException, SQLException{
			Context context=new InitialContext();
			DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
			this.db=ds.getConnection();
	}

	private void disconnect(){
		try{
			if(rs != null){rs.close();}
			if(ps != null){ps.close();}
			if(db != null){db.close();}
		}catch(SQLException e){
			e.printStackTrace();
		}
	}
	
	public List<Qrcodoscanlog> findAll(){
		List<Qrcodoscanlog> qrcodoscanlogList=new ArrayList<>();
		try {
			this.getConnection();
			ps=db.prepareStatement("SELECT * FROM qrlogs ORDER BY id DESC");
			rs=ps.executeQuery();
			while(rs.next()){
				int id=rs.getInt("id");
				java.sql.Date recorddate=rs.getDate("recorddate");
				java.sql.Time recordtime=rs.getTime("recordtime");
				String department=rs.getString("department");
				String name=rs.getString("name");
				String qrcodo=rs.getString("qrcodo");
				String partnumber=rs.getString("partnumber");
				int quantity=rs.getInt("quantity");
				String inventorymanagementclassification=rs.getString("inventorymanagementclassification");
				String identificationnumber=rs.getString("identificationnumber");
				
				Qrcodoscanlog qrcodoscanlog=new Qrcodoscanlog(
						id,recorddate,recordtime,qrcodo,partnumber,department,name,
						quantity,inventorymanagementclassification,identificationnumber);
				
				qrcodoscanlogList.add(qrcodoscanlog);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return qrcodoscanlogList;
	}
	
	public Qrcodoscanlog findOne(int id) {
		Qrcodoscanlog qrcodoscanlog=null;
		try {
			this.getConnection();
			ps=db.prepareStatement("SELECT * FROM qrlogs WHERE id=?");
			ps.setInt(1, id);
			rs=ps.executeQuery();
			if(rs.next()){
		
				java.sql.Date recorddate=rs.getDate("recorddate");
				java.sql.Time recordtime=rs.getTime("recordtime");
				String department=rs.getString("department");
				String name=rs.getString("name");
				String qrcodo=rs.getString("qrcodo");
				String partnumber=rs.getString("partnumber");
				int quantity=rs.getInt("quantity");
				String inventorymanagementclassification=rs.getString("inventorymanagementclassification");
				String identificationnumber=rs.getString("identificationnumber");
	
				qrcodoscanlog =new Qrcodoscanlog(id,recorddate,recordtime,department,name,
						qrcodo,partnumber,quantity,inventorymanagementclassification,identificationnumber);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return qrcodoscanlog;
	}
	
	public List<Qrcodoscanlog> searchOne(String search) {
		List<Qrcodoscanlog> qrcodoscanlogList=new ArrayList<>();
	    try {
	        this.getConnection();
	        ps = db.prepareStatement("SELECT * FROM qrlogs WHERE recorddate LIKE ? OR recordtime LIKE ? OR department LIKE ? OR name LIKE ? OR qrcodo LIKE ? "
	        		+ " OR partnumber LIKE ? OR quantity LIKE ? OR inventorymanagementclassification LIKE ? OR identificationnumber LIKE ?");

	        String searchPattern = "%" + search + "%";

	        // プリペアードステートメントのパラメータを設定
	        for (int i = 1; i <= 9; i++) {
	            ps.setString(i, searchPattern);
	        }

	        rs = ps.executeQuery();
	        while (rs.next()) {
				int id = rs.getInt("id");
				java.sql.Date recorddate=rs.getDate("recorddate");
				java.sql.Time recordtime=rs.getTime("recordtime");
				String department=rs.getString("department");
				String name=rs.getString("name");
				String qrcodo = rs.getString("qrcodo");
				String partnumber = rs.getString("partnumber");
				int quantity = rs.getInt("quantity");
				String inventorymanagementclassification = rs.getString("inventorymanagementclassification");
				String identificationnumber = rs.getString("identificationnumber");

				Qrcodoscanlog qrcodoscanlog=new Qrcodoscanlog(
						id,recorddate,recordtime,qrcodo,partnumber,department,name,
						quantity,inventorymanagementclassification,identificationnumber);
				
				qrcodoscanlogList.add(qrcodoscanlog);
	        }
	    } catch (SQLException | NamingException e) {
	        e.printStackTrace();
	    } finally {
	        this.disconnect();
	    }
	    return qrcodoscanlogList;
	}
	
	public boolean updateOne(Qrcodoscanlog qrcodoscanlog) {

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	            "UPDATE qrlogs SET recorddate = ?, recordtime = ?, department = ?, " +
	            "name = ?, qrcodo = ?, partnumber = ?, quantity = ?, " +
	            "inventorymanagementclassification = ?, identificationnumber = ? " +
	            "WHERE id = ?"
	        );

	        ps.setDate(1, qrcodoscanlog.getRecorddate());
	        ps.setTime(2, qrcodoscanlog.getRecordtime());
	        ps.setString(3, qrcodoscanlog.getDepartment());
	        ps.setString(4, qrcodoscanlog.getName());
	        ps.setString(5, qrcodoscanlog.getQrcodo());
	        ps.setString(6, qrcodoscanlog.getPartnumber());
	        ps.setInt(7, qrcodoscanlog.getQuantity());
	        ps.setString(8, qrcodoscanlog.getInventorymanagementclassification());
	        ps.setString(9, qrcodoscanlog.getIdentificationnumber());
	        
	        ps.setInt(10, qrcodoscanlog.getId());
	        int result = ps.executeUpdate();
	        return result == 1;

	    } catch (SQLException | NamingException e) {
	        e.printStackTrace();
	        return false;
	    } finally {
	        this.disconnect();
	    }
	}

	
	public boolean deleteOne(int id){

		try{
			this.getConnection();
			ps=db.prepareStatement("DELETE FROM qrlogs WHERE id=?");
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
	
	public Qrcodoscanlog downloadOne(int id){
		Qrcodoscanlog qrcodoscanlog = null;
		
		try{
			this.getConnection();
			ps=db.prepareStatement("SELECT * FROM qrlogs WHERE id=?");
			ps.setInt(1, id);
			rs=ps.executeQuery();
			
			if(rs.next()){
				
		        // CSVのファイル名
		        String rawPartNumber = rs.getString("partnumber");
		        String partNumber = extractPartNumber(rawPartNumber);

		        String fileName = generateFileName(partNumber);
		        
				// CSVのファイル名
		        PrintWriter csvWriter = new PrintWriter("/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/"+ fileName, "Shift-JIS");
				
		        //<!-- UM425QA-KIR915W -->
				//<!-- DESKTOP-KBUH9GC -->
				//<!-- PrintWriter csvWriter = new PrintWriter("E:\\Program Files/"+ fileName, "Shift-JIS"); -->

				//<!-- Raspberry Pi(192.168.10.103 ) -->
				//<!-- Raspberry Pi(192.168.10.118 ) -->
			    //<!-- PrintWriter csvWriter = new PrintWriter("/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/"+ fileName, "Shift-JIS"); -->
				
				// ヘッダー行
				csvWriter.write("記録日,記録時間,部署,名前(担当者),QRCode情報,品番,個数,在庫管理区分,登録No.");
                csvWriter.append("\n");
                
                // データ行
                csvWriter.write(rs.getString("recorddate")); csvWriter.write(",");
	        	csvWriter.write(rs.getString("recordtime")); csvWriter.write(",");
	        	csvWriter.write(rs.getString("department")); csvWriter.write(",");
	            csvWriter.write(rs.getString("name")); csvWriter.write(",");
	            csvWriter.write(rs.getString("qrcodo")); csvWriter.write(",");
	            csvWriter.write(rs.getString("partnumber")); csvWriter.write(",");
	            csvWriter.write(rs.getString("quantity")); csvWriter.write(",");
	            csvWriter.write(rs.getString("inventorymanagementclassification")); csvWriter.write(",");
	            csvWriter.write(rs.getString("identificationnumber"));
                
                // 他のカラムに対する処理も同様に行う
                csvWriter.append("\n");
                //ファイルへの書き込み
                csvWriter.flush();
                //ストリームを閉じる
                csvWriter.close();
			}
			
		}catch (SQLException e) {
			e.printStackTrace();
		} catch (NamingException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}finally{
			this.disconnect();
		}
		return qrcodoscanlog;
	}
	
	private String extractPartNumber(String partnumber) {
	    if (partnumber == null) {
	        return "";
	    }
	    int idx = partnumber.indexOf("/");  // 全角￥
	    if (idx >= 0) {
	        return partnumber.substring(0, idx);
	    }
	    return partnumber;
	}

	private String generateFileName(String  partnumber) {
        
     // 現在日時
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String currentDateAndTime = sdf.format(new Date());
        
        return "QR_" + currentDateAndTime + "_" + partnumber + ".csv";
    }
	
	public void downloadOne_All(int id, PrintWriter csvWriter) {
	    String[] columns = {"recorddate","recordtime","department","name","qrcodo","partnumber","quantity","inventorymanagementclassification","identificationnumber"};
	    
	    try {
	        this.getConnection();
	        try (PreparedStatement ps = db.prepareStatement("SELECT * FROM qrlogs WHERE id=?")) {
	            ps.setInt(1, id);
	            try (ResultSet rs = ps.executeQuery()) {
	                while (rs.next()) {
	                    for (int i = 0; i < columns.length; i++) {
	                        csvWriter.write(rs.getString(columns[i]));
	                        if (i < columns.length - 1) csvWriter.write(",");
	                    }
	                    csvWriter.println();
	                }
	            }
	        }
	    } catch (SQLException | NamingException e) {
	        e.printStackTrace();
	    } finally {
	        this.disconnect();
	    }
	}

}
