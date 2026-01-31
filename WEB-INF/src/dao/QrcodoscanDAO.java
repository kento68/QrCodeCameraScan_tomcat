package dao;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

public class QrcodoscanDAO {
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

	public boolean insertOne(String qrcodo, String department, String name)
	        throws SQLException, NamingException {

		try {
		    this.getConnection();

		    /* =========================
		     * QRコード分割（/ または // 両対応）
		     * ========================= */
		    // / が1個以上連続する部分で分割
		    int lastSlashIndex = qrcodo.lastIndexOf('/');
		    if (lastSlashIndex < 0) return false;

		    String partnumber = qrcodo.substring(0, lastSlashIndex); // 前半全部
		    String details = qrcodo.substring(lastSlashIndex + 1);   // 最後の部分

		    // details を * で分割
		    String[] split2 = details.split("\\*");
		    if (split2.length != 3) return false;

		    int quantity = Integer.parseInt(split2[0]);
		    int inventorymanagementclassification = Integer.parseInt(split2[1]);
		    String identificationnumber = split2[2].replace("{", "").replace("}", "");

	        /* =========================
	         * 日時取得
	         * ========================= */
	        Date now = new Date();
	        SimpleDateFormat dateFormat =
	                new SimpleDateFormat("yyyy/MM/dd");
	        SimpleDateFormat timeFormat =
	                new SimpleDateFormat("HH:mm:ss");

	        String recorddate = dateFormat.format(now);
	        String recordtime = timeFormat.format(now);

	        /* =========================
	         * INSERT
	         * ========================= */
	        ps = db.prepareStatement(
	            "INSERT INTO qrlogs (" +
	            "recorddate, recordtime, department, name, qrcodo, partnumber, quantity, " +
	            "inventorymanagementclassification, identificationnumber" +
	            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
	        );

	        ps.setString(1, recorddate);
	        ps.setString(2, recordtime);
	        ps.setString(3, department);
	        ps.setString(4, name);
	        ps.setString(5, qrcodo);
	        ps.setString(6, partnumber);
	        ps.setInt(7, quantity);
	        ps.setInt(8, inventorymanagementclassification);
	        ps.setString(9, identificationnumber);

	        ps.executeUpdate();
	        return true;

	    } catch (NumberFormatException e) {
	        e.printStackTrace();
	        return false;

	    } finally {
	        this.disconnect();
	    }
	}

	
	public void downloadAll() throws IOException {

	    BufferedWriter csvWriter = null;

	    try {
	        // DB接続
	        this.getConnection();

	        ps = db.prepareStatement("SELECT * FROM qrlogs ORDER BY id DESC LIMIT 1");
	        rs = ps.executeQuery();
	        
	        // ★ まず1行目へ移動
	        if (!rs.next()) {
	            System.out.println("qrlogs にデータがありません。");
	            return;
	        }
	        
	        // CSVのファイル名
	        String rawPartNumber = rs.getString("partnumber");
	        String partNumber = extractPartNumber(rawPartNumber);

	        String fileName = generateFileName(partNumber);

	        // ===== 出力先パス =====
	        String filePath =  "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/"+ fileName;
            
	        //<!-- UM425QA-KIR915W -->
	        //<!-- DESKTOP-KBUH9GC -->
	        //<!-- String filePath = "E:\\Program Files/"+ fileName; -->

            //<!-- Raspberry Pi(192.168.10.103 ) -->	        
            //<!-- Raspberry Pi(192.168.10.122 ) -->
            //<!-- Raspberry Pi(192.168.10.118 ) -->
	        //<!-- String filePath =  "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/"+ fileName; -->
	        
	        // CSV Writer（Shift-JIS）
	        csvWriter = new BufferedWriter(
	                new OutputStreamWriter(
	                        new FileOutputStream(filePath), "Shift-JIS"
	                ), 8192);

	        // ===== ヘッダー =====
	        csvWriter.write("記録日,記録時間,部署,名前(担当者),QRCode情報,品番,個数,在庫管理区分,登録No.");
	        csvWriter.newLine();

	        int rowCount = 0;

	        // ===== データ行 =====
	        // ★ すでに1行目を指しているので do-while
	        do {
	            csvWriter.write(rs.getString("recorddate")); csvWriter.write(",");
	            csvWriter.write(rs.getString("recordtime")); csvWriter.write(",");
	            csvWriter.write(rs.getString("department")); csvWriter.write(",");
	            csvWriter.write(rs.getString("name")); csvWriter.write(",");
	            csvWriter.write(rs.getString("qrcodo")); csvWriter.write(",");
	            csvWriter.write(rs.getString("partnumber")); csvWriter.write(",");
	            csvWriter.write(rs.getString("quantity")); csvWriter.write(",");
	            csvWriter.write(rs.getString("inventorymanagementclassification")); csvWriter.write(",");
	            csvWriter.write(rs.getString("identificationnumber"));
	            csvWriter.newLine();

	            rowCount++;
	            if (rowCount % 100 == 0) csvWriter.flush();

	        } while (rs.next());

	        csvWriter.flush();
	        System.out.println("CSV出力完了: " + filePath);

	    } catch (SQLException | NamingException e) {
	        e.printStackTrace();
	    } finally {
	        try {
	            if (rs != null) rs.close();
	            if (ps != null) ps.close();
	            if (db != null) db.close();
	            if (csvWriter != null) csvWriter.close();
	        } catch (Exception e) {
	            e.printStackTrace();
	        }
	    }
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

}