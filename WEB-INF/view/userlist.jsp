<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
	List<User> list=(List<User>)request.getAttribute("list");
	User user=(User)request.getAttribute("user");
	
	String id = user == null ? "":String.valueOf(user.getId());
	String department = user == null ? "" : user.getDepartment();
	String name = user == null ? "" : user.getName();
	String pin = user == null ? "" : user.getPin();

	String err=(String)request.getAttribute("err");
	String msg=(String)request.getAttribute("msg");
	// セッションスコープからユーザー情報を取得
	User loginUser = (User) session.getAttribute("loginUser");
    // 検索キーワードを取得
    String searchKeyword = request.getParameter("searchKeyword");
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">
<!-- Bootstrap CSS -->
<link rel="stylesheet" href="https://maxcdn.bootstrapcdn.com/bootstrap/4.0.0-beta/css/bootstrap.min.css" integrity="sha384-/Y6pD6FV/Vv2HJnA6t+vslU6fwYXjCFtcEpHbNJ0lyAFsXTsjBbfaDjzALeQsN6M" crossorigin="anonymous">
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/Registration.css">
<title>QR CodeCameraScan</title>
</head>
<body>

<% if(err !=null){%>
<div class="alert alert-danger" id="errorMessage" role="alert">
<%=err %>
</div>
<%} %>

<% if(msg !=null){%>
<div class="alert alert-success" id="successMessage" role="alert">
<%=msg %>
</div>
<%} %>

<div class="container-fluid" style="margin-top:20px;">

<header>
	<ul> 
		<li><a href="<%= request.getContextPath() %>/UserForm">UserForm</a></li>
    	<!-- loginUser分岐処理 -->
    	<% if (loginUser != null) { %>
    	<li class="contact"><c:out value="${loginUser.name}"/>:ﾛｸﾞｲﾝ中</li>
    	<% } else { %>
    	<li class="contact"><c:out value="Noname"/>:ﾛｸﾞｲﾝ中</li>
    	<% } %>
	</ul>
</header>

<!-- 検索フォーム（GET） -->
<form action="<%= request.getContextPath() %>/UserList" method="GET" class="form-inline">
  <input type="text" name="searchKeyword" class="form-control"
         style="width:600px; margin-top:15px;"
         placeholder="検索キーワードを入力してください">
  <button type="submit" class="btn btn-primary" style="margin-top:15px; margin-left: 10px;">検索</button>
</form>

<!-- 削除フォーム（POST）※これ1つだけ -->
<form action="<%= request.getContextPath() %>/UserList" method="POST">

<!-- テーブル表示用 (フォームなし) -->
<% if (list != null && list.size() > 0) { %>
<table class="table table-striped mt-2">
<thead>
<tr>
  <th><input type="checkbox" id="selectAll" onclick="toggleSelectAll(this)"> 全選択</th>
  <th>部署</th>
  <th>名前(担当者)</th>
  <th>PIN</th>
</tr>
</thead>
<tbody>

<% for (User u : list) { %>
<tr>
  <td>
      <input type="checkbox" name="selectedIds" value="<%= u.getId() %>" class="rowCheckbox">
   </td>
  <td><%= u.getDepartment() %></td>
  <td><%= u.getName() %></td>
  <td><%= u.getPin() %></td>
  <td>
                          
    <a href="<%= request.getContextPath() %>/UserForm?action=update&id=<%=String.valueOf(u.getId()) %>" class="btn btn-primary">更新</a>
    <a href="<%= request.getContextPath() %>/UserList?action=delete&id=<%= u.getId() %>"
       class="btn btn-danger"
       onclick="return confirm('削除してよろしいですか？');">
       削除
    </a>
  </td>
</tr>
 
<% } %>

</tbody>
</table>
<% } %>

<footer class="mt-5">
    <ul class="d-flex justify-content-between align-items-center">
        <li><a href="<%= request.getContextPath() %>/Qrcodoscan">戻る</a></li>
        <div>
            <form action="<%= request.getContextPath() %>/UserList" method="POST" enctype="multipart/form-data" class="form-inline">
            	<button type="submit" class="btn btn-danger mr-2" name="action" value="deleteSelected"
            		style="margin-right: 5px; margin-bottom: 5px; padding-top: 1px; padding-bottom: 1px;" 
            		onclick="return confirm('選択した項目を削除してよろしいですか？');">
					削除
				</button>
            </form>
        </div>
    </ul>
</footer>

</form>


<script>
const forms=document.getElementsByClassName("form-control");
const alerts=document.getElementsByClassName("alert");
for(let i=0;i<forms.length;i++){
	forms[i].addEventListener("focus",()=>{
		for(let j=0;j<alerts.length;j++){
			alerts[j].style.display="none";
		}
	});
}

<!-- リロード制御 -->
  if (!sessionStorage.getItem('reloaded')) {
    sessionStorage.setItem('reloaded', 'true');
    window.location.reload();
  } else {
    sessionStorage.removeItem('reloaded');
  }

//チェックボックスの全選択/全解除用
  function toggleSelectAll(source) {
    const checkboxes = document.getElementsByName('selectedIds');
    for (let i = 0; i < checkboxes.length; i++) {
      checkboxes[i].checked = source.checked;
    }
  }

//チェックボックスの任意選択
function checkRange() {
    let start = parseInt(document.getElementById("startIndex").value) || 0;
    let end = parseInt(document.getElementById("endIndex").value) || 0;

    document.querySelectorAll(".rowCheckbox").forEach(checkbox => {
        let rowIndex = parseInt(checkbox.closest("tr").dataset.index);
        checkbox.checked = (rowIndex >= start && rowIndex <= end);
    });
}
  
</script>
</body>