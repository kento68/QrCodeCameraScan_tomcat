package servlet;

import java.io.IOException;
import java.sql.SQLException;

import javax.naming.NamingException;
import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.QrcodoscanDAO;
import dao.UserDAO;
import model.UserInfo;

@WebServlet("/Qrcodoscan")
public class Qrcodoscan extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private UserDAO userDao = new UserDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {


        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        // 画面側のfetch処理が文字化けせず応答コードを判定できるよう、レスポンス形式を明示する。
        response.setContentType("text/plain; charset=UTF-8");

        HttpSession session = request.getSession();
        QrcodoscanDAO dao = new QrcodoscanDAO();

        String qrcodo = request.getParameter("qrcodo");
        String worktype = request.getParameter("worktype");
        String mode = request.getParameter("mode");
        String savedWork = request.getParameter("savedWork");

        System.out.println("DEBUG : Qrcodoscan qrcodo = " + qrcodo);
        System.out.println("DEBUG : Qrcodoscan mode = " + mode);
        System.out.println("DEBUG : Qrcodoscan worktype = " + worktype);
        System.out.println("DEBUG : Qrcodoscan savedWork = " + savedWork);

        /* ===============================
           セッション維持用の軽量通信
           画面を開いたまま追加登録を待つ場合に、Tomcatのsessionタイムアウトで
           loginUserが消えることを防ぐ。DB登録は行わず、ログイン状態だけを確認する。
        =============================== */
        if ("keepalive".equals(mode)) {

            UserInfo loginUser = (UserInfo) session.getAttribute("loginUser");

            if (loginUser == null) {
                System.out.println("DEBUG : Qrcodoscan keepalive = session timeout");
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("SESSION_TIMEOUT");
                return;
            }

            System.out.println("DEBUG : Qrcodoscan keepalive = ok");
            response.getWriter().write("KEEPALIVE_OK");
            return;
        }

        /* ===============================
           停止ボタン（即時処理）
        =============================== */
        if ("stop".equals(mode)) {

        	UserInfo loginUser = (UserInfo) session.getAttribute("loginUser");

            if(loginUser == null){
                System.out.println("DEBUG : Qrcodoscan validation = login required");
                // セッション切れ時に本文なしで返すと画面側が「不明レスポンス」になるため、判定用コードを返す。
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("SESSION_TIMEOUT");
                return;
            }

            String department = loginUser.getDepartment();
            String name = loginUser.getName();
            String workitem = getWorkitemFromSessionOrRequest(session, savedWork);

            // ★ 停止を記録（流れ維持）
            try {
				dao.insertStatusLog("STOP", department, name, workitem, "停止");
			} catch (Exception e) {
				// TODO 自動生成された catch ブロック
				e.printStackTrace();
			}

            session.setAttribute("stopMode", true);

            response.getWriter().write("STOP_OK");
            return;
        }

        if (qrcodo == null || qrcodo.isEmpty()) {
            System.out.println("DEBUG : Qrcodoscan validation = qrcodo empty");
            // QR未読取または空送信を画面側で明確に案内できるよう、判定用コードを返す。
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("QR_EMPTY");
            return;
        }

