<%@ page language="java" contentType="text/html; charset=UTF-8"
pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%
    /* ==================================================
       1. 名前マスタ：一覧データ取得
       --------------------------------------------------
       UserList Servlet 側で
       request.setAttribute("userlist", userlist);
       されている一覧データを受け取る。
    ================================================== */
    List<UserInfo> userlist =
            (List<UserInfo>) request.getAttribute("userlist");

    if (userlist == null) {
        userlist = new ArrayList<UserInfo>();
    }


    /* ==================================================
       2. 編集対象取得
       --------------------------------------------------
       通常の一覧表示では基本的に使用しないが、
       他画面との共通性を考えて残している。
    ================================================== */
    UserInfo userinfo =
            (UserInfo) request.getAttribute("userinfo");

    String id = "";

    if (userinfo != null && userinfo.getId() > 0) {
        id = String.valueOf(userinfo.getId());
    }

    String userid = userinfo == null ? "" : userinfo.getUserid();
    String department = userinfo == null ? "" : userinfo.getDepartment();
    String name = userinfo == null ? "" : userinfo.getName();
    String pin = userinfo == null ? "" : userinfo.getPin();
    String authority = userinfo == null ? "" : userinfo.getAuthority();
    String condition = userinfo == null ? "" : userinfo.getCondition();


    /* ==================================================
       3. メッセージ取得
       --------------------------------------------------
       登録・更新・削除後のメッセージを表示する。
       msg は request または session から取得する。
       表示後は session の msg / err を削除する。
    ================================================== */
    String err = (String) session.getAttribute("err");

    String msg = (String) request.getAttribute("msg");

    if (msg == null) {
        msg = (String) session.getAttribute("msg");
    }

    session.removeAttribute("err");
    session.removeAttribute("msg");


    /* ==================================================
       4. ログインユーザー取得
       --------------------------------------------------
       ヘッダー表示、および削除ボタン表示制御に使用する。
    ================================================== */
    
    UserInfo loginUser = (UserInfo) session.getAttribute("loginUser");
    boolean isAdmin = loginUser != null && "管理者".equals(loginUser.getAuthority());


    /* ==================================================
       5. 検索キーワード取得
       --------------------------------------------------
       検索後も検索欄に入力値を残すために使用する。
    ================================================== */
    String searchKeyword = request.getParameter("searchKeyword");

    if (searchKeyword == null) {
        searchKeyword = "";
    }
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<title>QRコード 読取システム</title>

<link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
<script src="<%= request.getContextPath() %>/js/halfwidthKatakana.js"></script>
<script src="https://unpkg.com/@zxing/library@latest"></script>
</head>

<body>
<div class="container">

    <!-- カメラ切替ボタン。右上の1ボタンで背面カメラと前面カメラを交互に切り替える。 -->
    <button type="button" id="cameraSwitchBtn" class="camera-switch-btn" aria-label="カメラ切替" title="カメラ切替">↻</button>

    <!-- ログイン状態表示 -->
    <div id="loginStatus"
         style="color:<%= (loginUser == null) ? "red" : "green" %>; font-weight:bold;">
        <% if (loginUser == null) { %>
            ログインしてください
        <% } else { %>
            <%= loginUser.getName() %>：ログイン中
        <% } %>
    </div>

    <h2 id="pageTitle">------------- Scan QRCode ------------</h2>

    <!-- カメラ -->
    <video id="video" autoplay muted playsinline></video>

    <!-- 固定QRモード用パネル -->
    <div id="fixedPanel" class="fixed-panel" style="display:none;">

        <button type="button" id="addRegisterBtn" class="addRegisterBtn">
            ＋ 追加登録
        </button>

    </div>

    <!-- 固定QRモード時のQR表示 -->
    <div id="fixedQrArea" class="fixed-qr-area" style="display:none;">
        <div class="fixed-panel-qr">
            <div class="fixed-panel-qr-value" id="fixedQrText">未読取</div>
        </div>
    </div>

    <!-- 読取結果 -->
    <div class="result-box" id="resultBox">
        <span id="resultLabel">読取結果</span>：<span id="result">未読取</span>
    </div>
    
    <!-- 言語切替 -->
    <div id="languageArea" class="language-area">
        <button type="button" id="langJaBtn" class="lang-btn active">日本語</button>
        <button type="button" id="langViBtn" class="lang-btn">Tiếng Việt</button>
    </div>

    <!-- 確認 -->
    <button id="confirmBtn" class="confirm-btn" style="display:none;">
        確認
    </button>

    <!-- 下部エリア -->
    <div id="bottomArea" class="bottom-area">

        <!-- 停止 -->
        <button id="stopBtn" class="stopBtn" style="display:none;">
            ⚠ 作業停止
        </button>

        <!-- 状態表示 -->
        <div class="status" id="status">
            カメラ待機中...
        </div>

        <!-- 固定QRモード時の下ボタン -->
        <div id="fixedSubButtons" class="fixed-sub-buttons" style="display:none;">
            <button type="button" id="rescanFixedBtn" class="nav-btn2">
                QR再読取
            </button>
        </div>
        
        <!-- 作業ボタン -->
        <div class="action-buttons" id="actionButtons">
            <button id="btn_molding" class="btn molding-btn" style="display:none;">成形</button>
            <button id="btn_assembly" class="btn assembly-btn" style="display:none;">組立</button>
            <button id="btn_inspection" class="btn inspection-btn" style="display:none;">検査</button>
            <button id="btn_moldchange" class="btn moldchange-btn" style="display:none;">型替</button>
        </div>

        <!-- ナビエリア -->
        <div id="navArea">

            <form action="<%= request.getContextPath() %>/Qrcodoscanloglist" method="post">
                <button
                    id="navLogBtn"
                    type="submit"
                    name="transition"
                    class="nav-btn"
                    value="Qrcodoscanlog">
                    読取り記録一覧
                </button>
            </form>

        </div>

        <jsp:include page="/footer.jsp"/>
    </div>
