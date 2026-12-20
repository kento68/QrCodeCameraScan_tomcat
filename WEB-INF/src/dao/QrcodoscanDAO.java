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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

	public boolean insertOne(String qrcodo, String department, String name, String workitem)
	        throws SQLException, NamingException {
	    return insertOne(qrcodo, department, name, workitem, "");
	}

	// ------------------------------------------------------------
	// 処理概要：QR読取り記録を登録する
	// 目的　　：選択作業はworkitemへ統合し、開始/停止などの状態だけworkstatusへ保存する
	// 注意点　：workstatus は qrCodeCameraScanResult 側で状態確認に使用する
	// ------------------------------------------------------------
	public boolean insertOne(String qrcodo, String department, String name, String workitem,
	        String workstatus) throws SQLException, NamingException {

	    try {
	        this.getConnection();

	        String partnumber = null;
	        int quantity = 0;
	        int inventorymanagementclassification = 0;
	        String identificationnumber = null;

	        // 旧形式
	        // 例: 8344S-3M0-J010-20-50//*9144*{KP-0137}
	        // 例: 8344S-3M0-J010-20-50//*10*9144*{KP-0137}
	        Pattern oldPattern = Pattern.compile("^(.+)//\\*(?:(\\d+)\\*)?(\\d+)\\*\\{(.+)\\}$");

	        // 新形式
	        // 例: 77360-32R-0031/NH900L/10*9181*{KP-1452}
	        // 例: 77360-32R-0031/NH900L/9181*{KP-1452}
	        Pattern newPattern = Pattern.compile("^(.+?)/(?:([0-9]+)\\*)?([0-9]+)\\*\\{(.+)\\}$");

	        Matcher matcher = oldPattern.matcher(qrcodo);

	        if (matcher.matches()) {
	            partnumber = matcher.group(1);
	            quantity = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
	            inventorymanagementclassification = Integer.parseInt(matcher.group(3));
	            identificationnumber = matcher.group(4);

	            System.out.println("旧QR形式で解析成功");
	        } else {
	            matcher = newPattern.matcher(qrcodo);

	            if (matcher.matches()) {
	                partnumber = matcher.group(1);
	                quantity = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
	                inventorymanagementclassification = Integer.parseInt(matcher.group(3));
	                identificationnumber = matcher.group(4);

	                System.out.println("新QR形式で解析成功");
	            } else {
	                System.out.println("QRフォーマット不正: " + qrcodo);
	                return false;
	            }
	        }

	        System.out.println("partnumber = " + partnumber);
	        System.out.println("quantity = " + quantity);
	        System.out.println("inventorymanagementclassification = " + inventorymanagementclassification);
	        System.out.println("identificationnumber = " + identificationnumber);

	        /* =========================
	         * 日付時間
	         * ========================= */
	        Date now = new Date();
	        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");
	        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

	        String recorddate = dateFormat.format(now);
	        String recordtime = timeFormat.format(now);

	        /* =========================
	         * INSERT
	         * ========================= */
	        ps = db.prepareStatement(
	                "INSERT INTO qrlogs (" +
	                        "recorddate, recordtime, department, name, qrcodo, partnumber, quantity, " +
	                        "inventorymanagementclassification, identificationnumber, workitem, workstatus" +
	                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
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
	        ps.setString(10, workitem);
	        ps.setString(11, workstatus);

	        ps.executeUpdate();

	        return true;

	    } catch (Exception e) {
	        e.printStackTrace();
	        return false;

	    } finally {
	        this.disconnect();
	    }
	}

	// ------------------------------------------------------------
	// 処理概要：停止などQR品番を持たない状態記録を登録する
	// 目的　　：停止ボタン押下時も、選択作業と作業状態をResult側で確認できるようにする
	// 注意点　：qrcodoは業務上の状態記録としてSTOPを保存し、品番関連項目は空または0で登録する
	// ------------------------------------------------------------
	public boolean insertStatusLog(String qrcodo, String department, String name, String workitem,
	        String workstatus) {

	    try {
	        this.getConnection();

	        Date now = new Date();
	        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");
	        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

	        ps = db.prepareStatement(
	                "INSERT INTO qrlogs (" +
	                        "recorddate, recordtime, department, name, qrcodo, partnumber, quantity, " +
	                        "inventorymanagementclassification, identificationnumber, workitem, workstatus" +
	                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
	        );

	        ps.setString(1, dateFormat.format(now));
	        ps.setString(2, timeFormat.format(now));
	        ps.setString(3, department);
	        ps.setString(4, name);
	        ps.setString(5, qrcodo);
	        ps.setString(6, "");
	        ps.setInt(7, 0);
	        ps.setInt(8, 0);
	        ps.setString(9, "");
	        ps.setString(10, workitem);
	        ps.setString(11, workstatus);

	        return ps.executeUpdate() == 1;

	    } catch (Exception e) {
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
	        String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName;
            
	        //<!-- UM425QA-KIR915W -->
	        //<!-- DESKTOP-KBUH9GC -->
	        //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->

            //<!-- Raspberry Pi(127.0.0.1 ) -->	        
            //<!-- Raspberry Pi(127.0.0.1 ) -->
            //<!-- Raspberry Pi(127.0.0.1 ) -->
	        //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->
	        
	        // CSV Writer（Shift-JIS）
	        csvWriter = new BufferedWriter(
	                new OutputStreamWriter(
	                        new FileOutputStream(filePath), "Shift-JIS"
	                ), 8192);

	        // ===== ヘッダー =====
	        csvWriter.write("記録日,記録時間,部署,名前(担当者),QRCode情報,品番,個数,在庫管理区分,登録No.,作業項目,作業状態");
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
	            csvWriter.write(rs.getString("identificationnumber")); csvWriter.write(",");
	            csvWriter.write(rs.getString("workitem")); csvWriter.write(",");
	            csvWriter.write(toCsvValue(rs.getString("workstatus")));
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

	// CSVでカンマ、ダブルクォート、改行を含む値を安全に出力する。
	private String toCsvValue(String value) {
	    if (value == null || "null".equals(value)) {
	        return "";
	    }

	    String escaped = value.replace("\"", "\"\"");

	    if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\r") || escaped.contains("\n")) {
	        return "\"" + escaped + "\"";
	    }

	    return escaped;
	}

}

