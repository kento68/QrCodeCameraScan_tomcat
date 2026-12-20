package servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.QrcodoscanlogDAO;
import model.Qrcodoscanlog;
import util.FormValueNormalizer;

/*
 * 読取り記録一覧画面用Servlet。
 * 一覧表示、検索、ページ移動、表示件数変更、削除、CSV出力を担当する。
 * Tomcat9環境のため、Servlet APIはjavax.servlet.*を使用する。
 */
@WebServlet("/Qrcodoscanloglist")
public class Qrcodoscanloglist extends HttpServlet {
    private static final long serialVersionUID = 1L;

    // 初期表示件数。作業者が画面を開いた直後は25件だけ取得し、一覧の表示負荷を抑える。
    private static final int DEFAULT_PAGE_SIZE = 25;

    // 一覧画面で選択できる表示件数。想定外の値が送られても、この値以外は25件に戻す。
    private static final int[] ALLOWED_PAGE_SIZES = {25, 50, 100};

    private final QrcodoscanlogDAO dao = new QrcodoscanlogDAO();

    /*
     * GETは一覧表示、検索、単件削除、単件CSV出力を扱う。
     * page / pageSize / searchKeywordを受け取り、検索中や操作後も表示条件を維持する。
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        String id = request.getParameter("id");
        String searchKeyword = FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        int pageSize = parsePageSize(request.getParameter("pageSize"));
        int page = parsePage(request.getParameter("page"));

        System.out.println("DEBUG : Qrcodoscanloglist doGet action = " + action);
        System.out.println("DEBUG : Qrcodoscanloglist doGet id = " + id);
        System.out.println("DEBUG : Qrcodoscanloglist doGet searchKeyword = " + searchKeyword);
        System.out.println("DEBUG : Qrcodoscanloglist doGet page = " + page);
        System.out.println("DEBUG : Qrcodoscanloglist doGet pageSize = " + pageSize);

        if ("delete".equals(action)) {
            deleteOne(request, id);
        } else if ("download".equals(action)) {
            downloadOne(request, id);
        }

        showPagedList(request, response, searchKeyword, page, pageSize);
    }

    /*
     * POSTは選択削除と選択CSV出力を扱う。
     * 操作後も検索条件、ページ番号、表示件数を維持して一覧へ戻す。
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        String[] selectedIds = request.getParameterValues("selectedIds");
        String searchKeyword = FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        int pageSize = parsePageSize(request.getParameter("pageSize"));
        int page = parsePage(request.getParameter("page"));

        System.out.println("DEBUG : Qrcodoscanloglist doPost action = " + action);
        System.out.println("DEBUG : Qrcodoscanloglist doPost selected count = " + getSelectedCount(selectedIds));
        System.out.println("DEBUG : Qrcodoscanloglist doPost searchKeyword = " + searchKeyword);
        System.out.println("DEBUG : Qrcodoscanloglist doPost page = " + page);
        System.out.println("DEBUG : Qrcodoscanloglist doPost pageSize = " + pageSize);

        try {
            if ("deleteSelected".equals(action)) {
                deleteSelectedLogs(selectedIds);
                request.setAttribute("msg", getSelectedCount(selectedIds) + "件削除しました。");

            } else if ("downloadSelected".equals(action)) {
                downloadSelectedLogs(request, selectedIds);
            }

        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("err", "処理中にエラーが発生しました。");
        }

        showPagedList(request, response, searchKeyword, page, pageSize);
    }

    // 単件削除を行う。IDが不正な場合は削除せず、画面へエラーを返す。
    private void deleteOne(HttpServletRequest request, String id) {
        if (id == null || id.isEmpty()) {
            request.setAttribute("err", "削除対象のIDが未指定です。");
            return;
        }

        try {
            dao.deleteOne(Integer.parseInt(id));
            request.setAttribute("msg", "1件削除しました。");
        } catch (NumberFormatException e) {
            request.setAttribute("err", "削除対象のIDが不正です。");
        }
    }

    // 単件CSV出力を行う。出力後も一覧条件を維持するため、画面遷移はshowPagedListへ任せる。
    private void downloadOne(HttpServletRequest request, String id) {
        if (id == null || id.isEmpty()) {
            request.setAttribute("err", "CSV出力対象のIDが未指定です。");
            return;
        }

        try {
            dao.downloadOne(Integer.parseInt(id));
            request.setAttribute("msg", "1件ダウンロードしました。");
        } catch (NumberFormatException e) {
            request.setAttribute("err", "CSV出力対象のIDが不正です。");
        }
    }

    // 選択CSV出力を行う。未選択時はDAOへ渡さず、作業者へ選択漏れを案内する。
    private void downloadSelectedLogs(HttpServletRequest request, String[] selectedIds) {
        if (selectedIds == null || selectedIds.length == 0) {
            request.setAttribute("err", "CSV出力する項目を選択してください。");
        } else if (dao.downloadSelected(selectedIds)) {
            request.setAttribute("msg", selectedIds.length + "件ダウンロードしました。");
        } else {
            request.setAttribute("err", "CSV出力中にエラーが発生しました。");
        }
    }

    /*
     * 一覧表示をページ単位で行う。
     * DBから全件を取得せず、表示に必要な件数だけ取得して画面の重さを抑える。
     */
    private void showPagedList(HttpServletRequest request, HttpServletResponse response,
            String searchKeyword, int page, int pageSize) throws ServletException, IOException {

        int totalCount = searchKeyword.isEmpty()
                ? dao.countAll()
                : dao.countSearch(searchKeyword);

        int totalPages = calculateTotalPages(totalCount, pageSize);
        int currentPage = normalizePage(page, totalPages);
        int offset = (currentPage - 1) * pageSize;

        List<Qrcodoscanlog> list = searchKeyword.isEmpty()
                ? dao.findPage(offset, pageSize)
                : dao.searchPage(searchKeyword, offset, pageSize);

        request.setAttribute("list", list);
        request.setAttribute("searchKeyword", searchKeyword);
        request.setAttribute("pageSize", pageSize);
        request.setAttribute("pageSizeOptions", ALLOWED_PAGE_SIZES);
        request.setAttribute("currentPage", currentPage);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalCount", totalCount);

        RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/qrcodoscanloglist.jsp");
        rd.forward(request, response);
    }

