package lk.offline.keyboard;

/** Turns Wijesekara typing order (kombuva first) into correct Unicode order. Pure function. */
public final class Wijesekara {
    private Wijesekara() {}

    private static final String KOMBUVA = "ෙ";
    // {typed sequence, single Unicode letter}
    private static final String[][] JOIN = {
        {"අා","ආ"}, {"අැ","ඇ"}, {"අෑ","ඈ"}, {"උෟ","ඌ"}, {"ඍෘ","ඎ"}, {"එ්","ඒ"}, {"ඔ්","ඕ"}, {"ඔෟ","ඖ"},
        {"\u0DD9\u0DCA","\u0DDA"}, {"\u0DD9\u0DCF","\u0DDC"}, {"\u0DDC\u0DCA","\u0DDD"},
        {"\u0DD9\u0DDF","\u0DDE"}, {"ෘෘ","ෲ"}
    };

    private static boolean isConsonant(char c) { return c >= 'ක' && c <= 'ෆ'; }

    public static String convert(String typed) {
        StringBuilder out = new StringBuilder();
        int pending = 0;                       // kombuvas waiting for their consonant
        for (int i = 0; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (c == 'ෙ') { pending++; continue; }
            if (pending > 0 && c == 'එ') { out.append('ඓ'); pending = 0; continue; }
            out.append(c);
            if (pending > 0 && isConsonant(c)) {
                // keep a rakaransaya or yansaya with its consonant
                while (typed.startsWith("\u0DCA\u200D", i + 1) && i + 3 < typed.length()) {
                    out.append(typed, i + 1, i + 4);
                    i += 3;
                }
                out.append(pending > 1 ? "ෛ" : KOMBUVA);
                pending = 0;
            }
        }
        for (; pending > 0; pending--) out.append(KOMBUVA);
        String s = out.toString();
        for (String[] j : JOIN) s = s.replace(j[0], j[1]);
        return s;
    }
}