</div>

<script>
/* ======================================================
   初期設定
====================================================== */

// セッション上にloginUserが存在するかをJSP側でboolean化し、画面側のログイン分岐に使用する。
const isLoggedIn = <%= (loginUser != null) %>;

// 画面タイトル。通常スキャン画面と追加登録用画面で文言を切り替える。
const pageTitle = document.getElementById("pageTitle");

// QR読取用カメラ映像と、固定QRモード時に表示する代替パネル。
const video = document.getElementById("video");
const fixedPanel = document.getElementById("fixedPanel");
const fixedPanelTitle = document.getElementById("fixedPanelTitle");
const fixedQrLabel = document.getElementById("fixedQrLabel");
const fixedQrText = document.getElementById("fixedQrText");
const fixedQrArea = document.getElementById("fixedQrArea");

// QR読取結果の表示領域。読取直後の値確認と固定QR保持表示に使用する。
const resultBox = document.getElementById("resultBox");
const resultLabel = document.getElementById("resultLabel");
const resultSpan = document.getElementById("result");

// 現在の状態、送信中、登録完了、エラーなどを作業者へ表示する領域。
const statusDiv = document.getElementById("status");

// 主要操作ボタン。ログイン前後、固定QRモード、通信中で表示・有効状態を切り替える。
const confirmBtn = document.getElementById("confirmBtn");
const stopBtn = document.getElementById("stopBtn");

// ログインQR読取後に表示する作業種別ボタン。選択した作業種別をサーバーへ送信する。
const btn_molding = document.getElementById("btn_molding");
const btn_assembly = document.getElementById("btn_assembly");
const btn_inspection = document.getElementById("btn_inspection");
const btn_moldchange = document.getElementById("btn_moldchange");

// 固定QRモードで使用する追加登録ボタンと、別QRを読み直すためのボタン。
const addRegisterBtn = document.getElementById("addRegisterBtn");
const rescanFixedBtn = document.getElementById("rescanFixedBtn");

// 固定QRモード用の補助ボタン領域と、一覧・担当者リストへ移動するナビゲーション領域。
const fixedSubButtons = document.getElementById("fixedSubButtons");
const navArea = document.getElementById("navArea");

// ログインユーザー名と作業種別を表示する領域。JSPでsessionのloginUserから名前を埋め込む。
const loginStatus = document.getElementById("loginStatus");
const userName = "<%= (loginUser != null) ? loginUser.getName() : "" %>";

// 言語切替ボタン。選択言語はlocalStorageへ保存し、再表示後も維持する。
const langJaBtn = document.getElementById("langJaBtn");
const langViBtn = document.getElementById("langViBtn");

// カメラ切替ボタン。1つのボタンで背面カメラと前面カメラを交互に選択する。
const cameraSwitchBtn = document.getElementById("cameraSwitchBtn");

// スキャン画面から読取り記録一覧、担当者リストへ移動するためのボタン。
const navLogBtn = document.getElementById("navLogBtn");
const navManagerBtn = document.getElementById("navManagerBtn");

// ZXingのQR読取ライブラリ。カメラ映像からQRCode文字列を取得する。
const codeReader = new ZXing.BrowserQRCodeReader();

/* ======================================================
   言語設定
====================================================== */

// 表示言語。localStorageに保存済みの言語があれば優先し、なければ日本語を初期値にする。
let currentLang = localStorage.getItem("qr_lang") || "ja";