    // pageSizeは25/50/100のみ許可し、不正値や未指定時は25件に戻す。
    private int parsePageSize(String pageSizeValue) {
        int pageSize = DEFAULT_PAGE_SIZE;

        try {
            pageSize = Integer.parseInt(pageSizeValue);
        } catch (NumberFormatException e) {
            return DEFAULT_PAGE_SIZE;
        }

        for (int allowed : ALLOWED_PAGE_SIZES) {
            if (pageSize == allowed) {
                return pageSize;
            }
        }

        return DEFAULT_PAGE_SIZE;
    }

    // pageは1以上のみ許可する。未指定や不正値は1ページ目として扱う。
    private int parsePage(String pageValue) {
        try {
            int page = Integer.parseInt(pageValue);
            return page < 1 ? 1 : page;
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    // 0件でも「1 / 1ページ」と表示できるよう、最小ページ数は1にする。
    private int calculateTotalPages(int totalCount, int pageSize) {
        if (totalCount <= 0) {
            return 1;
        }

        return (int) Math.ceil((double) totalCount / pageSize);
    }

    // 削除後などで指定ページが最終ページを超えた場合は、存在する最終ページへ戻す。
    private int normalizePage(int page, int totalPages) {
        if (page < 1) {
            return 1;
        }

        return Math.min(page, totalPages);
    }

    // 複数削除は選択IDごとに数値変換してからDAOへ渡す。不正IDはログへ残して処理を継続する。
    private void deleteSelectedLogs(String[] selectedIds) {
        if (selectedIds == null) {
            return;
        }

        for (String idStr : selectedIds) {
            try {
                dao.deleteOne(Integer.parseInt(idStr));
            } catch (NumberFormatException e) {
                System.err.println("ERROR : ID変換エラー = " + idStr);
            }
        }
    }

    // メッセージ表示用に、未選択時も0件として扱う。
    private int getSelectedCount(String[] selectedIds) {
        return selectedIds == null ? 0 : selectedIds.length;
    }
}
