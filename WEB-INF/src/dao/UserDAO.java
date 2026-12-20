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
import javax.sql.DataSource;

import model.UserInfo;

/*
 * ユーザーマスタのDAO。
 * user_master.users テーブルに対する登録、更新、検索、削除、CSV出力を担当する。
 */
public class UserDAO {

    private Connection db;
    private PreparedStatement ps;
    private ResultSet rs;

    // Tomcat9のJNDI DataSourceを取得する。接続名はcontext.xmlの jdbc/jsp と対応する。
    private void getConnection() throws NamingException, SQLException {
        Context context = new InitialContext();
        DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
        this.db = ds.getConnection();
    }

    // DB関連リソースを必ず閉じ、接続リークを防止する。
    private void disconnect() {
        try {
            if (rs != null) { rs.close(); }
            if (ps != null) { ps.close(); }
            if (db != null) { db.close(); }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ユーザーマスタを全件取得する。一覧画面と作業者選択で使用する。
    public List<UserInfo> findAll() {
        List<UserInfo> userinfolist = new ArrayList<>();

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT * FROM user_master.users "
                            + "ORDER BY userid ASC, department ASC, name ASC, pin ASC, authority ASC, `condition` ASC, id ASC"
            );

            rs = ps.executeQuery();

            while (rs.next()) {
                userinfolist.add(toUserInfo(rs));
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return userinfolist;
    }

    // ログイン画面で選択されたユーザーIDとPINに一致する有効ユーザーを取得する。
    public UserInfo findByUseridAndPin(String userid, String pin) {
        UserInfo userinfo = null;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT id, userid, department, name, TRIM(pin) AS pin, authority, `condition` "
                            + "FROM user_master.users "
                            + "WHERE userid = ? AND TRIM(pin) = ? AND `condition` = '有効' LIMIT 1"
            );
            ps.setString(1, userid);
            ps.setString(2, pin);

            rs = ps.executeQuery();

            if (rs.next()) {
                userinfo = toUserInfo(rs);
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return userinfo;
    }

    // ユーザーを1件登録する。useridが空欄の場合は既存DB仕様の自動採番に委ねる。
    public boolean insertOne(UserInfo userinfo) {
        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO user_master.users(userid, department, name, pin, authority, `condition`) "
                            + "VALUES(?, ?, ?, ?, ?, ?)"
            );

            ps.setString(1, userinfo.getUserid());
            ps.setString(2, userinfo.getDepartment());
            ps.setString(3, userinfo.getName());
            ps.setString(4, userinfo.getPin());
            ps.setString(5, userinfo.getAuthority());
            ps.setString(6, userinfo.getCondition());

            return ps.executeUpdate() == 1;

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
            return false;
        } finally {
            this.disconnect();
        }
    }

    // ID指定でユーザーを1件取得する。更新画面表示とCSV単件出力で使用する。
    public UserInfo findOne(int id) {
        UserInfo userinfo = null;

        try {
            this.getConnection();

            ps = db.prepareStatement("SELECT * FROM user_master.users WHERE id = ?");
            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {
                userinfo = toUserInfo(rs);
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return userinfo;
    }

    // ID指定でユーザーを1件更新する。JSPの入力項目とDBカラムを対応させて更新する。
    public boolean updateOne(UserInfo userinfo) {
        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "UPDATE user_master.users "
                            + "SET userid=?, department=?, name=?, pin=?, authority=?, `condition`=? "
                            + "WHERE id=?"
            );

            ps.setString(1, userinfo.getUserid());
            ps.setString(2, userinfo.getDepartment());
            ps.setString(3, userinfo.getName());
            ps.setString(4, userinfo.getPin());
            ps.setString(5, userinfo.getAuthority());
            ps.setString(6, userinfo.getCondition());
            ps.setInt(7, userinfo.getId());

            return ps.executeUpdate() == 1;

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
            return false;
        } finally {
            this.disconnect();
        }
    }

    // 名前の重複を完全一致で確認する。更新時は自分自身のIDを除外する。
    public boolean existsName(String name, int excludeId) {
        boolean exists = false;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT COUNT(*) FROM user_master.users WHERE name = ? AND id <> ?"
            );

            ps.setString(1, name);
            ps.setInt(2, excludeId);

            rs = ps.executeQuery();

            if (rs.next()) {
                exists = rs.getInt(1) > 0;
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return exists;
    }

    // ユーザーIDの重複を完全一致で確認する。更新時は自分自身のIDを除外する。
    public boolean existsUserid(String userid, int excludeId) {
        boolean exists = false;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT COUNT(*) FROM user_master.users WHERE userid = ? AND id <> ?"
            );

            ps.setString(1, userid);
            ps.setInt(2, excludeId);

            rs = ps.executeQuery();

            if (rs.next()) {
                exists = rs.getInt(1) > 0;
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return exists;
    }