// 画面表示文言をキー管理する。applyLanguage()で現在言語に応じた文言へまとめて反映する。
const i18n = {
    ja: {
        titleScan: "------------- Scan QRCode ------------",
        titleFixed: "------------- 追加登録用 ------------",
        loginPlease: "ログインしてください",
        loggedInSuffix: "ログイン中",
        loginReading: "ログイン用QRを読み取ってください",
        reading: "読み取り中...",
        waiting: "カメラ待機中...",
        selectWork: "作業項目を選択してください",
        fixedMode: "追加登録用モードです",
        retryLoginQr: "ログインQRではありません。再度読み込みしてください",
        resultDefault: "未読取",
        resultLabel: "読取結果",
        fixedPanelTitle: "追加登録用",
        fixedQrLabel: "保持中QR",
        firstRegister: "初回登録",
        addRegister: "＋ 追加登録",
        rescan: "QR再読取",
        stop: "⚠ 作業停止",
        confirm: "確認",
        navLog: "読取り記録一覧",
        navManager: "QR 担当者リスト",
        displayscreenbehind: "背後",
        displayscreenfront: "正面",
        molding: "成形",
        assembly: "組立",
        inspection: "検査",
        moldchange: "型替",
        addConfirmMessage: "品番：\n{code}\n\nこの内容で登録しますか？",
        addCanceled: "追加登録をキャンセルしました",
        addCooldown: "追加登録は5秒待ってから操作してください",
        addCompleted: "登録完了 → 同じQRなら追加登録ボタンで続けられます",
        resumedFixed: "再開しました → 同じQRで追加登録できます",
        resumedCamera: "再開しました",
        loginSuccess: "ログイン成功",
        loginFail: "ログイン失敗",
        nextQr: "登録完了 → 次のQRをかざしてください",
        needReadQr: "先にQRを読み取ってください",
        stopDone: "停止しました。次のQRを読み込んで再開してください",
        stopError: "停止通信エラー",
        unknownResponse: "不明レスポンス: ",
        sending: "送信中...",
        registering: "登録中...",
        communicationError: "通信エラー",
        sessionTimeout: "ログイン情報が切れました。ログインQRを読み取り直してください",
        qrEmpty: "QRが読み取れていません。再度QRを読み取ってください",
        workNotSelected: "作業項目が未選択です。ログインQRを読み取り直して作業項目を選択してください",
        serverError: "サーバー側で登録処理に失敗しました。管理者へ確認してください",
        requestTimeout: "サーバー応答がありません。通信状態を確認して、もう一度操作してください"
    },
    vi: {
        titleScan: "------------- Quét mã QR ------------",
        titleFixed: "------------- Đăng ký bổ sung ------------",
        loginPlease: "Vui lòng đăng nhập",
        loggedInSuffix: "Đang đăng nhập",
        loginReading: "Vui lòng quét mã QR đăng nhập",
        reading: "Đang quét...",
        waiting: "Đang chờ camera...",
        selectWork: "Vui lòng chọn công việc",
        fixedMode: "Chế độ đăng ký bổ sung",
        retryLoginQr: "Đây không phải mã QR đăng nhập. Vui lòng quét lại",
        resultDefault: "Chưa quét",
        resultLabel: "Kết quả quét",
        fixedPanelTitle: "Đăng ký bổ sung",
        fixedQrLabel: "Mã QR hiện tại",
        firstRegister: "Đăng ký lần đầu",
        addRegister: "+ Đăng ký bổ sung",
        rescan: "Quét lại QR",
        stop: "⚠ Dừng công việc",
        confirm: "Xác nhận",
        navLog: "Lịch sử quét",
        navManager: "Danh sách phụ trách QR",
        displayscreenbehind: "Mặt sau",
        displayscreenfront: "Mặt trước",
        molding: "Ép khuôn",
        assembly: "Lắp ráp",
        inspection: "Kiểm tra",
        moldchange: "Thay khuôn",
        addConfirmMessage: "Mã hàng:\n{code}\n\nXác nhận đăng ký nội dung này?",
        addCanceled: "Đã hủy đăng ký bổ sung",
        addCooldown: "Vui lòng chờ 5 giây trước khi đăng ký lại",
        addCompleted: "Đăng ký xong → Có thể tiếp tục bằng nút đăng ký bổ sung",
        resumedFixed: "Đã tiếp tục → Có thể đăng ký lại với cùng mã QR",
        resumedCamera: "Đã tiếp tục",
        loginSuccess: "Đăng nhập thành công",
        loginFail: "Đăng nhập thất bại",
        nextQr: "Đăng ký xong → Vui lòng quét mã QR tiếp theo",
        needReadQr: "Vui lòng quét mã QR trước",
        stopDone: "Đã dừng. Vui lòng quét mã tiếp theo để tiếp tục",
        stopError: "Lỗi khi gửi yêu cầu dừng",
        unknownResponse: "Phản hồi không xác định: ",
        sending: "Đang gửi...",
        registering: "Đang đăng ký...",
        communicationError: "Lỗi giao tiếp",
        sessionTimeout: "Phiên đăng nhập đã hết hạn. Vui lòng quét lại mã QR đăng nhập",
        qrEmpty: "Chưa đọc được mã QR. Vui lòng quét lại",
        workNotSelected: "Chưa chọn công việc. Vui lòng đăng nhập lại và chọn công việc",
        serverError: "Đăng ký thất bại ở máy chủ. Vui lòng báo người quản lý",
        requestTimeout: "Máy chủ không phản hồi. Vui lòng kiểm tra kết nối và thao tác lại"
    }
};

// カメラ切替の途中実装でqr_langに背後/正面が入っている場合に備え、未定義言語は日本語へ戻す。
if (!i18n[currentLang]) {
    currentLang = "ja";
    localStorage.setItem("qr_lang", currentLang);
}

function t(key) {
    // 指定キーが存在しない場合はキー文字列を返し、画面が空欄になることを防ぐ。
    return i18n[currentLang][key] || key;
}

/* ======================================================
   状態管理
====================================================== */

// 現在読み取って保持しているQRCode文字列。送信時のqrcodo parameterになる。
let currentText = "";
// decodeFromVideoDeviceの多重処理を防ぐため、読取中かどうかを管理する。
let scanning = false;
// 使用するカメラデバイスID。背面カメラがあれば優先し、なければ先頭デバイスを使う。
let deviceId = null;
// 端末から取得したカメラ一覧。背後/正面切替時に再検索せず、同じ一覧から選び直す。
let videoInputDevices = [];
// 選択中のカメラ向き。言語設定とは別キーで保存し、再表示後も前回選択を維持する。
let currentCameraFacing = localStorage.getItem("qr_camera_facing") || "behind";
if (currentCameraFacing !== "behind" && currentCameraFacing !== "front") {
    currentCameraFacing = "behind";
}
// camera：通常読取、fixed：同一QRを追加登録する固定QRモード。
let scanMode = "camera";
// 作業者が選択した作業種別。再表示後も維持するためlocalStorageから復元する。
let currentWork = localStorage.getItem("currentWork") || "";

// 追加登録の連続押下を防ぐための状態。初回登録と追加登録の文言切替にも使用する。
let addRegisterCooldown = false;
let firstRegisterMode = false;

// 同一QRの追加登録ボタンを連打できないようにする待機時間。
const ADD_REGISTER_COOLDOWN_MS = 5000;

// ログイン中に画面を開いたまま待機する場合でもsessionが切れないよう、1時間ごとに軽量通信を行う。
// 注意：Tomcat側のsession-timeoutが1時間未満の場合は、この通信が届く前にsessionが切れる。
const SESSION_KEEPALIVE_INTERVAL_MS = 60 * 60 * 1000;

