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

import model.Qrcodoscanlog;

/*
 * 読取り記録のDAO。
 * qrlogsテーブルに対する一覧取得、検索、更新、削除、CSV出力を担当する。
 */
public class QrcodoscanlogDAO {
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

    // 読取り記録を全件取得する。一覧画面は新しい記録から表示する。
    public List<Qrcodoscanlog> findAll() {
        List<Qrcodoscanlog> qrcodoscanlogList = new ArrayList<>();

        try {
            this.getConnection();
            ps = db.prepareStatement("SELECT * FROM qrlogs ORDER BY id DESC");
            rs = ps.executeQuery();

            while (rs.next()) {
                qrcodoscanlogList.add(toQrcodoscanlog(rs));
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlogList;
    }

    // ID指定で読取り記録を1件取得する。更新画面表示で使用する。
    public Qrcodoscanlog findOne(int id) {
        Qrcodoscanlog qrcodoscanlog = null;

        try {
            this.getConnection();
            ps = db.prepareStatement("SELECT * FROM qrlogs WHERE id=?");
            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {
                qrcodoscanlog = toQrcodoscanlog(rs);
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlog;
    }

    // 複数カラムに対して部分一致LIKE検索を行う。
    public List<Qrcodoscanlog> searchOne(String search) {
        List<Qrcodoscanlog> qrcodoscanlogList = new ArrayList<>();

        try {
            this.getConnection();
            ps = db.prepareStatement(
                    "SELECT * FROM qrlogs "
                            + "WHERE recorddate LIKE ? OR recordtime LIKE ? OR department LIKE ? OR name LIKE ? "
                            + "OR qrcodo LIKE ? OR partnumber LIKE ? OR quantity LIKE ? "
                            + "OR inventorymanagementclassification LIKE ? OR identificationnumber LIKE ? OR workitem LIKE ? "
                            + "OR workstatus LIKE ? "
                            + "ORDER BY id DESC"
            );

            String searchPattern = "%" + search + "%";
            for (int i = 1; i <= 11; i++) {
                ps.setString(i, searchPattern);
            }

            rs = ps.executeQuery();
            while (rs.next()) {
                qrcodoscanlogList.add(toQrcodoscanlog(rs));
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlogList;
    }

    // 読取り記録の総件数を取得する。一覧の「全n件」とページ数計算に使用する。
    public int countAll() {
        return countBySql("SELECT COUNT(*) FROM qrlogs", null);
    }

    // 検索条件に一致する総件数を取得する。検索中のページ数計算に使用する。
    public int countSearch(String search) {
        return countBySql(
                "SELECT COUNT(*) FROM qrlogs "
                        + "WHERE recorddate LIKE ? OR recordtime LIKE ? OR department LIKE ? OR name LIKE ? "
                        + "OR qrcodo LIKE ? OR partnumber LIKE ? OR quantity LIKE ? "
                        + "OR inventorymanagementclassification LIKE ? OR identificationnumber LIKE ? OR workitem LIKE ? "
                        + "OR workstatus LIKE ?",
                search
        );
    }

    // SQLと検索条件を受け取り、COUNT結果を返す共通処理。検索条件がnullの場合は全件COUNTとして扱う。
    private int countBySql(String sql, String search) {
        int count = 0;

        try {
            this.getConnection();
            ps = db.prepareStatement(sql);

            if (search != null && !search.isEmpty()) {
                String searchPattern = "%" + search + "%";
                for (int i = 1; i <= 11; i++) {
                    ps.setString(i, searchPattern);
                }
            }

            rs = ps.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return count;
    }

    // 指定ページ分の読取り記録だけを取得する。全件取得による一覧画面の重さを防ぐ。
    public List<Qrcodoscanlog> findPage(int offset, int limit) {
        List<Qrcodoscanlog> qrcodoscanlogList = new ArrayList<>();

        try {
            this.getConnection();
            ps = db.prepareStatement("SELECT * FROM qrlogs ORDER BY id DESC LIMIT ? OFFSET ?");
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            rs = ps.executeQuery();

            while (rs.next()) {
                qrcodoscanlogList.add(toQrcodoscanlog(rs));
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlogList;
    }

    // 検索条件に一致する読取り記録を、指定ページ分だけ取得する。
    public List<Qrcodoscanlog> searchPage(String search, int offset, int limit) {
        List<Qrcodoscanlog> qrcodoscanlogList = new ArrayList<>();

        try {
            this.getConnection();
            ps = db.prepareStatement(
                    "SELECT * FROM qrlogs "
                            + "WHERE recorddate LIKE ? OR recordtime LIKE ? OR department LIKE ? OR name LIKE ? "
                            + "OR qrcodo LIKE ? OR partnumber LIKE ? OR quantity LIKE ? "
                            + "OR inventorymanagementclassification LIKE ? OR identificationnumber LIKE ? OR workitem LIKE ? "
                            + "OR workstatus LIKE ? "
                            + "ORDER BY id DESC LIMIT ? OFFSET ?"
            );

            String searchPattern = "%" + search + "%";
            for (int i = 1; i <= 11; i++) {
                ps.setString(i, searchPattern);
            }
            ps.setInt(12, limit);
            ps.setInt(13, offset);

            rs = ps.executeQuery();
            while (rs.next()) {
                qrcodoscanlogList.add(toQrcodoscanlog(rs));
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlogList;
    }

    // ID指定で読取り記録を更新する。更新画面の各項目とDBカラムを対応させる。
    public boolean updateOne(Qrcodoscanlog qrcodoscanlog) {
        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "UPDATE qrlogs SET recorddate = ?, recordtime = ?, department = ?, "
                            + "name = ?, qrcodo = ?, partnumber = ?, quantity = ?, "
                            + "inventorymanagementclassification = ?, identificationnumber = ?, workitem = ?, "
                            + "workstatus = ? "
                            + "WHERE id = ?"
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
            ps.setString(10, qrcodoscanlog.getWorkitem());
            ps.setString(11, qrcodoscanlog.getWorkstatus());
            ps.setInt(12, qrcodoscanlog.getId());

            return ps.executeUpdate() == 1;

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
            return false;
        } finally {
            this.disconnect();
        }
    }

    // ID指定で読取り記録を1件削除する。一覧の単体削除と選択削除で使用する。
    public boolean deleteOne(int id) {
        try {
            this.getConnection();
            ps = db.prepareStatement("DELETE FROM qrlogs WHERE id=?");
            ps.setInt(1, id);

            return ps.executeUpdate() == 1;

        } catch (SQLException | NamingException e) {
            e.printStackTrace();
            return false;
        } finally {
            this.disconnect();
        }
    }

    // ID指定の1件だけをCSV出力する。列順は読取り記録一覧と合わせる。
    public Qrcodoscanlog downloadOne(int id) {
        Qrcodoscanlog qrcodoscanlog = null;

        try {
            this.getConnection();
            ps = db.prepareStatement("SELECT * FROM qrlogs WHERE id=?");
            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {
                qrcodoscanlog = toQrcodoscanlog(rs);

                String rawPartNumber = rs.getString("partnumber");
                String partNumber = extractPartNumber(rawPartNumber);
                String fileName = generateFileName(partNumber);
                String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName;

                //<!-- UM425QA-KIR915W -->
                //<!-- DESKTOP-KBUH9GC -->
                //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->

                //<!-- Raspberry Pi(127.0.0.1 ) -->
                //<!-- Raspberry Pi(127.0.0.1 ) -->
                //<!-- Raspberry Pi(127.0.0.1 ) -->
                //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->

                try (PrintWriter csvWriter = new PrintWriter(filePath, "Shift-JIS")) {
                    writeCsvHeader(csvWriter);
                    writeCsvRow(csvWriter, qrcodoscanlog);
                }
            }

        } catch (SQLException | NamingException | IOException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }

        return qrcodoscanlog;
    }

    // 選択された複数の読取り記録をまとめてCSV出力する。
    public boolean downloadSelected(String[] selectedIds) {
        if (selectedIds == null || selectedIds.length == 0) {
            return false;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String currentDateAndTime = sdf.format(new Date());
        String fileName = "QR_" + currentDateAndTime + "_selectALL.csv";
        String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName;

        //<!-- UM425QA-KIR915W -->
        //<!-- DESKTOP-KBUH9GC -->
        //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->

        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- String filePath = "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName; -->

        try (PrintWriter csvWriter = new PrintWriter(filePath, "Shift-JIS")) {
            writeCsvHeader(csvWriter);

            for (String id : selectedIds) {
                try {
                    writeOneCsvRow(Integer.parseInt(id), csvWriter);
                } catch (NumberFormatException e) {
                    System.err.println("ERROR : ID変換エラー = " + id);
                }
            }

            return true;

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    // 既存互換用。指定IDの1件分を受け取ったPrintWriterへ追記する。
    public void downloadOne_All(int id, PrintWriter csvWriter) {
        writeOneCsvRow(id, csvWriter);
    }

    // 指定IDの読取り記録を1行分CSVへ追記する。
    private void writeOneCsvRow(int id, PrintWriter csvWriter) {
        try {
            this.getConnection();
            ps = db.prepareStatement("SELECT * FROM qrlogs WHERE id=?");
            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {
                writeCsvRow(csvWriter, toQrcodoscanlog(rs));
            }
        } catch (SQLException | NamingException e) {
            e.printStackTrace();
        } finally {
            this.disconnect();
        }
    }

    // 品番に区切り文字が含まれる場合、ファイル名に使う先頭部分だけ取り出す。
    private String extractPartNumber(String partnumber) {
        if (partnumber == null) {
            return "";
        }

        int idx = partnumber.indexOf("/");
        if (idx >= 0) {
            return partnumber.substring(0, idx);
        }

        return partnumber;
    }

    // CSVファイル名を現在日時と品番から生成する。
    private String generateFileName(String partnumber) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String currentDateAndTime = sdf.format(new Date());

        return "QR_" + currentDateAndTime + "_" + partnumber + ".csv";
    }

    // ResultSetの1行をQrcodoscanlogへ詰め替える。DBカラムとModel項目の対応をここに集約する。
    private Qrcodoscanlog toQrcodoscanlog(ResultSet rs) throws SQLException {
        return new Qrcodoscanlog(
                rs.getInt("id"),
                rs.getDate("recorddate"),
                rs.getTime("recordtime"),
                rs.getString("department"),
                rs.getString("name"),
                rs.getString("qrcodo"),
                rs.getString("partnumber"),
                rs.getInt("quantity"),
                rs.getString("inventorymanagementclassification"),
                rs.getString("identificationnumber"),
                rs.getString("workitem"),
                rs.getString("workstatus")
        );
    }

    // 一覧画面と同じ列順でCSVヘッダーを出力する。
    private void writeCsvHeader(PrintWriter csvWriter) {
        csvWriter.println("記録日,記録時間,部署,名前(担当者),QRCode情報,品番,個数,在庫管理区分,登録No.,作業項目,作業状態");
    }

    // 読取り記録1行分をCSVへ出力する。
    private void writeCsvRow(PrintWriter csvWriter, Qrcodoscanlog log) {
        csvWriter.println(
                toCsvValue(String.valueOf(log.getRecorddate())) + ","
                        + toCsvValue(String.valueOf(log.getRecordtime())) + ","
                        + toCsvValue(log.getDepartment()) + ","
                        + toCsvValue(log.getName()) + ","
                        + toCsvValue(log.getQrcodo()) + ","
                        + toCsvValue(log.getPartnumber()) + ","
                        + log.getQuantity() + ","
                        + toCsvValue(log.getInventorymanagementclassification()) + ","
                        + toCsvValue(log.getIdentificationnumber()) + ","
                        + toCsvValue(log.getWorkitem()) + ","
                        + toCsvValue(log.getWorkstatus())
        );
    }

    // CSVで崩れやすいカンマ、ダブルクォート、改行を安全にエスケープする。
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

