<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
	List<Qrcodoscanlog> list=(List<Qrcodoscanlog>)request.getAttribute("list");
	Qrcodoscanlog qrcodoscanlog=(Qrcodoscanlog)request.getAttribute("qrcodoscanlog");
	
	String id = qrcodoscanlog == null ? "":String.valueOf(qrcodoscanlog.getId());
	String recorddate = qrcodoscanlog == null ? "" : String.valueOf(qrcodoscanlog.getRecorddate());
	String recordtime = qrcodoscanlog == null ? "" : String.valueOf(qrcodoscanlog.getRecordtime());
	String department = qrcodoscanlog == null ? "" : qrcodoscanlog.getDepartment();
	String name = qrcodoscanlog == null ? "" : qrcodoscanlog.getName();
	String qrcodo = qrcodoscanlog == null ? "" : qrcodoscanlog.getQrcodo();
	String partnumber = qrcodoscanlog == null ? "" : qrcodoscanlog.getPartnumber();
	String quantity = qrcodoscanlog == null ? "" : String.valueOf(qrcodoscanlog.getQuantity());
	String inventorymanagementclassification = qrcodoscanlog == null ? "" : qrcodoscanlog.getInventorymanagementclassification();
	String identificationnumber = qrcodoscanlog == null ? "" : qrcodoscanlog.getIdentificationnumber();
	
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

<form id="Form" action="<%= request.getContextPath() %>/QrcodoscanlogForm" method="POST">


<div class="form-row">
  <div class="form-group col-sm-6">
    <label for="recorddate" class="required-label" id="recorddate_label"><b>記録日:</b></label>
    <input type="date" class="form-control" id="recorddate" name="recorddate" value="<%=recorddate%>" placeholder="記録日を入力してください" required disabled>
 </div>
   <div class="form-group col-sm-6">
    <label for="recordtime" class="required-label" id="recordtime_label"><b>記録時間:</b></label>
    <input type="time" class="form-control" id="recordtime" name="recordtime" value="<%=recordtime%>" placeholder="記録時間を入力してください" required disabled>
 </div>
</div>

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
 	<label for="qrcodo" class="required-label" id="qrcodo_label"><b>QRcodo情報:</b></label>
 	<input type="text" class="form-control" id="qrcodo" name="qrcodo" value="<%=qrcodo%>"  placeholder="QRcodoを決めてください" required>
 </div>
</div>

<div class="form-row">
 <div class="form-group col-sm-6">
 	<label for="partnumber" class="required-label" id="partnumber_label"><b>品番:</b></label>
 	<input type="text" class="form-control" id="partnumber" name="partnumber" value="<%=partnumber%>"  placeholder="品番を入力してください" required>
 </div>
 <div class="form-group col-sm-6">
 	<label for="quantity" class="required-label" id="quantity_label"><b>個数:</b></label>
 	<input type="number" class="form-control" id="quantity" name="quantity" value="<%=quantity%>"  placeholder="個数を入力してください" required>
 </div>
</div>

<div class="form-row">
 <div class="form-group col-sm-6">
 	<label for="inventorymanagementclassification" class="required-label" id="inventorymanagementclassification_label"><b>在庫管理区分:</b></label>
 	<input type="text" class="form-control" id="inventorymanagementclassification" name="inventorymanagementclassification" value="<%=inventorymanagementclassification%>"  placeholder="在庫管理区分を入力してください" required>
 </div>
 <div class="form-group col-sm-6">
 	<label for="identificationnumber" class="required-label" id="identificationnumber_label"><b>登録No:</b></label>
 	<input type="text" class="form-control" id="identificationnumber" name="identificationnumber" value="<%=identificationnumber%>"  placeholder="登録No.を入力してください" required>
 </div>
</div>

<%if(!id.isEmpty()) {%>
<input type="hidden" name="id" value="<%=id %>">
<%} %>

<button type="submit" class="btn btn-primary custom-btn" id="registration" style="margin-left: 15px;" onclick="submitForm(event)"><%=id.isEmpty()?"登録":"更新" %></button>
 

<footer>
    <ul class="d-flex justify-content-between align-items-center">
        <li><a href="<%= request.getContextPath() %>/Qrcodoscanloglist">戻る</a></li>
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
<!-- 記録日:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	recorddateValue = '<%=recorddate%>';
    var selectElement = document.getElementsByName('recorddate')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!recorddateValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = recorddateValue;
    }
});

<!-- 記録時間:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	recordtimeValue = '<%=recordtime%>';
    var selectElement = document.getElementsByName('recordtime')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!recordtimeValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = recordtimeValue;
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

<!-- QRCode情報:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	qrcodoValue = '<%=qrcodo%>';
    var selectElement = document.getElementsByName('qrcodo')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!qrcodoValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = qrcodoValue;
    }
});

<!-- 品番:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	partnumberValue = '<%=partnumber%>';
    var selectElement = document.getElementsByName('partnumber')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!partnumberValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = partnumberValue;
    }
});

<!-- 個数:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	quantityValue = '<%=quantity%>';
    var selectElement = document.getElementsByName('quantity')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!quantityValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = quantityValue;
    }
});

<!-- 在庫管理区分:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	inventorymanagementclassificationValue = '<%=inventorymanagementclassification%>';
    var selectElement = document.getElementsByName('inventorymanagementclassification')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!inventorymanagementclassificationValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = inventorymanagementclassificationValue;
    }
});

<!-- 登録No.:初期値に基づいて分岐 -->
document.addEventListener('DOMContentLoaded', function () {
	var	identificationnumberValue = '<%=identificationnumber%>';
    var selectElement = document.getElementsByName('identificationnumber')[0]; 

    // 初期値が空の場合は何も選択しない
    if (!identificationnumberValue) {
        selectElement.value = '';
    } else {
        // 初期値が存在する場合は対応するオプションを選択
        selectElement.value = identificationnumberValue;
    }
});

<!-- disabled 属性を解除してフォームを送信 -->
//ボタンがクリックされたときに実行される関数
function submitForm() {
// 不良数フィールドのdisabled属性を解除する
document.getElementById('recorddate').removeAttribute('disabled');
document.getElementById('recordtime').removeAttribute('disabled');

// フォームを送信する
document.getElementById('Form').submit();
}


</script>
</body>