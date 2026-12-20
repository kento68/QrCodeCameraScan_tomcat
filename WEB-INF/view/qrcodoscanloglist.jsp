<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>

<%!
    // ------------------------------------------------------------
    // 処理概要：画面表示値をHTMLエスケープする
    // 目的　　：DB値や検索条件がHTMLとして解釈され、画面崩れやXSSにつながることを防止する
    // 注意点　：表示前にFormValueNormalizer.normalizeForDisplay()で空白などを整えたうえでエスケープする
    // ------------------------------------------------------------
    private String h(String value) {
        if (value == null) {
            return "";
        }
        String displayValue = util.FormValueNormalizer.normalizeForDisplay(value);
        return displayValue.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // 日付・時刻・数量などObject型の値を表示用文字列へ変換する
    private String h(Object value) {
        return value == null ? "" : h(String.valueOf(value));
    }
%>

<%
    // ------------------------------------------------------------
    // 処理概要：Qrcodoscanloglist Servletから渡された一覧データを受け取る
    // 目的　　：request属性が未設定の場合でもJSP表示時にNullPointerExceptionを出さない
    // 注意点　：listはqrlogsテーブルの検索結果または全件一覧として使用する
    // ------------------------------------------------------------
    List<Qrcodoscanlog> list = (List<Qrcodoscanlog>) request.getAttribute("list");
    if (list == null) {
        list = new ArrayList<Qrcodoscanlog>();
    }

    // Servletまたはsessionからメッセージを取得する。session側は一度表示したら削除する。
    String err = (String) request.getAttribute("err");
    if (err == null) {
        err = (String) session.getAttribute("err");
    }

    String msg = (String) request.getAttribute("msg");
    if (msg == null) {
        msg = (String) session.getAttribute("msg");
    }

    session.removeAttribute("err");
    session.removeAttribute("msg");

    // ------------------------------------------------------------
    // 処理概要：ログインユーザー情報をセッションから取得する
    // 目的　　：ヘッダーに現在のログインユーザー名を表示する
    // 注意点　：qrCodeCameraScanではQrcodoscan Servletがmodel.UserInfoをsessionへ保存する
    // ------------------------------------------------------------
    UserInfo loginUser = (UserInfo) session.getAttribute("loginUser");

    // 検索後も検索欄へ入力値を戻し、作業者が現在の絞り込み条件を確認できるようにする
    String searchKeyword = (String) request.getAttribute("searchKeyword");
    if (searchKeyword == null) {
        searchKeyword = request.getParameter("searchKeyword");
    }
    if (searchKeyword == null) {
        searchKeyword = "";
    }

    // ------------------------------------------------------------
    // 処理概要：ページング表示に必要な値をServletから受け取る
    // 目的　　：初期25件表示、表示件数変更、ページ移動、検索条件維持を行う
    // 注意点　：Servlet側で必ず初期値を設定するが、JSP単体表示時のnullも考慮する
    // ------------------------------------------------------------
    Integer pageSizeObj = (Integer) request.getAttribute("pageSize");
    Integer currentPageObj = (Integer) request.getAttribute("currentPage");
    Integer totalPagesObj = (Integer) request.getAttribute("totalPages");
    Integer totalCountObj = (Integer) request.getAttribute("totalCount");

    int pageSize = pageSizeObj == null ? 25 : pageSizeObj.intValue();
    int currentPage = currentPageObj == null ? 1 : currentPageObj.intValue();
    int totalPages = totalPagesObj == null ? 1 : totalPagesObj.intValue();
    int totalCount = totalCountObj == null ? list.size() : totalCountObj.intValue();

    String encodedSearchKeyword = java.net.URLEncoder.encode(searchKeyword, "UTF-8");
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">

<!-- Bootstrap Icons：検索、CSV、削除、更新などの操作ボタンをアイコン付きで表示する -->
<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
<!-- Bootstrap：既存画面のbtn、table、alertなどの見た目を維持する -->
<link rel="stylesheet" href="https://maxcdn.bootstrapcdn.com/bootstrap/4.0.0-beta/css/bootstrap.min.css" crossorigin="anonymous">
<!-- 共通CSS：ヘッダー、フッター、メッセージ表示を既存画面と合わせる -->
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/app-common.css">

<title>QR CodeCameraScan</title>
</head>

<body>
<header>
    <ul>
        <!-- セッションのログインユーザー名を表示し、現場端末で誰が作業中か分かるようにする -->
        <% if (loginUser != null) { %>
            <li class="contact"><%= h(loginUser.getName()) %>:ログイン中</li>
        <% } else { %>
            <li class="contact">localuser:ログイン中</li>
        <% } %>
    </ul>
</header>

<div class="container-fluid list-page-container">

    <% if (err != null) { %>
        <div class="alert alert-danger d-flex align-items-start" role="alert">
            <i class="bi bi-info-circle-fill custom-alert-icon"></i>
            <div class="custom-alert-text"><%= h(err) %></div>
        </div>
    <% } %>

    <% if (msg != null) { %>
        <div class="alert alert-success d-flex align-items-start" role="alert">
            <i class="bi bi-info-circle-fill custom-alert-icon"></i>
            <div class="custom-alert-text"><%= h(msg) %></div>
        </div>
    <% } %>

    <h4 class="list-page-title">読み取り履歴一覧</h4>

    <!--
        検索フォーム。
        form action：Qrcodoscanloglist Servlet
        method     ：GET
        parameter  ：searchKeyword
        検索方式   ：DAO側で複数カラムに対する部分一致LIKE検索を行う
    -->
    <div class="search-area">
        <form action="<%= request.getContextPath() %>/Qrcodoscanloglist" method="get">
            <!-- 検索時も現在の表示件数を維持し、検索結果は1ページ目から表示する -->
            <input type="hidden" name="page" value="1">

            <input type="text"
                   id="searchInput"
                   name="searchKeyword"
                   class="form-control search-input"
                   value="<%= h(searchKeyword) %>"
                   placeholder="記録日・記録時間・部署・名前・QRコード・品番・作業項目で検索">

            <!-- dailyMoldingWorkの一覧と同じく、検索条件の横で表示件数を変更できるようにする -->
            <label class="page-size-label" for="pageSize">表示件数</label>
            <select id="pageSize"
                    name="pageSize"
                    class="form-control page-size-select"
                    onchange="this.form.submit();">
                <option value="25" <%= pageSize == 25 ? "selected" : "" %>>25件</option>
                <option value="50" <%= pageSize == 50 ? "selected" : "" %>>50件</option>
                <option value="100" <%= pageSize == 100 ? "selected" : "" %>>100件</option>
            </select>

            <span class="pagination-status">
                表示件数 <%= pageSize %>件 / <%= currentPage %> / <%= totalPages %>ページ（全<%= totalCount %>件）
            </span>

            <button type="submit" class="btn btn-primary search-btn" onclick="normalizeSearchInput();">
                <i class="bi bi-search"></i>
                検索
            </button>
        </form>
    </div>

    <!--
        一覧操作フォーム。
        selectedIdsは、選択CSV出力・選択削除の対象IDとしてQrcodoscanloglist ServletへPOSTする。
    -->
    <!--
        表示件数・ページ移動エリア。
        表示件数を変更した場合は1ページ目へ戻し、検索条件は維持する。
        ◀ / ▶ は検索中でも同じ検索条件と表示件数を引き継ぐ。
    -->
    <div class="list-pager-area">
        <form action="<%= request.getContextPath() %>/Qrcodoscanloglist" method="get" class="list-page-size-form">
            <input type="hidden" name="searchKeyword" value="<%= h(searchKeyword) %>">
            <input type="hidden" name="page" value="1">

            <label for="pageSizeSelect" class="list-page-size-label">表示件数</label>
            <select id="pageSizeSelect"
                    name="pageSize"
                    class="form-control list-page-size-select"
                    onchange="this.form.submit();">
                <option value="25" <%= pageSize == 25 ? "selected" : "" %>>25件</option>
                <option value="50" <%= pageSize == 50 ? "selected" : "" %>>50件</option>
                <option value="100" <%= pageSize == 100 ? "selected" : "" %>>100件</option>
            </select>
        </form>

        <div class="list-page-status">
            <span>表示件数 <%= pageSize %>件 / <%= currentPage %> / <%= totalPages %>ページ（全<%= totalCount %>件）</span>
        </div>

        <div class="list-page-nav">
            <% if (currentPage > 1) { %>
                <a class="btn btn-outline-secondary btn-sm"
                   href="<%= request.getContextPath() %>/Qrcodoscanloglist?searchKeyword=<%= encodedSearchKeyword %>&pageSize=<%= pageSize %>&page=<%= currentPage - 1 %>">◀</a>
            <% } else { %>
                <span class="btn btn-outline-secondary btn-sm disabled">◀</span>
            <% } %>

            <% if (currentPage < totalPages) { %>
                <a class="btn btn-outline-secondary btn-sm"
                   href="<%= request.getContextPath() %>/Qrcodoscanloglist?searchKeyword=<%= encodedSearchKeyword %>&pageSize=<%= pageSize %>&page=<%= currentPage + 1 %>">▶</a>
            <% } else { %>
                <span class="btn btn-outline-secondary btn-sm disabled">▶</span>
            <% } %>
        </div>
    </div>

    <form action="<%= request.getContextPath() %>/Qrcodoscanloglist" method="post">
        <!-- 削除・CSV出力後も検索条件、ページ番号、表示件数を維持するためにhiddenで送信する -->
        <input type="hidden" name="searchKeyword" value="<%= h(searchKeyword) %>">
        <input type="hidden" name="pageSize" value="<%= pageSize %>">
        <input type="hidden" name="page" value="<%= currentPage %>">

        <div class="list-button-area">
            <button type="button"
                    class="btn btn-secondary list-action-btn"
                    onclick="location.href='<%= request.getContextPath() %>/Qrcodoscanloglist?searchKeyword=<%= encodedSearchKeyword %>&page=<%= currentPage %>&pageSize=<%= pageSize %>'">
                <i class="bi bi-arrow-clockwise"></i>
                一覧更新
            </button>

            <button type="submit"
                    name="action"
                    value="downloadSelected"
                    class="btn btn-success list-action-btn"
                    onclick="return confirmAndDisableSelected();">
                <i class="bi bi-filetype-csv"></i>
                選択項目 CSV
            </button>

            <button type="submit"
                    name="action"
                    value="deleteSelected"
                    class="btn btn-danger list-action-btn"
                    onclick="return confirmSelectedDelete();">
                <i class="bi bi-trash"></i>
                選択項目 削除
            </button>
        </div>

        <% if (!list.isEmpty()) { %>
            <div class="list-table-wrap">
                <table class="table table-bordered list-table">
                    <thead>
                        <tr>
                            <th class="check-cell">
                                <input type="checkbox" id="selectAll" onclick="toggleSelectAll(this)">
                            </th>
                            <th>記録日</th>
                            <th>記録時間</th>
                            <th>部署</th>
                            <th>名前(担当者)</th>
                            <th>QRコード情報</th>
                            <th>品番</th>
                            <th>数量</th>
                            <th>在庫管理区分</th>
                            <th>登録No.</th>
                            <th>作業項目</th>
                            <th>作業状態</th>
                            <th class="operation-cell">操作</th>
                        </tr>
                    </thead>
                    <tbody>
                        <% for (Qrcodoscanlog q : list) { %>
                            <tr>
                                <td class="select-cell">
                                    <input type="checkbox" name="selectedIds" value="<%= q.getId() %>">
                                </td>
                                <td><%= h(q.getRecorddate()) %></td>
                                <td><%= h(q.getRecordtime()) %></td>
                                <td><%= h(q.getDepartment()) %></td>
                                <td><%= h(q.getName()) %></td>
                                <td><%= h(q.getQrcodo()) %></td>
                                <td><%= h(q.getPartnumber()) %></td>
                                <td><%= h(q.getQuantity()) %></td>
                                <td><%= h(q.getInventorymanagementclassification()) %></td>
                                <td><%= h(q.getIdentificationnumber()) %></td>
                                <td><%= h(q.getWorkitem()) %></td>
                                <td><%= h(q.getWorkstatus()) %></td>
                                <td class="operation-cell">
                                    <a href="<%= request.getContextPath() %>/QrcodoscanlogForm?action=update&id=<%= q.getId() %>&searchKeyword=<%= encodedSearchKeyword %>&pageSize=<%= pageSize %>&page=<%= currentPage %>"
                                       class="btn btn-primary btn-sm"
                                       onclick="return confirm('更新処理を行いますか？');">
                                        <i class="bi bi-pencil-square"></i>
                                        更新
                                    </a>

                                    <a href="<%= request.getContextPath() %>/Qrcodoscanloglist?action=delete&id=<%= q.getId() %>&searchKeyword=<%= encodedSearchKeyword %>&pageSize=<%= pageSize %>&page=<%= currentPage %>"
                                       class="btn btn-danger btn-sm"
                                       onclick="return confirmDelete();">
                                        <i class="bi bi-trash"></i>
                                        削除
                                    </a>

                                    <a href="<%= request.getContextPath() %>/Qrcodoscanloglist?action=download&id=<%= q.getId() %>&searchKeyword=<%= encodedSearchKeyword %>&pageSize=<%= pageSize %>&page=<%= currentPage %>"
                                       id="downloadBtn_<%= q.getId() %>"
                                       class="btn btn-success btn-sm"
                                       onclick="return confirmDownload('<%= q.getId() %>');">
                                        <i class="bi bi-filetype-csv"></i>
                                        CSV
                                    </a>
                                </td>
                            </tr>
                        <% } %>
                    </tbody>
                </table>
            </div>
        <% } else { %>
            <div class="no-data-message">
                表示する読み取り履歴がありません。
            </div>
        <% } %>
        <!-- dailyMoldingWorkと同じ下部ページング。検索条件、ページ番号、表示件数を維持して前後ページへ移動する。 -->
        <div class="pagination-area">
            <% if (currentPage > 1) { %>
                <a class="btn btn-secondary pagination-btn"
                   href="<%= request.getContextPath() %>/Qrcodoscanloglist?searchKeyword=<%= encodedSearchKeyword %>&page=<%= currentPage - 1 %>&pageSize=<%= pageSize %>">◀</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>◀</button>
            <% } %>

            <span class="pagination-status">
                表示件数 <%= pageSize %>件 / <%= currentPage %> / <%= totalPages %>ページ（全<%= totalCount %>件）
            </span>

            <% if (currentPage < totalPages) { %>
                <a class="btn btn-secondary pagination-btn"
                   href="<%= request.getContextPath() %>/Qrcodoscanloglist?searchKeyword=<%= encodedSearchKeyword %>&page=<%= currentPage + 1 %>&pageSize=<%= pageSize %>">▶</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>▶</button>
            <% } %>
        </div>
    </form>
</div>

<footer>
    <ul class="d-flex justify-content-between align-items-center">
        <li><a href="<%= request.getContextPath() %>/index.jsp">戻る</a></li>
    </ul>
</footer>

<script>
// ------------------------------------------------------------
// 処理概要：入力開始時に古いメッセージを非表示にする
// 目的　　：検索・一覧操作中に過去のエラーや成功メッセージが残り、作業者が誤認することを防止する
// ------------------------------------------------------------
const forms = document.getElementsByClassName("form-control");
const alerts = document.getElementsByClassName("alert");

for (let i = 0; i < forms.length; i++) {
    forms[i].addEventListener("focus", function() {
        for (let j = 0; j < alerts.length; j++) {
            alerts[j].style.display = "none";
        }
    });
}

// ------------------------------------------------------------
// 処理概要：検索条件を送信前に正規化する
// 目的　　：全角英数字、全角スペース、連続空白による検索不一致を防止する
// 注意点　：Servlet側でもFormValueNormalizer.normalize()で再チェックする
// ------------------------------------------------------------
function normalizeFormValue(value) {
    if (!value) {
        return "";
    }

    return value
        .replace(/[\uFF01-\uFF5E]/g, function(s) {
            return String.fromCharCode(s.charCodeAt(0) - 0xFEE0);
        })
        .replace(/\u3000/g, " ")
        .replace(/[<>"'`\\;&|]/g, "")
        .replace(/\s+/g, " ")
        .trim();
}

// 検索ボタン押下前に検索欄の値を書き換え、Servletへ正規化済みの値を送信する
function normalizeSearchInput() {
    const searchInput = document.getElementById("searchInput");
    if (searchInput) {
        searchInput.value = normalizeFormValue(searchInput.value);
    }
}

// ヘッダーのチェックボックス操作で、一覧内のselectedIdsを全選択・全解除する
function toggleSelectAll(source) {
    const checkboxes = document.getElementsByName("selectedIds");
    for (let i = 0; i < checkboxes.length; i++) {
        checkboxes[i].checked = source.checked;
    }
}

// 単件削除前に確認し、誤操作による削除を防止する
function confirmDelete() {
    return confirm("削除してよろしいですか？");
}

// 単件CSV出力前に確認し、出力済みボタンを黒色表示へ切り替える
function confirmDownload(id) {
    const confirmed = confirm("ダウンロードしてよろしいですか？");

    if (!confirmed) {
        return false;
    }

    const downloadBtn = document.getElementById("downloadBtn_" + id);
    if (downloadBtn) {
        downloadBtn.classList.add("disabled");
        downloadBtn.classList.remove("btn-success");
        downloadBtn.classList.add("btn-dark");
        downloadBtn.style.backgroundColor = "black";
    }

    sessionStorage.setItem("downloadBtnDisabled_" + id, "true");
    return true;
}

// 選択削除は1件も選択されていない場合、POST送信を止める
function confirmSelectedDelete() {
    const checkedItems = document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("削除する項目を選択してください。");
        return false;
    }

    return confirm("選択した項目を削除してよろしいですか？");
}

// 選択CSV出力は1件も選択されていない場合、POST送信を止める
function confirmAndDisableSelected() {
    const checkedItems = document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("CSV出力する項目を選択してください。");
        return false;
    }

    const confirmed = confirm("選択した項目をダウンロードしてよろしいですか？");
    if (!confirmed) {
        return false;
    }

    checkedItems.forEach(function(checkbox) {
        const id = checkbox.value;
        const downloadBtn = document.getElementById("downloadBtn_" + id);

        if (downloadBtn) {
            downloadBtn.classList.add("disabled");
            downloadBtn.classList.remove("btn-success");
            downloadBtn.classList.add("btn-dark");
            downloadBtn.style.backgroundColor = "black";
            sessionStorage.setItem("downloadBtnDisabled_" + id, "true");
        }
    });

    return true;
}
</script>
</body>
</html>
