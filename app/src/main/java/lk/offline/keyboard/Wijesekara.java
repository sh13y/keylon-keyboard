package lk.offline.keyboard;

/** Turns Wijesekara typing order (kombuva first) into correct Unicode order. Pure function. */
public final class Wijesekara {
    private Wijesekara() {}

    private static final String KOMBUVA = "ෙ", HAL = "\u0DCA", JOIN = "\u0DCA\u200D";

    /** The keys, in the order of the Sri Lankan standard SLS 1134. ත, ල and ග have moved in to fit a phone. */
    static final String[][] KEYS = {
        {"ු","අ","ැ","ර","එ","හ","ම","ස","ද","ච"},
        {"්","ි","ා","ෙ","ට","ය","ව","න","ක","ත"},
        {"ඤ","ං","ජ","ඩ","ඉ","බ","ප","ල","ග"}
    };
    static final String[][] SHIFTED = {
        {"ූ","උ","ෑ","ඍ","ඔ","ශ","ඹ","ෂ","ධ","ඡ"},
        {"ෟ","ී","ෘ","ෆ","ඨ","\u0DCA\u200Dය","ළු","ණ","ඛ","ථ"},
        {"ඥ","ඃ","ඣ","ඪ","ඊ","භ","ඵ","ළ","ඝ"}
    };

    // {typed sequence, single Unicode letter}
    private static final String[][] SINGLE = {
        {"අා","ආ"}, {"අැ","ඇ"}, {"අෑ","ඈ"}, {"උෟ","ඌ"}, {"ඍෘ","ඎ"}, {"එ්","ඒ"}, {"ඔ්","ඕ"}, {"ඔෟ","ඖ"},
        {"\u0DD9\u0DCA","\u0DDA"}, {"\u0DD9\u0DCF","\u0DDC"}, {"\u0DDC\u0DCA","\u0DDD"},
        {"\u0DD9\u0DDF","\u0DDE"}, {"ෘෘ","ෲ"}, {"ුු","ූ"}, {"ිි","ී"}
    };

    public static String convert(String typed) {
        StringBuilder out = new StringBuilder();
        int pending = 0;                       // kombuvas waiting for their consonant
        for (int i = 0; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (c == 'ෙ') { pending++; continue; }
            if (pending > 0 && c == 'එ') { out.append('ඓ'); pending = 0; continue; }
            out.append(c);
            if (pending > 0 && Translit.isConsonant(c)) {
                // keep a rakaransaya or yansaya with its consonant
                while (typed.startsWith(JOIN, i + 1) && i + 3 < typed.length()) {
                    out.append(typed, i + 1, i + 4);
                    i += 3;
                }
                out.append(pending > 1 ? "ෛ" : KOMBUVA);
                pending = 0;
            }
        }
        for (; pending > 0; pending--) out.append(KOMBUVA);
        String s = out.toString();
        for (String[] j : SINGLE) s = s.replace(j[0], j[1]);
        return s;
    }

    /** How many characters one backspace takes: ්‍ර, ්‍ය, ර්‍ and ළු each came from one key. */
    static int lastKey(CharSequence typed) {
        int n = typed.length();
        String s = typed.toString();
        if (n >= 3 && s.startsWith(JOIN, n - 3)) return 3;
        if (s.endsWith(JOIN)) return n >= 3 && s.charAt(n - 3) == 'ර' ? 3 : 2;
        if (s.endsWith("ළු")) return 2;
        return n > 0 ? 1 : 0;
    }
}