// サーバー応答が返らない場合に画面が「送信中...」「登録中...」のまま固まらないようにする待機上限。
const QR_REQUEST_TIMEOUT_MS = 20000;

// 固定QRモードを画面再読み込み後も復元するためのlocalStorageキー。
const FIXED_MODE_KEY = "qr_fixed_mode";
const FIXED_TEXT_KEY = "qr_fixed_text";
const FIXED_FIRST_KEY = "qr_fixed_first";

/* ======================================================
   固定QRモード保存 / 復元
====================================================== */

function saveFixedModeStorage() {
    // 固定QRモード中の状態を保存し、画面再読み込みや言語切替後も同じQRで追加登録を続けられるようにする。
    localStorage.setItem(FIXED_MODE_KEY, "true");
    localStorage.setItem(FIXED_TEXT_KEY, currentText || "");
    localStorage.setItem(FIXED_FIRST_KEY, firstRegisterMode ? "true" : "false");
}

function clearFixedModeStorage() {
    // QR再読取や作業停止時は固定QR状態を破棄し、古いQRで誤登録されないようにする。
    localStorage.removeItem(FIXED_MODE_KEY);
    localStorage.removeItem(FIXED_TEXT_KEY);
    localStorage.removeItem(FIXED_FIRST_KEY);
}

function restoreFixedModeStorage() {
    // 前回の固定QRモード状態を読み取り、ログイン済みかつQR値が残っている場合だけ復元する。
    const isFixed = localStorage.getItem(FIXED_MODE_KEY);
    const savedText = localStorage.getItem(FIXED_TEXT_KEY);
    const savedFirst = localStorage.getItem(FIXED_FIRST_KEY);

    if (isLoggedIn && isFixed === "true" && savedText) {
        // 固定QRモードとして画面を復元し、追加登録ボタンですぐ続行できる状態に戻す。
        scanMode = "fixed";
        currentText = savedText;
        firstRegisterMode = savedFirst === "true";

        resultSpan.textContent = currentText;
        fixedQrText.textContent = currentText;

        hideWorkButtons();
        showFixedPanel();

        stopBtn.style.display = "inline-block";
        stopBtn.disabled = false;

        statusDiv.textContent = t("fixedMode");

        return true;
    }

    return false;
}

/* ======================================================
   セッション維持
====================================================== */

function startSessionKeepAlive() {
    // ログインしていない画面ではsession維持が不要なため、通信を発生させない。
    if (!isLoggedIn) return;

    setInterval(() => {
        // 追加登録画面で長時間待機してもloginUserが消えないよう、Servletへ軽量な生存確認を送る。
        fetch("<%= request.getContextPath() %>/Qrcodoscan", {
            method: "POST",
            credentials: "include",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
            },
            body: "mode=keepalive"
        })
        .then(res => res.text())
        .then(text => {
            const responseText = text.trim();

            // 既にsessionが切れていた場合は、次の追加登録で不明レスポンスにならないよう先に案内する。
            if (responseText === "SESSION_TIMEOUT") {
                statusDiv.textContent = t("sessionTimeout");
                clearFixedModeStorage();
            }
        })
        .catch(() => {
            // セッション維持通信の一時的な失敗では登録画面を止めない。実登録時の通信で再判定する。
            console.log("DEBUG : Qrcodoscan keepalive request failed");
        });
    }, SESSION_KEEPALIVE_INTERVAL_MS);
}

startSessionKeepAlive();

/* ======================================================
表示切替
====================================================== */

function findCameraByLabel(keywords) {
    // カメラ名に背面/前面を示す文字が含まれる端末では、名称から目的のカメラを選ぶ。
    return videoInputDevices.find(device => {
        const label = (device.label || "").toLowerCase();
        return keywords.some(keyword => label.includes(keyword));
    });
}

function selectCameraDeviceId(facing) {
    // 端末のカメラ一覧がまだ取得できていない場合は、読取開始を行わない。
    if (!videoInputDevices.length) {
        return null;
    }

    // Android/Windows/ブラウザでラベル表記が異なるため、複数の代表的な文字で判定する。
    const behindKeywords = ["back", "rear", "environment", "外", "背面", "背後"];
    const frontKeywords = ["front", "user", "face", "facetime", "前面", "正面", "内"];
    const labeledCamera = facing === "front"
            ? findCameraByLabel(frontKeywords)
            : findCameraByLabel(behindKeywords);

    if (labeledCamera) {
        return labeledCamera.deviceId;
    }

    // ラベルが取得できない端末向けの最小フォールバック。
    // 多くの端末では先頭が正面、最後が背面になるため、名称不明時も切替できる可能性を残す。
    return facing === "front"
            ? videoInputDevices[0].deviceId
            : videoInputDevices[videoInputDevices.length - 1].deviceId;
}

function updateCameraSwitchButton() {
    // 正面カメラは鏡のように表示した方が位置合わせしやすいため、表示だけ左右反転する。
    video.classList.toggle("front-camera", currentCameraFacing === "front");

    // 画面上はサイクル記号だけにし、現在状態はtitle/aria-labelへ入れて表示を増やさない。
    if (!cameraSwitchBtn) return;

    const nextFacingLabel = currentCameraFacing === "behind" ? "正面" : "背後";
    const currentFacingLabel = currentCameraFacing === "behind" ? "背後" : "正面";
    const label = "カメラ切替 現在：" + currentFacingLabel + " 次：" + nextFacingLabel;

    cameraSwitchBtn.textContent = "↻";
    cameraSwitchBtn.title = label;
    cameraSwitchBtn.setAttribute("aria-label", label);
}