    // 一覧のキーワード検索。複数カラムに対して部分一致LIKE検索を行う。
    public List<UserInfo> searchOne(String search) {
        List<UserInfo> userinfolist = new ArrayList<>();

        try {
            this.getConnection();

            String[] columns = {
                    "userid", "department", "name", "pin", "authority", "`condition`"
            };

            StringBuilder sql = new StringBuilder("SELECT * FROM user_master.users WHERE ");
            sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ?");
            sql.append(" ORDER BY userid ASC, department ASC, name ASC, pin ASC, authority ASC, `condition` ASC");

            ps = db.prepareStatement(sql.toString());

            String pattern = "%" + search + "%";
            for (int i = 1; i <= columns.length; i++) {
                ps.setString(i, pattern);
            }

            rs = ps.executeQuery();

            while (rs.next()) {
                userinfolist.add(toUserInfo(rs));
            }

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return userinfolist;
    }

    // ID指定でユーザーを1件削除する。一覧の単体削除と選択削除で使用する。
    public boolean deleteOne(int id) {
        try {
            this.getConnection();

            ps = db.prepareStatement("DELETE FROM user_master.users WHERE id=?");
            ps.setInt(1, id);

            return ps.executeUpdate() == 1;

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
            return false;
        } finally {
            this.disconnect();
        }
    }

    // ID指定の1件だけをCSV出力する。実際のファイル作成はwriteUsersCsvへ集約する。
    public boolean downloadOne(int id) {
        List<UserInfo> users = new ArrayList<>();
        UserInfo userinfo = findOne(id);

        if (userinfo != null) {
            users.add(userinfo);
        }

        return writeUsersCsv(users);
    }

    // 選択された複数IDをまとめてCSV出力する。存在しないIDは読み飛ばす。
    public boolean downloadSelected(String[] selectedIds) {
        List<UserInfo> users = new ArrayList<>();

        if (selectedIds != null) {
            for (String idStr : selectedIds) {
                try {
                    UserInfo userinfo = findOne(Integer.parseInt(idStr));

                    if (userinfo != null) {
                        users.add(userinfo);
                    }
                } catch (NumberFormatException e) {
                    System.err.println("ERROR : ID変換エラー = " + idStr);
                }
            }
        }

        return writeUsersCsv(users);
    }

    // ユーザーマスタCSVをサーバー側の既定フォルダへShift-JISで出力する。
    private boolean writeUsersCsv(List<UserInfo> users) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String currentDateAndTime = sdf.format(new Date());
        String fileName = "UserList " + currentDateAndTime + ".csv";

        String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName;
        
        //<!-- UM425QA-KIR915W -->
        //<!-- DESKTOP-KBUH9GC -->
        //<!-- String filePath = "." + fileName; -->

        //<!-- Raspberry Pi(127.0.0.1 ) -->	        
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->
        
        try (PrintWriter csvWriter = new PrintWriter(filePath, "Shift-JIS")) {
            writeCsvRow(csvWriter, "ﾕｰｻﾞID", "部署", "名前(担当者)", "PIN", "権限", "状態");

            // Excelで開きやすいようShift-JISで、1ユーザー1行として出力する。
            for (UserInfo user : users) {
                writeCsvRow(
                        csvWriter,
                        user.getUserid(),
                        user.getDepartment(),
                        user.getName(),
                        user.getPin(),
                        user.getAuthority(),
                        user.getCondition()
                );
            }

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }

        return true;
    }

    // CSV 1行分を書き込む。カンマ区切りと改行をここで統一する。
    private void writeCsvRow(PrintWriter writer, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                writer.append(",");
            }

            writer.append(toCsvValue(values[i]));
        }

        writer.append("\r\n");
    }

    // CSVで崩れやすいカンマ、ダブルクォート、改行を安全にエスケープする。
    private String toCsvValue(String value) {
        if (value == null) {
            return "";
        }

        String escaped = value.replace("\"", "\"\"");

        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\r") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }

        return escaped;
    }

    // QRログイン用にPINでユーザーを取得する。有効ユーザーのみログイン対象にする。
    public UserInfo findByPin(String pin) throws NamingException, SQLException {
        UserInfo user = null;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT id, userid, pin, department, name, authority, `condition` "
                            + "FROM user_master.users WHERE TRIM(pin) = ? AND `condition` = '有効' LIMIT 1"
            );
            ps.setString(1, pin);

            rs = ps.executeQuery();

            if (rs.next()) {
                user = toUserInfo(rs);
            }

        } finally {
            this.disconnect();
        }

        return user;
    }

    // ResultSetの1行をUserInfoへ詰め替える。DBカラムとModel項目の対応をここに集約する。
    private UserInfo toUserInfo(ResultSet rs) throws SQLException {
        return new UserInfo(
                rs.getInt("id"),
                rs.getString("userid"),
                rs.getString("department"),
                rs.getString("name"),
                rs.getString("pin"),
                rs.getString("authority"),
                rs.getString("condition")
        );
    }
}
