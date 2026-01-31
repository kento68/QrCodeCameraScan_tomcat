package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.QrcodoscanlogDAO;
import model.User;


@WebServlet("/Qrcodoscanloglist")
public class Qrcodoscanloglist extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private QrcodoscanlogDAO dao = new QrcodoscanlogDAO();

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    	QrcodoscanlogDAO dao=new QrcodoscanlogDAO();
		String action=request.getParameter("action");
		String searchKeyword = request.getParameter("searchKeyword"); // 検索キーワードを取得
		List<model.Qrcodoscanlog> list;
		
		// セッションスコープからユーザー情報を取得
        HttpSession session = request.getSession();
        User loginUser = (User) session.getAttribute("loginUser");
        
		// 検索処理
		if (searchKeyword != null && !searchKeyword.isEmpty()) {
			list = dao.searchOne(searchKeyword); // DAOで検索を実行
		} else {
			list = dao.findAll(); // 検索キーワードが指定されていない場合は全件取得
		}
		
		if(action != null && action.equals("delete")){
			dao.deleteOne(Integer.parseInt(request.getParameter("id")));
			request.setAttribute("msg", "1件削除しました。");
		}else if(action != null && action.equals("download")){
			dao.downloadOne(Integer.parseInt(request.getParameter("id")));
			request.setAttribute("msg", "項目をダウンロードしました。");
		}
		
		request.setAttribute("list", list);
	    RequestDispatcher rd= request.getRequestDispatcher("/WEB-INF/view/qrcodoscanloglist.jsp");
	    rd.forward(request, response);
	}

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String transition = request.getParameter("transition");
        String action = request.getParameter("action");
        String[] selectedIds = request.getParameterValues("selectedIds");

        // ===== デバッグ =====
        if (selectedIds != null) {
            System.out.println("選択ID: " + String.join(",", selectedIds));
        }

        try {
            // ===== 削除処理 =====
            if ("deleteSelected".equals(action) && selectedIds != null) {
                for (String id : selectedIds) {
                    dao.deleteOne(Integer.parseInt(id));
                }
                request.setAttribute("msg", selectedIds.length + "件削除しました。");
        
            } else if ("downloadSelected".equals(action)) {

                // CSVダウンロード処理
                SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
                String currentDateAndTime = sdf.format(new Date());
                String fileName = "QR_" + currentDateAndTime  + "_selectALL" + ".csv";
                String filePath =  "/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/" + fileName;

              //<!-- UM425QA-KIR915W -->
				//<!-- DESKTOP-KBUH9GC -->
				//<!-- PrintWriter csvWriter = new PrintWriter("E:\\Program Files/"+ fileName, "Shift-JIS"); -->

				//<!-- Raspberry Pi(192.168.10.103 ) -->
				//<!-- Raspberry Pi(192.168.10.118 ) -->
			    //<!-- PrintWriter csvWriter = new PrintWriter("/var/samba/Data_Transfer/QrCodeCameraScan_tomcat/Download_Files/"+ fileName, "Shift-JIS"); -->
                
                try (PrintWriter csvWriter = new PrintWriter(filePath, "Shift-JIS")) {
                    // ヘッダー行
                    csvWriter.println("記録日,記録時間,部署,名前(担当者),QRCode情報,品番,個数,在庫管理区分,登録No.");

                    // 選択されたIDごとのデータをCSVに追加
                    for (String id : selectedIds) {
                        dao.downloadOne_All(Integer.parseInt(id), csvWriter);
                    }

                    request.setAttribute("msg", selectedIds.length + "件ダウンロードしました。");

                } catch (Exception e) {
                    e.printStackTrace();
                    request.setAttribute("err", "CSV出力中にエラーが発生しました。");
                }
            }

            // ===== 一覧取得 =====
            List<model.Qrcodoscanlog> list = dao.findAll();
            request.setAttribute("list", list);

            // ===== JSPへ遷移 =====
            RequestDispatcher rd =
                request.getRequestDispatcher("/WEB-INF/view/qrcodoscanloglist.jsp");
            rd.forward(request, response);

        } catch (Exception e) {
            e.printStackTrace();
            throw new ServletException(e);
        }
    }
}