function switchCameraFacing(facing) {
    // 背後/正面以外の値は保存せず、途中実装や不正値でカメラ選択が壊れないようにする。
    if (facing !== "behind" && facing !== "front") {
        return;
    }

    const nextDeviceId = selectCameraDeviceId(facing);
    if (!nextDeviceId) {
        statusDiv.textContent = "カメラが見つかりません";
        return;
    }

    const shouldRestartScan = scanMode === "camera" && scanning;

    // 選択した向きを言語設定とは別のキーで保存し、次回表示時も同じカメラを優先する。
    currentCameraFacing = facing;
    deviceId = nextDeviceId;
    localStorage.setItem("qr_camera_facing", currentCameraFacing);
    updateCameraSwitchButton();

    if (shouldRestartScan) {
        // 読取中に切り替えた場合だけ、現在のカメラ読取を止めて同じ画面で再開始する。
        scanning = false;
        try {
            codeReader.reset();
        } catch (e) {}
        startScan();
    }
}

/* ======================================================
カメラ切替ボタン
====================================================== */

if (cameraSwitchBtn) {
    cameraSwitchBtn.onclick = () => {
        // 現在の向きと逆側を選び、1ボタンで背面/前面を交互に切り替える。
        const nextFacing = currentCameraFacing === "behind" ? "front" : "behind";
        switchCameraFacing(nextFacing);
    };
}

/* ======================================================
   言語切替
====================================================== */

function updateLanguageButtons() {
    // 現在選択中の言語ボタンだけactiveにして、作業者が選択状態を確認できるようにする。
    if (!langJaBtn || !langViBtn) return;

    langJaBtn.classList.toggle("active", currentLang === "ja");
    langViBtn.classList.toggle("active", currentLang === "vi");
}

function applyLanguage() {
    // 言語切替時に、静的テキストだけでなく現在のステータス表示も対応言語へ置き換える。
    updateLanguageButtons();

    if (!isLoggedIn) {
        loginStatus.textContent = t("loginPlease");
    } else {
        updateLoginStatus();
    }

    pageTitle.textContent =
        fixedPanel.style.display === "flex" || fixedPanel.style.display === "block"
            ? t("titleFixed")
            : t("titleScan");

    if (fixedPanelTitle) fixedPanelTitle.textContent = t("fixedPanelTitle");
    if (fixedQrLabel) fixedQrLabel.textContent = t("fixedQrLabel");
    if (resultLabel) resultLabel.textContent = t("resultLabel");

    if (resultSpan.textContent === "未読取" || resultSpan.textContent === "Chưa quét") {
        resultSpan.textContent = t("resultDefault");
    }

    const statusMap = {
        // 既に表示済みのステータス文言を、現在言語の同じ意味の文言へ変換するための対応表。
        "カメラ待機中...": t("waiting"),
        "Đang chờ camera...": t("waiting"),
        "ログイン用QRを読み取ってください": t("loginReading"),
        "Vui lòng quét mã QR đăng nhập": t("loginReading"),
        "読み取り中...": t("reading"),
        "Đang quét...": t("reading"),
        "作業項目を選択してください": t("selectWork"),
        "Vui lòng chọn công việc": t("selectWork"),
        "追加登録用モードです": t("fixedMode"),
        "Chế độ đăng ký bổ sung": t("fixedMode"),
        "ログインQRではありません。再度読み込みしてください": t("retryLoginQr"),
        "Đây không phải mã QR đăng nhập. Vui lòng quét lại": t("retryLoginQr"),
        "先にQRを読み取ってください": t("needReadQr"),
        "Vui lòng quét mã QR trước": t("needReadQr"),
        "追加登録をキャンセルしました": t("addCanceled"),
        "Đã hủy đăng ký bổ sung": t("addCanceled"),
        "追加登録は5秒待ってから操作してください": t("addCooldown"),
        "Vui lòng chờ 5 giây trước khi đăng ký lại": t("addCooldown"),
        "登録完了 → 同じQRなら追加登録ボタンで続けられます": t("addCompleted"),
        "Đăng ký xong → Có thể tiếp tục bằng nút đăng ký bổ sung": t("addCompleted"),
        "再開しました → 同じQRで追加登録できます": t("resumedFixed"),
        "Đã tiếp tục → Có thể đăng ký lại với cùng mã QR": t("resumedFixed"),
        "再開しました": t("resumedCamera"),
        "Đã tiếp tục": t("resumedCamera"),
        "ログイン成功": t("loginSuccess"),
        "Đăng nhập thành công": t("loginSuccess"),
        "ログイン失敗": t("loginFail"),
        "Đăng nhập thất bại": t("loginFail"),
        "登録完了 → 次のQRをかざしてください": t("nextQr"),
        "Đăng ký xong → Vui lòng quét mã QR tiếp theo": t("nextQr"),
        "停止しました。次のQRを読み込んで再開してください": t("stopDone"),
        "Đã dừng. Vui lòng quét mã tiếp theo để tiếp tục": t("stopDone"),
        "停止通信エラー": t("stopError"),
        "Lỗi khi gửi yêu cầu dừng": t("stopError"),
        "送信中...": t("sending"),
        "Đang gửi...": t("sending"),
        "登録中...": t("registering"),
        "Đang đăng ký...": t("registering"),
        "通信エラー": t("communicationError"),
        "Lỗi giao tiếp": t("communicationError")
    };

    if (statusMap[statusDiv.textContent]) {
        statusDiv.textContent = statusMap[statusDiv.textContent];
    }

    updateAddRegisterButtonText();

    if (rescanFixedBtn) rescanFixedBtn.textContent = t("rescan");
    if (stopBtn) stopBtn.textContent = t("stop");
    if (confirmBtn) confirmBtn.textContent = t("confirm");

    if (btn_molding) btn_molding.textContent = t("molding");
    if (btn_assembly) btn_assembly.textContent = t("assembly");
    if (btn_inspection) btn_inspection.textContent = t("inspection");
    if (btn_moldchange) btn_moldchange.textContent = t("moldchange");

    if (navLogBtn) navLogBtn.textContent = t("navLog");
    if (navManagerBtn) navManagerBtn.textContent = t("navManager");

    updateCameraSwitchButton();
}

