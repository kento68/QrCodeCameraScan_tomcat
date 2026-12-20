package util;

/*
 * form入力値の正規化を行う共通ユーティリティ。
 * Servlet側で必ず再チェックすることで、JavaScript無効時でも表記ゆれと不正文字登録を防止する。
 */
public final class FormValueNormalizer {

    private static final String FULL_WIDTH_KATAKANA =
            "。「」、・ヲァィゥェォャュョッーアイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワン゛゜";
    private static final String HALF_WIDTH_KATAKANA =
            "｡｢｣､･ｦｧｨｩｪｫｬｭｮｯｰｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾉﾊﾋﾌﾍﾎﾏﾐﾑﾒﾓﾔﾕﾖﾗﾘﾙﾚﾛﾜﾝﾞﾟ";

    private FormValueNormalizer() {
    }

    // ------------------------------------------------------------
    // 処理概要：form入力値をDB登録前に正規化する
    // 目的　　：表記ゆれ、登録エラー、画面表示不具合を防止する
    // 処理内容：前後スペース除去、半角変換、不正文字チェックを行う
    // ------------------------------------------------------------
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        StringBuilder normalized = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);

            // 全角スペースは半角スペースへ統一する。
            if (ch == '\u3000') {
                normalized.append(' ');
                continue;
            }

            // 全角英数字・全角記号を半角へ変換し、検索条件と登録値の表記ゆれを防止する。
            if (ch >= '\uFF01' && ch <= '\uFF5E') {
                normalized.append((char) (ch - 0xFEE0));
                continue;
            }

            // タブ、改行、制御文字は画面表示やCSV出力を崩すため半角スペースへ置換する。
            if (Character.isISOControl(ch)) {
                normalized.append(' ');
                continue;
            }

            normalized.append(toHalfWidthKatakana(ch));
        }

        return normalized.toString()
                .replaceAll("[<>\"'`\\\\;&|]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    // 画面表示用に、登録済み文字列のカタカナだけを半角へ統一する。
    public static String normalizeForDisplay(String value) {
        if (value == null) {
            return "";
        }

        StringBuilder normalized = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {
            normalized.append(toHalfWidthKatakana(value.charAt(i)));
        }

        return normalized.toString();
    }

    // 全角カタカナ・一部全角記号を半角カタカナへ変換する。
    private static String toHalfWidthKatakana(char ch) {
        switch (ch) {
            case 'ガ': return "ｶﾞ";
            case 'ギ': return "ｷﾞ";
            case 'グ': return "ｸﾞ";
            case 'ゲ': return "ｹﾞ";
            case 'ゴ': return "ｺﾞ";
            case 'ザ': return "ｻﾞ";
            case 'ジ': return "ｼﾞ";
            case 'ズ': return "ｽﾞ";
            case 'ゼ': return "ｾﾞ";
            case 'ゾ': return "ｿﾞ";
            case 'ダ': return "ﾀﾞ";
            case 'ヂ': return "ﾁﾞ";
            case 'ヅ': return "ﾂﾞ";
            case 'デ': return "ﾃﾞ";
            case 'ド': return "ﾄﾞ";
            case 'バ': return "ﾊﾞ";
            case 'ビ': return "ﾋﾞ";
            case 'ブ': return "ﾌﾞ";
            case 'ベ': return "ﾍﾞ";
            case 'ボ': return "ﾎﾞ";
            case 'パ': return "ﾊﾟ";
            case 'ピ': return "ﾋﾟ";
            case 'プ': return "ﾌﾟ";
            case 'ペ': return "ﾍﾟ";
            case 'ポ': return "ﾎﾟ";
            case 'ヴ': return "ｳﾞ";
            default:
                break;
        }

        int index = FULL_WIDTH_KATAKANA.indexOf(ch);
        if (index >= 0) {
            return String.valueOf(HALF_WIDTH_KATAKANA.charAt(index));
        }

        return String.valueOf(ch);
    }
}
