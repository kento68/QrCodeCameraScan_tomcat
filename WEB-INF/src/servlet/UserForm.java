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

import dao.UserDAO;
import model.User;

@WebServlet("/UserForm")
public class UserForm extends HttpServlet {
	private static final long serialVersionUID = 1L;
	UserDAO dao=new UserDAO();
	
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String action=request.getParameter("action");

		if(action != null && action.equals("update")){
			User user=dao.findOne(Integer.parseInt(request.getParameter("id")));
			request.setAttribute("user", user);
			request.setAttribute("msg", "項目を編集してください。");
		}
		List<User> list=dao.findAll();
		request.setAttribute("list", list);

	    // セッションスコープからユーザー情報を取得
	    HttpSession session = request.getSession();
	    User loginUser = (User) session.getAttribute("loginUser");
	   
	    // フォワード
	    RequestDispatcher rd= request.getRequestDispatcher("/WEB-INF/view/userform.jsp");
	    rd.forward(request, response);
	    	
	    }
	
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

	    request.setCharacterEncoding("UTF-8");
	    response.setContentType("text/html;charset=UTF-8");

		String department=request.getParameter("department");
		String name=request.getParameter("name");
		String pin=request.getParameter("pin");
		
		String id=request.getParameter("id");
		
		if (id != null && !id.isEmpty()) {
			dao.updateOne(new User(Integer.parseInt(id),department,name,pin));
			request.setAttribute("msg","1件更新しました。");
		}else{
			dao.insertOne(new User(department,name,pin));
			request.setAttribute("msg","1件登録しました。");
		}
		doGet(request,response);
	}
}