function updateAddRegisterButtonText() {
    // 固定QR読取直後の1回目だけ「初回登録」、以降は「追加登録」と表示する。
    if (!addRegisterBtn) return;

    addRegisterBtn.textContent = firstRegisterMode
        ? t("firstRegister")
        : t("addRegister");
}

/* ======================================================
   初期表示
====================================================== */

updateLoginStatus();
applyLanguage();

if (isLoggedIn) {
    // ログイン済みの場合は作業停止ボタンを使える状態にする。
    stopBtn.style.display = "inline-block";
    stopBtn.disabled = false;
}

/* ======================================================
   画面表示切替
====================================================== */

function showVideoArea() {
    // 通常スキャン画面へ戻す。固定QRパネルを隠し、カメラ映像とナビゲーションを表示する。
    video.style.display = "block";
    fixedPanel.style.display = "none";
    fixedQrArea.style.display = "none";

    resultBox.style.display = "block";
    fixedSubButtons.style.display = "none";
    navArea.style.display = "block";

    pageTitle.textContent = t("titleScan");
}

function showFixedPanel() {
    // 同じQRで追加登録を続ける画面へ切り替える。カメラは隠し、保持中QRと追加登録ボタンを表示する。
    video.style.display = "none";
    fixedPanel.style.display = "flex";
    fixedQrArea.style.display = "block";

    resultBox.style.display = "none";
    fixedSubButtons.style.display = "flex";
    navArea.style.display = "none";

    fixedQrText.textContent = currentText || t("resultDefault");
    pageTitle.textContent = t("titleFixed");

    updateAddRegisterButtonText();
    updateAddRegisterButtonState();
}

function resetReadState() {
    // 新しいQR読取を始める前に、前回の読取値と作業ボタン表示を初期化する。
    currentText = "";
    resultSpan.textContent = t("resultDefault");
    confirmBtn.style.display = "none";
    hideWorkButtons();
    updateAddRegisterButtonState();
}

function updateAddRegisterButtonState() {
    // QR未読取またはクールダウン中は追加登録を押せないようにする。
    if (!addRegisterBtn) return;
    addRegisterBtn.disabled = (!currentText || addRegisterCooldown);
}

/* ======================================================
   カメラ初期化
====================================================== */

codeReader.getVideoInputDevices()
.then(devices => {
    // 利用可能なカメラがない場合は、スキャン処理を開始せず作業者へ通知する。
    if (!devices.length) {
        alert("カメラが見つかりません");
        return;
    }

    // 取得したカメラ一覧を保持し、背後/正面ボタンで同じ一覧から切り替えられるようにする。
    videoInputDevices = devices;
    deviceId = selectCameraDeviceId(currentCameraFacing);
    updateCameraSwitchButton();

    if (!restoreFixedModeStorage()) {
        // 固定QRモードを復元しない場合は、通常のカメラスキャンを開始する。
        startScan();
    }
})
.catch(err => {
    console.error(err);
    alert("カメラ初期化失敗");
});

/* ======================================================
   QRスキャン開始
====================================================== */

function startScan() {
    // カメラ未選択の状態では読取を開始できないため、何もせず戻る。
    if (!deviceId) return;

    try {
        // 前回の読取セッションを停止し、カメラの多重起動を防ぐ。
        codeReader.reset();
    } catch (e) {}

    showVideoArea();
    scanning = true;
    resetReadState();

    if (isLoggedIn) {
        // ログイン済みの作業者は作業停止を選べるようにする。
        stopBtn.style.display = "inline-block";
        stopBtn.disabled = false;
    } else {
        stopBtn.style.display = "none";
    }

    statusDiv.textContent = isLoggedIn ? t("reading") : t("loginReading");

    codeReader.decodeFromVideoDevice(deviceId, video, (result, err) => {
        // 読取停止後に非同期コールバックが返ってきた場合は無視する。
        if (!scanning) return;

        if (result) {
            // QRを1件読み取ったら連続読取を止め、同じQRの多重処理を防ぐ。
            scanning = false;
            currentText = result.text;
            resultSpan.textContent = currentText;

            try {
                codeReader.reset();
            } catch (e) {}

            // ログインQR（1～4桁）
            if (/^\d{1,4}$/.test(currentText)) {
                // 1～4桁の数字だけのQRはログイン用PINとして扱い、作業種別選択へ進める。
                scanMode = "camera";
                firstRegisterMode = false;
                clearFixedModeStorage();

                showVideoArea();
                showWorkButtons();

                stopBtn.style.display = "none";
                fixedSubButtons.style.display = "none";
                navArea.style.display = "block";

                statusDiv.textContent = t("selectWork");
                return;
            }

            // 通常QR
            if (isLoggedIn) {
                // ログイン済みで通常QRを読んだ場合は、同じQRで追加登録できる固定QRモードへ入る。
                scanMode = "fixed";

                // QR読み込み直後の1回目だけ「初回登録」
                firstRegisterMode = true;

                saveFixedModeStorage();

                hideWorkButtons();
                showFixedPanel();

                stopBtn.style.display = "inline-block";
                statusDiv.textContent = t("fixedMode");
            } else {
                // 未ログインで通常QRを読んだ場合は登録処理へ進めず、ログインQRの再読取へ戻す。
                hideWorkButtons();

                confirmBtn.style.display = "none";
                stopBtn.style.display = "none";

                statusDiv.textContent = t("retryLoginQr");

                setTimeout(() => startScan(), 1200);
            }
        }

        if (err && !(err instanceof ZXing.NotFoundException)) {
            // QR未検出は通常状態なので無視し、それ以外の読取エラーだけログへ出す。
            console.error("読取エラー:", err);
        }
    });
}

