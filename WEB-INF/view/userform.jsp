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
    	<!-- loginUser分岐処理 -->
    	<% if (loginUser != null) { %>
    	<li class="contact"><c:out value="${loginUser.name}"/>:ﾛｸﾞｲﾝ中</li>
    	<% } else { %>
    	<li class="contact"><c:out value="Noname"/>:ﾛｸﾞｲﾝ中</li>
    	<% } %>
	</ul>
</header>

<form action="<%= request.getContextPath() %>/UserForm" method="POST">
<div class="form-row">
  <div class="form-group col-sm-6">
 	<label for="department" class="required-label" id="department_label"><b>部署:</b></label>
 		<select class="form-control" name="department" value="<%=department%>" required>
 		<option  id="department_comment" value=''>部署を選択してください</option>
        <option value="滋賀事業所 検査・物流G">滋賀事業所 検査・物流G</option>	
        <option value="滋賀事業所 営業G">滋賀事業所 営業G</option>	
        <option value="滋賀事業所 品質管理G">滋賀事業所 品質管理G</option>	
        <option value="滋賀工場 樹脂製造G">滋賀工場 樹脂製造G</option>	
        <option value="滋賀工場 ゴム製造G">滋賀工場 ゴム製造G</option>	
        <option value="本社 技術センター">本社 技術センター</option>	
        <option value="管理者">管理者</option>	
    </select>
 </div>
  <div class="form-group col-sm-6">
    <label for="name" class="required-label" id="name_label"><b>名前(担当者):</b></label>
    <input type="text" class="form-control" id="name" name="name" value="<%=name%>" placeholder="名前(担当者)を入力してください" required>
 </div>
</div>

<div class="form-row">
 <div class="form-group col-sm-6">
 	<label for="pin" class="required-label" id="pin_label"><b>ﾊﾟｽﾜｰﾄﾞ(PIN):</b></label>
 	<input type="text" class="form-control" id="pin" name="pin" value="<%=pin%>"  placeholder="ﾊﾟｽﾜｰﾄﾞを決めてください" required>
 </div>
</div>

<% if (id != null && !id.isEmpty()) { %>
    <input type="hidden" name="id" value="<%= id %>">
<% } %>

<button type="submit" class="btn btn-primary custom-btn">
    <%= (id == null || id.isEmpty()) ? "登録" : "更新" %>
</button>

<footer>
    <ul class="d-flex justify-content-between align-items-center">
        <li><a href="<%= request.getContextPath() %>/UserList">戻る</a></li>
    </ul>
</footer>
 
</form>
</tr>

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

<!-- 名前(担当者):初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	nameValue = '<%=name%>';
    var selectElement = document.getElementsByName('name')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!nameValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = nameValue;
    }
});

<!-- 部署:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	departmentValue = '<%=department%>';
    var selectElement = document.getElementsByName('department')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!departmentValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = departmentValue;
    }
});

<!-- ﾊﾟｽﾜｰﾄﾞ(PIN):初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	pinValue = '<%=pin%>';
    var selectElement = document.getElementsByName('pin')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!pinValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = pinValue;
    }
});

<!-- ﾊﾟｽﾜｰﾄﾞ(PIN)の入力文字数制限 -->
document.getElementById('pin').addEventListener('input', function() {
    var input = this.value;
    var maxLength = 3;
    if (input.length > maxLength) {
        this.value = input.slice(0, maxLength); // 3文字以上の部分を削除
        alert('入力できる最大文字数は3文字です。'); // アラートを表示
    }
});


</script>
</body>