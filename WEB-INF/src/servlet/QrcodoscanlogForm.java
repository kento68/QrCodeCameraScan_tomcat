package servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.QrcodoscanlogDAO;
import model.Qrcodoscanlog;
import model.User;

@WebServlet("/QrcodoscanlogForm")
public class QrcodoscanlogForm extends HttpServlet {
	private static final long serialVersionUID = 1L;
	QrcodoscanlogDAO dao=new QrcodoscanlogDAO();
	
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String action=request.getParameter("action");

		if(action != null && action.equals("update")){
			model.Qrcodoscanlog qrcodoscanlog=dao.findOne(Integer.parseInt(request.getParameter("id")));
			request.setAttribute("qrcodoscanlog", qrcodoscanlog);
			request.setAttribute("msg", "項目を編集してください。");
		}
		
		List<model.Qrcodoscanlog> list=dao.findAll();
		request.setAttribute("list", list);

	    // セッションスコープからユーザー情報を取得
	    HttpSession session = request.getSession();
	    User loginUser = (User) session.getAttribute("loginUser");
	   
	    // フォワード
	    RequestDispatcher rd= request.getRequestDispatcher("/WEB-INF/view/qrcodoscanlogform.jsp");
	    rd.forward(request, response);
	    	
	    }
	
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

	    request.setCharacterEncoding("UTF-8");
	    response.setContentType("text/html;charset=UTF-8");
	    
		String recorddate=request.getParameter("recorddate");
		String recordtime=request.getParameter("recordtime");
		String department=request.getParameter("department");
		String name=request.getParameter("name");
		String qrcodo=request.getParameter("qrcodo");
		String partnumber=request.getParameter("partnumber");
		String quantity=request.getParameter("quantity");
		String inventorymanagementclassification=request.getParameter("inventorymanagementclassification");
		String identificationnumber=request.getParameter("identificationnumber");
		
		String id=request.getParameter("id");
		
		String recorddateSql = recorddate.replace("/", "-");
		java.sql.Date sqlDate = java.sql.Date.valueOf(recorddateSql);
		java.sql.Time sqlTime = java.sql.Time.valueOf(recordtime);   // "HH:mm:ss"
		
		if (id != null && !id.isEmpty()) {
			dao.updateOne(new Qrcodoscanlog(Integer.parseInt(id),sqlDate,sqlTime,department,name,
					qrcodo,partnumber,Integer.parseInt(quantity),inventorymanagementclassification,identificationnumber));
			request.setAttribute("msg","1件更新しました。");
		}
		
		doGet(request,response);
	}
}
