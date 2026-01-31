<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
	// セッションスコープからユーザー情報を取得
	User loginUser = (User) session.getAttribute("loginUser");
%>
<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<title>QRコード 読取システム</title>

<link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
<script src="https://unpkg.com/@zxing/library@latest"></script>
</head>

<body>

<div class="container">

<div id="loginStatus"
     style="color:<%= (loginUser == null) ? "red" : "green" %>; font-weight:bold;">
    <% if (loginUser == null) { %>
        ログインしてください
    <% } else { %>
        <%= loginUser.getName() %>：ログイン中
    <% } %>
</div>

    <h2>------------- Scan QRCode ------------</h2>

    <video id="video" autoplay muted playsinline></video>

    <div class="result-box">
        読取結果：<span id="result">未読取</span>
    </div>

    <button id="confirmBtn" class="confirm-btn" style="display:none;">
        確認
    </button>

    <div class="status" id="status">カメラ待機中...</div>
    
 <form action="<%= request.getContextPath() %>/Qrcodoscanloglist" method="post">

    <!-- 一般ユーザー用 -->
    <button
        type="submit"
        name="transition"
        class="nav-btn"
        value="Qrcodoscanlog">
        読取り記録一覧
    </button>
    
</form>

 <form action="<%= request.getContextPath() %>/UserList" method="post">
 
    <%-- 管理者専用 --%>
    <%
        if (loginUser != null && "029".equals(loginUser.getPin())) {
    %>
        <button
            type="submit"
            name="transition"
            class="nav-btn2"
            value="AdminQrcodoscanlog">
            QR 担当者リスト
        </button>
    <%
        }
    %>

</form>
<jsp:include page="/footer.jsp"/>

<script>
const isLoggedIn = <%= (loginUser != null) ? "true" : "false" %>;
const video = document.getElementById("video");
const resultSpan = document.getElementById("result");
const statusDiv = document.getElementById("status");
const confirmBtn = document.getElementById("confirmBtn");

const codeReader = new ZXing.BrowserQRCodeReader();

let currentText = "";
let scanning = false;
let deviceId = null;

/* ===== 初期起動 ===== */
codeReader.getVideoInputDevices()
.then(devices => {
    if (!devices.length) {
        alert("カメラが見つかりません");
        return;
    }

    const backCamera = devices.find(d => d.label.includes("back"));
    deviceId = backCamera ? backCamera.deviceId : devices[0].deviceId;

    startScan();
})
.catch(err => {
    console.error(err);
    alert("カメラの初期化に失敗しました");
});

/* ===== スキャン開始 ===== */
function startScan() {
    try { codeReader.reset(); } catch(e) {}
    scanning = true;
    currentText = "";

    resultSpan.textContent = "未読取";
    confirmBtn.style.display = "none";
    confirmBtn.disabled = true; // 再スキャン中は押せない

    statusDiv.textContent = isLoggedIn ? "読み取り中..." : "ログイン用QRを読み取ってください";

    codeReader.decodeFromVideoDevice(deviceId, video, (result, err) => {
        if (!scanning) return;

        if (result) {
            scanning = false;
            currentText = result.text;
            resultSpan.textContent = currentText;
            codeReader.reset();

            // 🔑 ここでログイン状態関係なくボタン有効化
            confirmBtn.style.display = "inline-block";
            confirmBtn.disabled = false;

            if (!isLoggedIn) {
                if (/^\d{3}$/.test(currentText)) {
                    statusDiv.textContent = "ログイン確認";
                } else {
                    statusDiv.textContent = "ログインQRが不正です";
                    confirmBtn.style.display = "none";
                    confirmBtn.disabled = true;
                    setTimeout(startScan, 1200); // 再スキャン
                }
            } else {
                statusDiv.textContent = "確認してください";
            }
        }

        if (err && !(err instanceof ZXing.NotFoundException)) {
            console.error(err);
        }
    });
}


/* ===== 確認ボタン ===== */
confirmBtn.addEventListener("click", () => {
    if (!currentText) return;

    confirmBtn.disabled = true;
    statusDiv.textContent = isLoggedIn ? "登録中..." : "ログイン中...";

    fetch("<%= request.getContextPath() %>/Qrcodoscan", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
        body: "qrcodo=" + encodeURIComponent(currentText)
    })
    .then(res => res.text())
    .then(text => {
        const trimmed = text.trim();
        
        if (trimmed === "LOGIN_OK") {
            statusDiv.textContent = "ログイン成功";
            setTimeout(() => location.reload(), 1200);
            return;
        }

        if (trimmed === "USER_NG") {
            statusDiv.textContent = "ログイン失敗";
            setTimeout(() => location.reload(), 1200);
            return;
        }

        if (trimmed === "INSERT_OK") {
            statusDiv.textContent = "次のQRをかざしてください";

            setTimeout(() => {
                // 再スキャン準備
                currentText = "";
                resultSpan.textContent = "未読取";
                confirmBtn.disabled = true;
                confirmBtn.style.display = "none";

                startScan(); // ← ここで再スキャン開始
            }, 700);
        }
    })
    .catch(() => {
        statusDiv.textContent = "処理失敗";
    });
});


</script>


</body>
</html>
