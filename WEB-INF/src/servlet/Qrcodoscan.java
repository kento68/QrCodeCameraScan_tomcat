package servlet;

import java.io.IOException;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.QrcodoscanDAO;
import dao.UserDAO;
import model.User;

@WebServlet("/Qrcodoscan")
public class Qrcodoscan extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private UserDAO userDao = new UserDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        // QRコード取得（1回だけ）
        String qrcodo = request.getParameter("qrcodo");

        System.out.println("QR受信: " + qrcodo);

        if (qrcodo == null || qrcodo.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            /* =====================
             * ログインQR（3桁）
             * ===================== */
        	if (qrcodo.matches("^\\d{3}$")) {

        	    User user = userDao.findByPin(qrcodo);
        	    
        	    System.out.println("user受信: " + user);

        	    // ★ 未登録の場合のみ
        	    if (user == null) {
        	        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        	        response.getWriter().write("USER_NG");
        	        return;
        	    }

        	    // ★ 登録済み
        	    request.getSession().setAttribute("loginUser", user);
        	    response.getWriter().write("LOGIN_OK");
        	    return;
        	}

            /* =====================
             * 通常QR登録
             * ===================== */
            QrcodoscanDAO dao = new QrcodoscanDAO();
            HttpSession session = request.getSession();
            
            User loginUser = (User) request.getSession().getAttribute("loginUser");
            
            if (loginUser == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            String department = loginUser.getDepartment();
            String name = loginUser.getName();

            dao.insertOne(qrcodo, department, name);
            dao.downloadAll();

            response.getWriter().write("INSERT_OK");

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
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
