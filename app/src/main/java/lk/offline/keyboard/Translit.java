package lk.offline.keyboard;

/** Singlish (phonetic Latin) to Sinhala Unicode. Pure function: holds and stores nothing. */
public final class Translit {
    private Translit() {}

    private static final String HAL = "\u0DCA";
    private static final String ZWJ = "\u200D";

    // longest keys first
    private static final String[][] CONSONANTS = {
        {"nndh","ඳ"}, {"nng","ඟ"}, {"nnd","ඬ"}, {"nnj","ඦ"}, {"mmb","ඹ"},
        {"kh","ඛ"}, {"gh","ඝ"}, {"ch","ච"}, {"Ch","ඡ"}, {"jh","ඣ"},
        {"th","ත"}, {"Th","ථ"}, {"dh","ද"}, {"Dh","ධ"}, {"ph","ඵ"}, {"bh","භ"},
        {"sh","ශ"}, {"Sh","ෂ"}, {"GN","ඥ"}, {"KN","ඤ"},
        {"k","ක"}, {"g","ග"}, {"c","ච"}, {"j","ජ"}, {"t","ට"}, {"T","ඨ"}, {"d","ඩ"}, {"D","ඪ"},
        {"N","ණ"}, {"n","න"}, {"p","ප"}, {"b","බ"}, {"m","ම"}, {"y","ය"}, {"r","ර"},
        {"l","ල"}, {"L","ළ"}, {"w","ව"}, {"v","ව"}, {"s","ස"}, {"S","ෂ"}, {"h","හ"}, {"f","ෆ"}
    };

    // {latin, independent vowel, dependent sign}
    private static final String[][] VOWELS = {
        {"aee","ඈ","ෑ"}, {"Aa","ඈ","ෑ"}, {"aa","ආ","ා"}, {"ae","ඇ","ැ"}, {"ai","ඓ","ෛ"}, {"au","ඖ","ෞ"},
        {"ii","ඊ","ී"}, {"uu","ඌ","ූ"}, {"ee","ඒ","ේ"}, {"oo","ඕ","ෝ"}, {"Ru","ඍ","ෘ"},
        {"a","අ",""}, {"A","ඇ","ැ"}, {"i","ඉ","ි"}, {"u","උ","ු"}, {"e","එ","ෙ"}, {"o","ඔ","ො"},
        {"R","ඍ","ෘ"}
    };

    private static final String LOWERABLE = "BCEFGHIJKMOPQUVWYZ";

    private static String[] match(String[][] table, String s, int at) {
        for (String[] row : table) if (s.startsWith(row[0], at)) return row;
        return null;
    }

    public static String convert(String in) {
        StringBuilder src = new StringBuilder(in);
        // Capitals with no special meaning behave as small letters (GN and KN are kept).
        for (int i = 0; i < src.length(); i++) {
            if (src.indexOf("GN", i) == i || src.indexOf("KN", i) == i) { i++; continue; }
            char c = src.charAt(i);
            if (c != 'H' && LOWERABLE.indexOf(c) >= 0) src.setCharAt(i, Character.toLowerCase(c));
        }
        String s = src.toString();
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch == 'x') { out.append('ං'); i++; continue; }
            if (ch == 'H') { out.append('ඃ'); i++; continue; }
            if (ch == 'X') { out.append('ඞ'); i++; continue; }

            String[] c = match(CONSONANTS, s, i);
            if (c != null) {
                i += c[0].length();
                out.append(c[1]);
                // rakaransaya / yansaya: consonant + r|y + vowel
                if (i < s.length() && !c[0].equals("r")) {
                    char n = s.charAt(i);
                    if ((n == 'r' || n == 'y') && match(VOWELS, s, i + 1) != null) {
                        out.append(HAL).append(ZWJ).append(n == 'r' ? 'ර' : 'ය');
                        i++;
                    }
                }
                String[] v = match(VOWELS, s, i);
                if (v != null) { out.append(v[2]); i += v[0].length(); }
                else out.append(HAL);
                continue;
            }
            String[] v = match(VOWELS, s, i);
            if (v != null) { out.append(v[1]); i += v[0].length(); continue; }
            out.append(ch);
            i++;
        }
        return out.toString();
    }
}