        try {

            /* ===============================
               ログインQR
            =============================== */
            if(qrcodo.matches("^\\d{3}$")){

            	UserInfo user = userDao.findByPin(qrcodo);

                if(user == null){
                    System.out.println("DEBUG : Qrcodoscan login result = user not found");
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("USER_NG");
                    return;
                }

                UserInfo currentUser = (UserInfo) session.getAttribute("loginUser");

                if(currentUser == null){
                    System.out.println("DEBUG : Qrcodoscan login mode = first login");
                    // 初回ログイン
                    session.setAttribute("loginStartFlag", true);
                    session.setAttribute("alreadyLogged", true);
                }
                else if(currentUser.getId() != user.getId()){
                    System.out.println("DEBUG : Qrcodoscan login mode = user switch");
                    // 別ユーザー
                    session.removeAttribute("alreadyLogged");
                    session.removeAttribute("loginStartFlag");
                    session.removeAttribute("currentWork");
                    session.removeAttribute("stopMode");

                    session.setAttribute("loginStartFlag", true);
                    session.setAttribute("alreadyLogged", true);
                }
                else{
                    System.out.println("DEBUG : Qrcodoscan login mode = same user");
                    // 同じユーザー再ログイン
                	session.removeAttribute("currentWork");   // 作業リセット（重要）
                    session.removeAttribute("stopMode");      // 念のため

                    session.setAttribute("loginStartFlag", true);
                }

                session.setAttribute("loginUser", user);

                response.getWriter().write("LOGIN_OK");
                return;
            }

            /* ===============================
               ログインチェック
            =============================== */
            UserInfo loginUser = (UserInfo) session.getAttribute("loginUser");

            if(loginUser == null){
                System.out.println("DEBUG : Qrcodoscan validation = login required");
                // 追加登録までの待機時間が長くセッションが切れた場合も、画面側で再ログイン案内を出せるようにする。
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("SESSION_TIMEOUT");
                return;
            }

            String department = loginUser.getDepartment();
            String name = loginUser.getName();

            /* ===============================
               再開処理
            =============================== */
            Boolean stopMode = (Boolean) session.getAttribute("stopMode");

            if(stopMode != null && stopMode){
                String workitem = getWorkitemFromSessionOrRequest(session, savedWork);

                dao.insertOne(qrcodo, department, name, workitem, "再開");

                session.removeAttribute("stopMode");
                session.removeAttribute("currentWork");
                
                response.getWriter().write("STOP_INSERT");
                // データ取込時のCSV自動出力は停止する。
                // CSV出力処理本体は残し、必要になった場合は下記呼び出しを戻す。
                // startLatestCsvExportAsync();
                return;
            }

            /* ===============================
               開始処理（初回のみ）
            =============================== */
            Boolean loginStartFlag = (Boolean) session.getAttribute("loginStartFlag");

            if(loginStartFlag != null && loginStartFlag){
                String workitem = resolveWorkitem(worktype, session, savedWork);

                dao.insertOne(qrcodo, department, name, workitem, "開始");
                session.setAttribute("currentWork", workitem);

                session.removeAttribute("loginStartFlag");
                
                response.getWriter().write("START_INSERT");
                // データ取込時のCSV自動出力は停止する。
                // CSV出力処理本体は残し、必要になった場合は下記呼び出しを戻す。
                // startLatestCsvExportAsync();
                return;
            }

            /* ===============================
               作業種類
            =============================== */
            String workitem = null;
            String workstatus = "作業中";

            if("molding".equals(worktype)){
                workitem = "成形";
            }
            else if("assembly".equals(worktype)){
                workitem = "組立";
            }
            else if("inspection".equals(worktype)){
                workitem = "検査";
            }
            else if("moldchange".equals(worktype)){
                workitem = "型替";
            }
            else if("confirm".equals(worktype)){

                workitem = (String)session.getAttribute("currentWork");

                if(workitem == null){
                    workitem = savedWork;
                }

                if(workitem == null || workitem.trim().isEmpty()){
                    System.out.println("DEBUG : Qrcodoscan validation = work item not selected");
                    // sessionとlocalStorageの両方で作業種別が取得できない場合はDB登録せず、画面側へ選択漏れを通知する。
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write("WORK_NOT_SELECTED");
                    return;
                }

            }

            // ★ 作業保持
            if(workitem != null && !"confirm".equals(worktype)){
                session.setAttribute("currentWork", workitem);
            }

            /* ===============================
               通常登録
            =============================== */
            dao.insertOne(qrcodo, department, name, workitem, workstatus);

            response.getWriter().write("INSERT_OK");
            // データ取込時のCSV自動出力は停止する。
            // CSV出力処理本体は残し、必要になった場合は下記呼び出しを戻す。
            // startLatestCsvExportAsync();

        } catch (Exception e) {
            e.printStackTrace();
            // 例外時も本文なしの500にせず、画面側が業務メッセージへ変換できる応答コードを返す。
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("SERVER_ERROR");
        }
    }

    /**
     * workitemへ保存する作業名をworktype、session、画面保持値の順で取得する。
     *
     * workitemには成形、組立、検査、型替などの選択作業を保存し、
     * 開始、停止、作業中などの状態はworkstatusへ保存する。
     *
     * @param worktype 画面の作業ボタンから送信された作業種別
     * @param session 現在のログインユーザーに紐づくセッション
     * @param savedWork 画面のlocalStorageから送信された保持中作業名
     * @return 成形、組立、検査、型替など、workitemへ保存する作業名
     */
    private String resolveWorkitem(String worktype, HttpSession session, String savedWork) {
        if ("molding".equals(worktype)) {
            return "成形";
        }
        if ("assembly".equals(worktype)) {
            return "組立";
        }
        if ("inspection".equals(worktype)) {
            return "検査";
        }
        if ("moldchange".equals(worktype)) {
            return "型替";
        }

        return getWorkitemFromSessionOrRequest(session, savedWork);
    }

    /**
     * sessionまたは画面保持値からworkitemへ保存する作業名を取得する。
     *
     * 停止ボタンはQR送信と別経路で呼ばれるため、worktypeが送信されない。
     * そのため、直前に選択された作業をsessionまたはsavedWorkから補完する。
     *
     * @param session 現在のログインユーザーに紐づくセッション
     * @param savedWork 画面のlocalStorageから送信された保持中作業名
     * @return workitemへ保存する作業名。取得できない場合は空文字
     */
    private String getWorkitemFromSessionOrRequest(HttpSession session, String savedWork) {
        String workitem = (String) session.getAttribute("currentWork");

        if (workitem == null || workitem.trim().isEmpty()) {
            workitem = savedWork;
        }

        return workitem == null ? "" : workitem.trim();
    }

    /**
     * QR登録後のCSV出力を別スレッドで行う。
     *
     * 画面への登録完了応答は先に返しているため、CSV出力で失敗しても
     * 作業者の画面が「登録中...」のまま止まらないよう、このメソッド内で例外を吸収してログへ残す。
     */
    private void startLatestCsvExportAsync() {
        Thread exportThread = new Thread(() -> {
            try {
                // リクエスト処理で使用したDAOとは分け、別スレッド側で新しいDAOを生成して接続状態の混在を防ぐ。
                new QrcodoscanDAO().downloadAll();
            } catch (Exception e) {
                System.out.println("DEBUG : Qrcodoscan csv export failed");
                e.printStackTrace();
            }
        }, "QrcodoscanCsvExport");

        // CSV出力待ちでTomcat停止が引っ掛からないよう、補助スレッドとして起動する。
        exportThread.setDaemon(true);
        exportThread.start();
    }
     
    /**
     * GETアクセスされた場合はPOSTへ回す（保険）
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
    	RequestDispatcher rd= request.getRequestDispatcher("/index.jsp");
		
        rd.forward(request, response);
    }
}