/* ======================================================
   作業ボタン表示
====================================================== */

function showWorkButtons() {
    // ログインQR読取後、作業種別を選択できるよう各ボタンを表示・有効化する。
    btn_molding.style.display = "inline-block";
    btn_assembly.style.display = "inline-block";
    btn_inspection.style.display = "inline-block";
    btn_moldchange.style.display = "inline-block";

    btn_molding.disabled = false;
    btn_assembly.disabled = false;
    btn_inspection.disabled = false;
    btn_moldchange.disabled = false;

    statusDiv.textContent = t("selectWork");
}

/* ======================================================
   作業ボタン非表示
====================================================== */

function hideWorkButtons() {
    // 通常QRの固定モード中や未ログイン時は、作業種別ボタンを隠して誤操作を防ぐ。
    btn_molding.style.display = "none";
    btn_assembly.style.display = "none";
    btn_inspection.style.display = "none";
    btn_moldchange.style.display = "none";
}

/* ======================================================
   ボタン無効化
====================================================== */

function disableAllButtons() {
    // 通信中にボタンを無効化し、二重送信や連続登録を防止する。
    confirmBtn.disabled = true;
    stopBtn.disabled = true;

    btn_molding.disabled = true;
    btn_assembly.disabled = true;
    btn_inspection.disabled = true;
    btn_moldchange.disabled = true;

    addRegisterBtn.disabled = true;
    rescanFixedBtn.disabled = true;
}

function enableAllButtons() {
    // 通信完了後に操作可能なボタンを戻す。追加登録ボタンだけは専用条件で再判定する。
    confirmBtn.disabled = false;
    stopBtn.disabled = false;

    btn_molding.disabled = false;
    btn_assembly.disabled = false;
    btn_inspection.disabled = false;
    btn_moldchange.disabled = false;

    rescanFixedBtn.disabled = false;
    updateAddRegisterButtonState();
}

/* ======================================================
   QR送信
====================================================== */

function sendQR(workType) {
    // QR未読取の状態で送信すると空登録になるため、画面側で送信を止める。
    if (!currentText) {
        statusDiv.textContent = t("needReadQr");
        return;
    }

    disableAllButtons();

    const savedWork = localStorage.getItem("currentWork") || "";

    // 初回登録と追加登録で作業者に見せる状態文言を変える。
    statusDiv.textContent = firstRegisterMode
        ? t("registering")
        : t("sending");

    // 通信先ServletやDB接続が応答しない場合でも、画面が送信中のまま固定されないようタイムアウトを設定する。
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), QR_REQUEST_TIMEOUT_MS);

    fetch("<%= request.getContextPath() %>/Qrcodoscan", {
        // Qrcodoscan ServletへQRCode文字列、作業種別、保持中作業名をPOSTする。
        method: "POST",
        credentials: "include",
        signal: controller.signal,
        headers: {
            "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
        },
        body:
            "qrcodo=" + encodeURIComponent(currentText) +
            "&worktype=" + encodeURIComponent(workType) +
            "&savedWork=" + encodeURIComponent(savedWork)
    })
    .then(res => {
        // HTTP 401/400/500でもfetch自体は成功扱いになるため、本文とステータスをセットで判定する。
        return res.text().then(text => handleResponse(text.trim(), res.status));
    })
    .catch(error => {
        // AbortControllerで中断した場合は、通信エラーではなく応答待ちタイムアウトとして案内する。
        statusDiv.textContent = error.name === "AbortError"
            ? t("requestTimeout")
            : t("communicationError");
        enableAllButtons();
    })
    .finally(() => {
        // 正常・異常どちらでもタイムアウト監視を解除し、後続操作へ影響しないようにする。
        clearTimeout(timeoutId);
    });
}

/* ======================================================
   サーバー応答処理
====================================================== */

function handleResponse(res, httpStatus) {
    // セッション切れやサーバー例外など、Servletが返す業務用エラーコードを先に判定する。
    if (res === "SESSION_TIMEOUT" || (httpStatus === 401 && !res)) {
        statusDiv.textContent = t("sessionTimeout");
        clearFixedModeStorage();
        setTimeout(() => location.reload(), 1200);
        return;
    }

    if (res === "QR_EMPTY") {
        statusDiv.textContent = t("qrEmpty");
        enableAllButtons();
        return;
    }

    if (res === "WORK_NOT_SELECTED") {
        statusDiv.textContent = t("workNotSelected");
        clearFixedModeStorage();
        enableAllButtons();
        return;
    }

    if (res === "SERVER_ERROR" || (httpStatus >= 500 && !res)) {
        statusDiv.textContent = t("serverError");
        enableAllButtons();
        return;
    }

    // ログイン成功時はsessionが更新されるため、画面を再読み込みしてログイン状態を反映する。
    if (res === "LOGIN_OK") {
        statusDiv.textContent = t("loginSuccess");
        setTimeout(() => location.reload(), 1000);
        return;
    }

    if (res === "USER_NG") {
        // PIN不一致などでログインできなかった場合も、再読取できるよう画面を戻す。
        statusDiv.textContent = t("loginFail");
        setTimeout(() => location.reload(), 1000);
        return;
    }

    if (res === "STOP_INSERT") {
        // 停止処理後に登録再開可能な状態へ戻す。通常読取と固定QRで戻し先を分ける。
        stopBtn.style.display = "inline-block";
        stopBtn.disabled = false;

        if (scanMode === "camera") {
            statusDiv.textContent = t("resumedCamera");
            setTimeout(() => startScan(), 700);
        } else {
            showFixedPanel();
            enableAllButtons();
            statusDiv.textContent = t("resumedFixed");
        }
        return;
    }

    if (res === "INSERT_OK" || res === "START_INSERT") {
        // 登録成功時の処理。通常スキャンは次QRへ、固定QRは追加登録継続へ進める。
        stopBtn.style.display = "inline-block";
        stopBtn.disabled = false;

        if (scanMode === "camera") {
            statusDiv.textContent = t("nextQr");

            hideWorkButtons();
            confirmBtn.style.display = "none";

            setTimeout(() => startScan(), 700);
        } else {
            // 1回登録した後は「＋ 追加登録」にする
            firstRegisterMode = false;

            saveFixedModeStorage();

            showFixedPanel();
            enableAllButtons();

            statusDiv.textContent = t("addCompleted");
        }
        return;
    }

    statusDiv.textContent = t("unknownResponse") + res;
    // 想定外レスポンスでも画面を操作不能にしないようボタン状態を戻す。
    enableAllButtons();
}

