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

@WebServlet("/UserList")
public class UserList extends HttpServlet {
	private static final long serialVersionUID = 1L;
	UserDAO dao=new UserDAO();
	
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		
		String action=request.getParameter("action");
		String searchKeyword = request.getParameter("searchKeyword"); // 検索キーワードを取得
		List<User> list;
		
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
		}
		
		request.setAttribute("list", list);
	    RequestDispatcher rd= request.getRequestDispatcher("/WEB-INF/view/userlist.jsp");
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
            }

            // ===== 一覧取得 =====
            List<User> list = dao.findAll();
            request.setAttribute("list", list);

            // ===== JSPへ遷移 =====
            RequestDispatcher rd =
                request.getRequestDispatcher("/WEB-INF/view/userlist.jsp");
            rd.forward(request, response);

        } catch (Exception e) {
            e.printStackTrace();
            throw new ServletException(e);
        }
    }
}
