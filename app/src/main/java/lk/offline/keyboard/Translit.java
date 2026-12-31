package lk.offline.keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Singlish (phonetic Latin) to Sinhala Unicode. Pure functions: holds and stores nothing.
 *
 * Some spellings are honestly ambiguous: "ng" is ඟ in ගඟ, ංග in සංගීත and න්ග in ඔවුන්ගේ. So the engine lists every
 * reading of what was typed, most likely first, and {@link Lexicon} picks the one that is a real word.
 */
public final class Translit {
    private Translit() {}

    private static final String HAL = "\u0DCA", ZWJ = "\u200D", JOIN = HAL + ZWJ;
    private static final int MAX_READINGS = 32;

    /** Every key combination for a consonant. The guide screen and the hints on the keys use this same table. */
    static final String[][] CONSONANTS = {
        {"k","ක"}, {"g","ග"}, {"c","ක"}, {"j","ජ"}, {"t","ට"}, {"d","ඩ"}, {"n","න"}, {"p","ප"}, {"b","බ"}, {"m","ම"},
        {"y","ය"}, {"r","ර"}, {"l","ල"}, {"w","ව"}, {"v","ව"}, {"s","ස"}, {"h","හ"}, {"f","ෆ"}, {"q","ද"}, {"ck","ක"},
        {"ch","ච"}, {"th","ත"}, {"dh","ද"}, {"sh","ශ"},
        // the strong letters: a capital, or an extra h
        {"K","ඛ"}, {"G","ඝ"}, {"C","ඡ"}, {"J","ඣ"}, {"T","ඨ"}, {"D","ඪ"}, {"P","ඵ"}, {"B","භ"}, {"N","ණ"}, {"L","ළ"}, {"S","ෂ"},
        {"kh","ඛ"}, {"gh","ඝ"}, {"jh","ඣ"}, {"ph","ඵ"}, {"bh","භ"}, {"chh","ඡ"}, {"thh","ථ"}, {"dhh","ධ"}, {"shh","ෂ"},
        {"Kh","ඛ"}, {"Gh","ඝ"}, {"Ch","ඡ"}, {"Jh","ඣ"}, {"Th","ථ"}, {"Dh","ධ"}, {"Ph","ඵ"}, {"Bh","භ"}, {"Sh","ෂ"},
        // z makes the half-nasal letters, and so does a doubled n or m
        {"zg","ඟ"}, {"zd","ඬ"}, {"zdh","ඳ"}, {"zq","ඳ"}, {"zb","ඹ"}, {"zj","ඦ"}, {"zk","ඤ"}, {"zh","ඥ"},
        {"nng","ඟ"}, {"nnd","ඬ"}, {"nndh","ඳ"}, {"mmb","ඹ"}, {"nnj","ඦ"},
        {"KN","ඤ"}, {"Kn","ඤ"}, {"GN","ඥ"}, {"Gn","ඥ"}
    };

    /** {latin, letter, sign}. */
    static final String[][] VOWELS = {
        {"a","අ",""}, {"aa","ආ","ා"}, {"ae","ඇ","ැ"}, {"A","ඇ","ැ"}, {"aee","ඈ","ෑ"}, {"Aa","ඈ","ෑ"}, {"AA","ඈ","ෑ"}, {"Ae","ඈ","ෑ"},
        {"i","ඉ","ි"}, {"ii","ඊ","ී"}, {"I","ඊ","ී"}, {"Ii","ඊ","ී"}, {"II","ඊ","ී"},
        {"u","උ","ු"}, {"uu","ඌ","ූ"}, {"U","ඌ","ූ"}, {"Uu","ඌ","ූ"}, {"UU","ඌ","ූ"},
        {"e","එ","ෙ"}, {"ee","ඒ","ේ"}, {"E","ඒ","ේ"}, {"ea","ඒ","ේ"}, {"Ee","ඒ","ේ"}, {"EE","ඒ","ේ"},
        {"o","ඔ","ො"}, {"oo","ඕ","ෝ"}, {"O","ඕ","ෝ"}, {"Oo","ඕ","ෝ"}, {"OO","ඕ","ෝ"},
        {"ai","ඓ","ෛ"}, {"au","ඖ","ෞ"}, {"R","ඍ","ෘ"}, {"Ru","ඎ","ෲ"}, {"RR","ඎ","ෲ"}
    };