/* ======================================================
   作業ボタン
====================================================== */

btn_molding.onclick = () => selectWork("成形", "molding");
btn_assembly.onclick = () => selectWork("組立", "assembly");
btn_inspection.onclick = () => selectWork("検査", "inspection");
btn_moldchange.onclick = () => selectWork("型替", "moldchange");

function selectWork(name, type) {
    // 選択した作業名を表示・保存し、対応する作業タイプをServletへ送信する。
    currentWork = name;
    localStorage.setItem("currentWork", currentWork);
    updateLoginStatus();
    sendQR(type);
}

/* ======================================================
   固定QRモードボタン
====================================================== */

addRegisterBtn.onclick = () => {
    // 固定QRが保持されていない場合は追加登録できないため、作業者へ案内して止める。
    if (!currentText) {
        statusDiv.textContent = t("needReadQr");
        updateAddRegisterButtonState();
        return;
    }

    if (addRegisterCooldown) {
        // 登録直後の連打を防ぐため、一定時間は追加登録を受け付けない。
        statusDiv.textContent = t("addCooldown");
        updateAddRegisterButtonState();
        return;
    }

    const message = t("addConfirmMessage").replace("{code}", currentText);
    // 登録前に保持中QRを表示して確認し、誤った品番の連続登録を防止する。
    const ok = window.confirm(message);

    if (!ok) {
        statusDiv.textContent = t("addCanceled");
        return;
    }

    addRegisterCooldown = true;
    // 送信直前にクールダウンを開始し、通信中の二重押下も防止する。
    updateAddRegisterButtonState();

    sendQR("confirm");

    setTimeout(() => {
        addRegisterCooldown = false;
        updateAddRegisterButtonState();
    }, ADD_REGISTER_COOLDOWN_MS);
};

rescanFixedBtn.onclick = () => {
    // 固定QRを破棄して通常カメラスキャンへ戻し、別のQRを読み取れる状態にする。
    scanMode = "camera";
    firstRegisterMode = false;
    addRegisterCooldown = false;

    clearFixedModeStorage();

    resetReadState();
    showVideoArea();
    startScan();
};

/* ======================================================
   停止ボタン
====================================================== */

stopBtn.onclick = () => {
    // 作業停止をServletへ送信し、固定QR状態も破棄して次QRから再開できるようにする。
    console.log("STOP押された");
    stopBtn.disabled = true;
    const savedWork = localStorage.getItem("currentWork") || "";

    fetch("<%= request.getContextPath() %>/Qrcodoscan", {
        // mode=stopはQrcodoscan Servlet側で停止記録として扱う。
        method: "POST",
        headers: {
            "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
        },
        body: "mode=stop&savedWork=" + encodeURIComponent(savedWork)
    })
    .then(res => res.text())
    .then(text => {
        console.log("STOP送信:", text);

        // 停止操作でもセッション切れが起きる可能性があるため、登録処理と同じ案内を行う。
        if (text.trim() === "SESSION_TIMEOUT") {
            statusDiv.textContent = t("sessionTimeout");
            clearFixedModeStorage();
            setTimeout(() => location.reload(), 1200);
            return;
        }

        clearFixedModeStorage();

        statusDiv.textContent = t("stopDone");
    })
    .catch(() => {
        statusDiv.textContent = t("stopError");
        stopBtn.disabled = false;
    });
};

/* ======================================================
   確認ボタン
====================================================== */

confirmBtn.onclick = () => sendQR("confirm");

/* ======================================================
   言語ボタン
====================================================== */

if (langJaBtn) {
    langJaBtn.onclick = () => {
        // 日本語へ切り替え、選択言語を保存して次回表示時も維持する。
        currentLang = "ja";
        localStorage.setItem("qr_lang", currentLang);
        applyLanguage();
        saveFixedModeStorage();
    };
}

if (langViBtn) {
    langViBtn.onclick = () => {
        // ベトナム語へ切り替え、選択言語を保存して次回表示時も維持する。
        currentLang = "vi";
        localStorage.setItem("qr_lang", currentLang);
        applyLanguage();
        saveFixedModeStorage();
    };
}

/* ======================================================
   ログイン表示更新
====================================================== */

function updateLoginStatus() {
    // 未ログイン時はログイン状態表示を更新しない。ログイン案内はapplyLanguage側で表示する。
    if (!userName) return;

    const suffix = t("loggedInSuffix");

    // 作業種別が選択済みの場合は「作業：名前：ログイン中」の形で表示する。
    loginStatus.textContent =
        currentWork
            ? currentWork + "：" + userName + "：" + suffix
            : userName + "：" + suffix;
}
</script>

</body>
</html>
