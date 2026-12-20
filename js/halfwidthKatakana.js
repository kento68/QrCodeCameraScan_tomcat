/*
 * 画面表示用の全角カタカナ半角化処理。
 * JSPの静的文言、ボタン、placeholder、入力値の表示ゆれを防止する。
 */
(function () {
    // 全角カタカナと全角句読点を、画面表示用の半角文字へ変換する対応表。
    // 入力値、placeholder、alert/confirmの文言で同じ変換結果になるよう、この表に集約する。
    const kanaMap = {
        "ガ": "ｶﾞ", "ギ": "ｷﾞ", "グ": "ｸﾞ", "ゲ": "ｹﾞ", "ゴ": "ｺﾞ",
        "ザ": "ｻﾞ", "ジ": "ｼﾞ", "ズ": "ｽﾞ", "ゼ": "ｾﾞ", "ゾ": "ｿﾞ",
        "ダ": "ﾀﾞ", "ヂ": "ﾁﾞ", "ヅ": "ﾂﾞ", "デ": "ﾃﾞ", "ド": "ﾄﾞ",
        "バ": "ﾊﾞ", "ビ": "ﾋﾞ", "ブ": "ﾌﾞ", "ベ": "ﾍﾞ", "ボ": "ﾎﾞ",
        "パ": "ﾊﾟ", "ピ": "ﾋﾟ", "プ": "ﾌﾟ", "ペ": "ﾍﾟ", "ポ": "ﾎﾟ",
        "ヴ": "ｳﾞ",
        "。": "｡", "「": "｢", "」": "｣", "、": "､", "・": "･",
        "ヲ": "ｦ", "ァ": "ｧ", "ィ": "ｨ", "ゥ": "ｩ", "ェ": "ｪ", "ォ": "ｫ",
        "ャ": "ｬ", "ュ": "ｭ", "ョ": "ｮ", "ッ": "ｯ", "ー": "ｰ",
        "ア": "ｱ", "イ": "ｲ", "ウ": "ｳ", "エ": "ｴ", "オ": "ｵ",
        "カ": "ｶ", "キ": "ｷ", "ク": "ｸ", "ケ": "ｹ", "コ": "ｺ",
        "サ": "ｻ", "シ": "ｼ", "ス": "ｽ", "セ": "ｾ", "ソ": "ｿ",
        "タ": "ﾀ", "チ": "ﾁ", "ツ": "ﾂ", "テ": "ﾃ", "ト": "ﾄ",
        "ナ": "ﾅ", "ニ": "ﾆ", "ヌ": "ﾇ", "ネ": "ﾈ", "ノ": "ﾉ",
        "ハ": "ﾊ", "ヒ": "ﾋ", "フ": "ﾌ", "ヘ": "ﾍ", "ホ": "ﾎ",
        "マ": "ﾏ", "ミ": "ﾐ", "ム": "ﾑ", "メ": "ﾒ", "モ": "ﾓ",
        "ヤ": "ﾔ", "ユ": "ﾕ", "ヨ": "ﾖ",
        "ラ": "ﾗ", "リ": "ﾘ", "ル": "ﾙ", "レ": "ﾚ", "ロ": "ﾛ",
        "ワ": "ﾜ", "ン": "ﾝ", "゛": "ﾞ", "゜": "ﾟ"
    };

    // ------------------------------------------------------------
    // 処理概要：文字列内の全角カタカナを半角カタカナへ変換する
    // 目的　　：画面表示、検索条件、確認メッセージの表記ゆれを防止する
    // 注意点　：null、undefined、空文字は空文字として扱い、呼び出し側で例外が出ないようにする
    // ------------------------------------------------------------
    function toHalfWidthKatakanaText(value) {
        if (!value) {
            return "";
        }

        // 正規表現に該当する文字だけを置換し、漢字・ひらがな・英数字などはそのまま残す。
        return String(value).replace(/[ァ-ヴー。「」、・゛゜]/g, function (ch) {
            return kanaMap[ch] || ch;
        });
    }

    // ------------------------------------------------------------
    // 処理概要：画面内のテキストノードを一括で半角カタカナ表示へ変換する
    // 目的　　：JSPに直接書かれたボタン名、表題、説明文の表示形式を統一する
    // 注意点　：SCRIPT、STYLE、TEXTAREAは処理対象外にし、JavaScriptや入力中の値を壊さない
    // ------------------------------------------------------------
    function convertTextNodes(root) {
        const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
            acceptNode: function (node) {
                const parentName = node.parentNode ? node.parentNode.nodeName : "";
                // スクリプト、CSS、入力欄本文は文字列として意味が異なるため変換しない。
                if (["SCRIPT", "STYLE", "TEXTAREA"].includes(parentName)) {
                    return NodeFilter.FILTER_REJECT;
                }
                return NodeFilter.FILTER_ACCEPT;
            }
        });

        const nodes = [];
        // TreeWalkerの走査中に直接書き換えず、一度配列化してから変換する。
        // DOM走査中のノード変更による取りこぼしを避けるため。
        while (walker.nextNode()) {
            nodes.push(walker.currentNode);
        }

        // 画面に表示される静的テキストを半角カタカナへ統一する。
        nodes.forEach(function (node) {
            node.nodeValue = toHalfWidthKatakanaText(node.nodeValue);
        });
    }

    // ------------------------------------------------------------
    // 処理概要：placeholder、title、value属性の表示文字を半角カタカナへ変換する
    // 目的　　：入力補助文言やボタン表示も本文と同じ表記ルールに揃える
    // 注意点　：hidden値はServletへ渡す制御値のため、画面表示用変換の対象外にする
    // ------------------------------------------------------------
    function convertAttributes(root) {
        const elements = root.querySelectorAll("[placeholder], [title], [value]");
        elements.forEach(function (element) {
            // placeholderとtitleは画面表示専用の属性なので安全に変換する。
            ["placeholder", "title"].forEach(function (attr) {
                if (element.hasAttribute(attr)) {
                    element.setAttribute(attr, toHalfWidthKatakanaText(element.getAttribute(attr)));
                }
            });

            // INPUT/BUTTONの表示値のみ変換し、hiddenの業務パラメータは変更しない。
            if ((element.tagName === "INPUT" || element.tagName === "BUTTON") && element.type !== "hidden") {
                element.value = toHalfWidthKatakanaText(element.value);
            }
        });
    }

    // JSP内の個別正規化処理からも同じ変換関数を使えるよう、windowへ公開する。
    window.toHalfWidthKatakanaText = toHalfWidthKatakanaText;

    // 既存のalert/confirmを保持し、確認メッセージだけ半角カタカナ化してから表示する。
    const originalAlert = window.alert;
    const originalConfirm = window.confirm;

    // alertの表示文言を変換する。戻り値仕様はブラウザ標準のalertに合わせる。
    window.alert = function (message) {
        return originalAlert.call(window, toHalfWidthKatakanaText(message));
    };

    // confirmの表示文言を変換する。true/falseの戻り値は標準confirmの結果をそのまま返す。
    window.confirm = function (message) {
        return originalConfirm.call(window, toHalfWidthKatakanaText(message));
    };

    // DOM構築後に表示用テキストと属性を一括変換する。
    // JSP出力後に実行することで、Servletから渡された値やJSTL出力も対象にできる。
    document.addEventListener("DOMContentLoaded", function () {
        convertTextNodes(document.body);
        convertAttributes(document.body);
    });
})();
