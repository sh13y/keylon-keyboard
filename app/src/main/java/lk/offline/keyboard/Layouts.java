package lk.offline.keyboard;

import java.util.HashMap;
import java.util.Map;

/** What is on the keys, and what a long press on them offers. The first choice is also the small hint on the key. */
final class Layouts {
    private Layouts() {}

    static final int SINGLISH = 0, WIJESEKARA = 1, ENGLISH = 2;
    static final String[] BADGE = {"සි", "විජේ", "En"}, NAME = {"සිංහල", "විජේසේකර", "English"};

    static final String[] LATIN = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final String[] SIGNS = {"1234567890", "@#_&-+=()", "*\"':;!?"};
    private static final String SIGNS_BELOW_NUMBERS = "%\\|=[]<>{}";      // the digits have their own row then

    static final String[][] SYMBOLS_1 = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","රු","_","&","-","+","(",")","/"},
        {"*","\"","'",":",";","!","?"}
    };
    static final String[][] SYMBOLS_2 = {
        {"~","`","|","•","√","π","÷","×","§","∆"},
        {"£","$","€","¥","^","°","=","{","}","\\"},
        {"%","©","™","<",">","[","]"}
    };

    static final String[] JOINED = {
        "\u0DCA\u200Dර", "\u0DCA\u200Dය", "ර\u0DCA\u200D", "ක\u0DCA\u200Dෂ", "න\u0DCA\u200Dද", "න\u0DCA\u200Dධ", "ණ\u0DCA\u200Dඩ",
        "ට\u0DCA\u200Dඨ", "ත\u0DCA\u200Dව", "\u200D"
    };

    private static final Map<String, String[]> ENGLISH_MORE = table("a àáâäãåæ", "c ç", "e èéêë", "i ìíîï", "n ñ", "o òóôöõøœ", "s ßš", "u ùúûü", "y ýÿ", "z žźż");

    /** Every Sinhala letter belongs to a key here, so each can be typed without knowing its combination. */
    private static final Map<String, String[]> SINGLISH_MORE = table(
        "q දධඳ", "w ව", "e එඒඓ", "r රඍඎ", "t ටතථඨ", "y ය", "u උඌඖ", "i ඉඊ", "o ඔඕඖ", "p පඵ",
        "a අආඇඈඓඖ", "s සශෂ", "d ඩදධඪඬඳ", "f ෆ", "g ගඝඟඥ", "h හඃ", "j ජඣඦ", "k කඛඤ", "l ලළඏඐ",
        "z ඟඬඳඹඦඤඥ", "x ංඞඃ", "c කචඡ", "v ව", "b බභඹ", "n නණංඤඥඟ", "m මඹං");

    private static final String[][] WIJESEKARA_MORE = {
        {"1", "2", "3", "4 \u0DCA\u200Dර ර\u0DCA\u200D ඎ", "5 ඓ", "6 ඃ", "7 ඹ", "8", "ඳ 9", "0"},
        {"@", "#", "_", "& ෛ", "-", "+ \u0DCA\u200Dය", "(", ") ං", "= ක\u0DCA\u200Dෂ", "/"},
        {"* ඥ", "ඞ ඃ \"", "ඦ '", "ඬ", ":", "; ඹ", "!", "? ඏ ඐ", "ඟ ඥ"}
    };

    private static final Map<String, String[]> SYMBOL_MORE = words(
        "1 ½ ⅓ ¼ ¹", "2 ² ⅔", "3 ³ ¾", "4 ⁴", "0 ⁰ ∞", "@ ® ©", "# № ♯", "රු $ € £ ¥ ₹", "- – — ·", "+ ±", "( [ { <", ") ] } >", "/ \\ |",
        "* † ★ ×", "\" “ ” „ « »", "' ‘ ’ `", "; …", "! ¡", "? ¿", "& §", "• ✓ → ← ↑ ↓ ▪", "= ≠ ≈ ≤ ≥", "< ≤ «", "> ≥ »", "% ‰", "£ ₤", "$ ¢", "© ®", "§ ¶", "° ′ ″");

    /** Long-press choices for a full stop; the kunddaliya ෴ is the old Sinhala full stop. */
    static String[] period(boolean sinhala) {
        return (sinhala ? "? ! … : ; ' \" ෴" : "? ! … : ; ' \" ,").split(" ");
    }

    /** "a àá" becomes a -> {à, á}. */
    private static Map<String, String[]> table(String... rows) {
        Map<String, String[]> map = new HashMap<>();
        for (String row : rows) map.put(row.substring(0, 1), row.substring(2).split("(?!^)"));
        return map;
    }

    private static Map<String, String[]> words(String... rows) {
        Map<String, String[]> map = new HashMap<>();
        for (String row : rows) map.put(row.substring(0, row.indexOf(' ')), row.substring(row.indexOf(' ') + 1).split(" "));
        return map;
    }

    /** Long-press choices of a letter key; empty if there are none. */
    static String[] more(int layout, int row, int column, boolean numberRow, boolean capital) {
        if (layout == WIJESEKARA) return WIJESEKARA_MORE[row][column].split(" ");
        String letter = LATIN[row].substring(column, column + 1);
        String sign = (row == 0 && numberRow ? SIGNS_BELOW_NUMBERS : SIGNS[row]).substring(column, column + 1);
        if (layout == SINGLISH) {
            String[] letters = SINGLISH_MORE.get(letter), all = new String[letters.length + 1];
            System.arraycopy(letters, 0, all, 0, letters.length);
            all[letters.length] = sign;
            return all;
        }
        String[] accents = ENGLISH_MORE.get(letter);
        String[] all = new String[accents == null ? 1 : accents.length + 1];
        all[0] = sign;
        for (int i = 1; i < all.length; i++) all[i] = capital ? accents[i - 1].toUpperCase(java.util.Locale.ROOT) : accents[i - 1];
        return all;
    }

    static String[] symbolMore(String symbol) { return SYMBOL_MORE.get(symbol); }
}