    /** Signs that need no vowel. */
    static final String[][] SIGNS = {{"x","ං"}, {"zn","ං"}, {"H","ඃ"}, {"X","ඞ"}};

    private static final Map<String, String> C = new HashMap<>(), SIGN = new HashMap<>();
    private static final Map<String, String[]> V = new HashMap<>();
    static {
        for (String[] r : CONSONANTS) C.put(r[0], r[1]);
        for (String[] r : VOWELS) V.put(r[0], r);
        for (String[] r : SIGNS) SIGN.put(r[0], r[1]);
    }

    private static final Set<Character> PLAIN_CAPITALS = new LinkedHashSet<>(Arrays.asList('F','M','Q','V','W','Y','Z'));

    /** The most likely reading, without a dictionary. */
    public static String convert(String typed) { return readings(typed).get(0); }

    /** Every reading of the typed letters, most likely first. Never empty. */
    public static List<String> readings(String typed) {
        Reader r = new Reader(tidy(typed));
        r.at(0);
        return new ArrayList<>(r.all);
    }

    /** The same keys the way the tables have them. Every letter stays in its place. */
    private static String tidy(String typed) {
        StringBuilder s = new StringBuilder(typed);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (PLAIN_CAPITALS.contains(c)) s.setCharAt(i, Character.toLowerCase(c));
            // SH, KH, THH ... with the shift held down mean the same as Sh, Kh, Thh; after a vowel H is still ඃ
            else if (c == 'H' && i > 0 && "KGCJTDPBSkgcjtdpbszh".indexOf(s.charAt(i - 1)) >= 0) s.setCharAt(i, strong(s, i));
        }
        return s.toString();
    }

    /** tH, dH, sH mean Th, Dh, Sh: put the capital on the first letter, where the table expects it. */
    private static char strong(StringBuilder s, int h) {
        s.setCharAt(h - 1, s.charAt(h - 1) == 'z' || s.charAt(h - 1) == 'h'
                ? s.charAt(h - 1) : Character.toUpperCase(s.charAt(h - 1)));
        return 'h';
    }

    /** The word has a capital, or a letter taken from a key's hint: this person tells ණ from න, so every letter is meant. */
    static boolean careful(String typed) { return typed.chars().anyMatch(c -> c >= 'A' && c <= 'Z' || c > 0x7F); }

    /** What the next key would make of the letters before it, e.g. "t" then h = ත. Null when they do not combine. */
    public static String combination(String typed, String next) {
        Reader r = new Reader(tidy(typed + next));
        int i = 0;
        String key = r.key(0);
        while (i + key.length() < r.s.length()) { i += key.length(); key = r.key(i); }
        return i < typed.length() ? meaning(key) : null;              // the last combination began before this key
    }

    /** What one letter means on its own, for the hint on its key. */
    public static String meaning(String letter) {
        if (SIGN.containsKey(letter)) return SIGN.get(letter);
        if (V.containsKey(letter)) return V.get(letter)[1];
        if (C.containsKey(letter)) return C.get(letter);
        String small = letter.toLowerCase(java.util.Locale.ROOT);
        return small.equals(letter) ? null : meaning(small);
    }

    static boolean isConsonant(char c) { return c >= 'ක' && c <= 'ෆ'; }

    /** Walks the typed letters and branches wherever Sinhala has more than one spelling for them. */
    private static final class Reader {
        final String s;
        final Set<String> all = new LinkedHashSet<>();
        final StringBuilder out = new StringBuilder();

        Reader(String s) { this.s = s; }

        private String take(Map<String, ?> table, int i, int longest) {
            for (int n = Math.min(longest, s.length() - i); n > 0; n--) {
                String key = s.substring(i, i + n);
                if (table.containsKey(key)) return key;
            }
            return null;
        }
        private String consonant(int i) { return take(C, i, 4); }
        private String vowel(int i) { return take(V, i, 3); }

        /** The combination that starts here, or just the one letter. */
        String key(int i) {
            String c = consonant(i), sign = take(SIGN, i, 2), v = vowel(i);
            if (sign != null && (c == null || sign.length() >= c.length())) return sign;
            return c != null ? c : v != null ? v : s.substring(i, i + 1);
        }

        void at(int i) {
            if (all.size() >= MAX_READINGS) return;
            if (i >= s.length()) { all.add(out.toString()); return; }
            String c = consonant(i), sign = take(SIGN, i, 2);
            if (sign != null && (c == null || sign.length() >= c.length())) { put(SIGN.get(sign), i + sign.length()); return; }
            if (c != null) { letter(c, i, i + c.length()); return; }
            String v = vowel(i);
            if (v != null) { vowel(v, i, false); return; }
            char ch = s.charAt(i);
            if (ch == 'z' && i + 1 < s.length()) { base("ස", i + 1); return; }     // zoom = සූම්; a last z waits for its partner
            if (isConsonant(ch)) {                                                 // typed from the hint on a key
                String after = vowel(i + 1);
                out.append(ch);
                if (after != null) vowel(after, i + 1, true); else at(i + 1);
                out.setLength(out.length() - 1);
                return;
            }
            put(String.valueOf(ch), i + 1);
        }

        private void put(String text, int next) {
            int keep = out.length();
            out.append(text);
            at(next);
            out.setLength(keep);
        }

        /** One consonant key combination, with the other letters it could stand for. */
        private void letter(String key, int i, int next) {
            String own = C.get(key), after = consonant(next), follows = after == null ? "" : C.get(after);
            boolean open = after != null && vowel(next + after.length()) != null;      // that consonant has a vowel
            switch (key) {
                case "n": nasal(after, follows, open, next); return;
                case "m":
                    if (follows.equals("බ") && open) base("ඹ", next + after.length());
                    break;
                case "k":
                    if (follows.equals("න") && open && after.equals("n")) {
                        boolean first = out.length() == 0;
                        if (first) base("ඤ", next + 1);
                        base(own, next);
                        if (!first) base("ඤ", next + 1);
                        return;
                    }
                    break;
                case "g":
                    if (follows.equals("න") && open && after.equals("n")) base("ඥ", next + 1);
                    break;
                case "sh": {
                    boolean retroflex = out.toString().endsWith("ක" + HAL) || out.toString().endsWith("ෘ")
                            || follows.equals("ට") || follows.equals("ඨ") || follows.equals("ණ");
                    base(retroflex ? "ෂ" : "ශ", next);
                    base(retroflex ? "ශ" : "ෂ", next);
                    return;
                }
                case "y":
                    if (follows.equals("ය") && open) {                    // ayyaa = අය්යා or අයියා
                        put("ය" + HAL, next);
                        put("යි", next);
                        return;
                    }
                    break;
                case "t": case "d": case "c": case "s":                            // aettha, bauddha, paccha: the h is for both letters
                    if (after != null && after.startsWith(key + "h")) { put(C.get(key + "h") + HAL, next); if (!key.equals("s")) return; }
                    base(own, next);
                    if (key.equals("c")) base("ච", next);
                    return;
                case "B": base(own, next); base("ඹ", next); return;
                case "ph": base(own, next); base("ෆ", next); return;
                case "thh": base(own, next); put("ත" + HAL, i + 2); return;             // අත්හැර
            }
            base(own, next);
        }

        /** n before another consonant: ං, න් or a half-nasal letter. The order is how often each is used in real text. */
        private void nasal(String after, String follows, boolean open, int next) {
            if (after != null && !after.startsWith("z")) {
                int end = next + after.length();
                switch (follows) {
                    case "ග":
                        if (end == s.length()) put("ං", end);                                         // machang = මචං
                        if (open && s.charAt(end) == 'e') { base("න", next); base("ඟ", end); put("ං", next); return; }   // ඔවුන්ගේ
                        if (open) base("ඟ", end);
                        put("ං", next); base("න", next);
                        return;
                    case "ද":
                        if (open) base("ඳ", end);
                        base("න", next);
                        return;
                    case "ඩ":
                        if (open && end + 1 < s.length()) { base("ණ", next); base("ඬ", end); base("න", next); }       // මණ්ඩපය
                        else { base("න", next); base("ණ", next); if (open) base("ඬ", end); }                          // කරන්ඩ
                        return;
                    case "ට": base("න", next); base("ණ", next); return;
                    case "ඝ":
                        put("ං", next); base("න", next);
                        if (after.equals("gh")) { put("ං", next + 1); }                               // singha = සිංහ
                        return;
                    case "ක": case "ඛ": case "ච": case "ඡ": case "ජ": case "ඣ": case "හ": case "ශ": case "ෂ":
                        put("ං", next); base("න", next);
                        return;
                    case "ස": case "ව": case "ය": case "ර": case "ල": case "ම":
                        base("න", next); put("ං", next);
                        return;
                }
            }
            base("න", next);
        }

        /** Writes a consonant, then its vowel sign, a joined ර or ය, or hal (්). */
        private void base(String letter, int next) {
            int keep = out.length();
            out.append(letter);
            String v = vowel(next);
            char n = next < s.length() ? s.charAt(next) : 0;
            boolean joins = (n == 'r' || n == 'y') && vowel(next + 1) != null && !letter.equals("ර") && !letter.equals("ය");
            if (v != null) {
                vowel(v, next, true);
            } else if (joins && n == 'r' && s.startsWith("ru", next)) {        // kru = කෘ, kruu = කෲ
                String r = vowel(next + 1);
                boolean isLong = !r.equals("u");
                put(isLong ? "ෲ" : "ෘ", next + 1 + r.length());
            } else if (joins) {
                boolean loose = n == 'r' && "නණලළම".contains(letter);        // හෙන්රි, but තාම්‍ර is a second reading
                out.append(loose ? HAL : JOIN);
                base(n == 'r' ? "ර" : "ය", next + 1);
                if (loose && letter.equals("ම")) {
                    out.setLength(keep + letter.length());
                    out.append(JOIN);
                    base("ර", next + 1);
                }
            } else {
                put(HAL, next);
            }
            out.setLength(keep);
        }

        /** Writes a vowel as a sign or a letter. Two vowels in a row get the ය or ව that Sinhala puts between them. */
        private void vowel(String key, int i, boolean sign) {
            String[] row = V.get(key);
            int next = i + key.length(), form = sign ? 2 : 1;
            boolean last = next >= s.length(), vowelNext = !last && vowel(next) != null;
            if (key.equals("ai") || key.equals("au")) {
                String a = sign ? "" : "අ";
                String[] split = key.equals("ai") ? new String[] {a + "යි"} : new String[] {a + "වු", a + "ව" + HAL};
                if (last) {                                                                               // hodhai = හොදයි
                    for (int k = split.length - 1; k >= 0; k--) put(split[k], next);
                    if (out.length() < 2) put(row[form], next);                                           // or just the letter: ඓ, කෛ
                    return;
                }
                if (vowelNext) { for (String t : split) glide(t, key.charAt(1), next); return; }
                put(row[form], next);                                                                     // daivaya = දෛවය
                for (String t : split) put(t, next);                                                      // kaudha = කවුද
                return;
            }
            if (key.equals("o") && s.startsWith("u", next) && !s.startsWith("uu", next)) {                 // ou = ඔවු, ඔව්
                String o = V.get("o")[form];
                boolean end = next + 1 >= s.length();
                put(o + (end ? "ව" + HAL : "වු"), next + 1);
                put(o + (end ? "වු" : "ව" + HAL), next + 1);
                put(V.get("au")[form], next + 1);
                return;
            }
            glide(row[form], key.charAt(key.length() - 1), next);
        }

        private void glide(String text, char lastVowel, int next) {
            String v = next < s.length() ? vowel(next) : null;
            if (v == null || v.startsWith("R")) { put(text, next); return; }
            char c = Character.toLowerCase(lastVowel), n = Character.toLowerCase(v.charAt(0));
            String between = n == c ? null : n == 'i' ? "ය" : "ie".indexOf(c) >= 0 ? "ය" : "uo".indexOf(c) >= 0 ? "ව" : null;
            int keep = out.length();
            out.append(text);
            if (between != null) {
                out.append(between);
                vowel(v, next, true);
                out.setLength(keep + text.length());
            }
            at(next);                       // or keep them apart: හෙට්ටිආරච්චි
            out.setLength(keep);
        }
    }
}
