package lk.offline.keyboard;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Common Sinhala words with how often they are used. Works offline and never changes: what you type is not added here.
 *
 * It picks the right reading of an ambiguous Singlish spelling, completes words, and finds the usual spelling of a word
 * that was typed the way it sounds (න for ණ, ල for ළ, a short vowel for a long one).
 *
 * File format (made by tools/MakeLexicon.java): for every word one byte 1-127 for its weight, 4 x log2(uses), then one byte
 * per letter (0x80-0xFF = U+0D80-U+0DFF) or 0x00 for the joiner after a hal. Words are sorted by {@link #key}.
 */
public final class Lexicon {
    private static final char HAL = '\u0DCA', ZWJ = '\u200D';

    private final byte[] data;
    private final int[] start;          // where each word's weight byte is, plus the end
    private final int count;
    private final int[] joined;         // words with a vowel letter inside: නුවරඑළිය, අත්අඩංගුවට

    private Lexicon(byte[] data) {
        this.data = data;
        int n = 0;
        for (byte b : data) if (b > 0) n++;
        start = new int[n + 1];
        n = 0;
        for (int i = 0; i < data.length; i++) if (data[i] > 0) start[n++] = i;
        start[n] = data.length;
        count = n;
        int[] found = new int[count];
        int f = 0;
        for (int i = 0; i < count; i++)
            for (int k = start[i] + 2; k < start[i + 1]; k++)
                if ((data[k] & 0xFF) >= 0x85 && (data[k] & 0xFF) <= 0x96) { found[f++] = i; break; }
        joined = Arrays.copyOf(found, f);
    }

    public static Lexicon read(InputStream in) throws IOException {
        ByteArrayOutputStream all = new ByteArrayOutputStream(400_000);
        byte[] buffer = new byte[16384];
        for (int n; (n = in.read(buffer)) > 0; ) all.write(buffer, 0, n);
        return new Lexicon(all.toByteArray());
    }

    public int size() { return count; }

    private String word(int i) {
        char[] c = new char[start[i + 1] - start[i] - 1];
        for (int k = 0; k < c.length; k++) {
            int b = data[start[i] + 1 + k] & 0xFF;
            c[k] = b == 0 ? ZWJ : (char) (0x0D00 + b);
        }
        return new String(c);
    }

    private boolean startsWith(int i, String prefix) {
        int at = start[i] + 1;
        if (start[i + 1] - at < prefix.length()) return false;
        for (int k = 0; k < prefix.length(); k++) {
            char c = prefix.charAt(k);
            if ((data[at + k] & 0xFF) != (c == ZWJ ? 0 : c - 0x0D00)) return false;
        }
        return true;
    }

    private int length(int i) { return start[i + 1] - start[i] - 1; }
    private double uses(int i) { return USES[data[start[i]]]; }

    private static final double[] USES = new double[128];
    static { for (int i = 0; i < USES.length; i++) USES[i] = Math.pow(2, i / 4.0); }

    /** First word whose key is not before this one. */
    private int find(String key) {
        int lo = 0, hi = count;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (key(word(mid)).compareTo(key) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    /** End of the words whose key starts with this one. */
    private int end(String key) { return find(key + '\uFFFF'); }

    // ---- how a word sounds ----

    private static final String VOWEL_LETTERS = "අආඇඈඉඊඋඌ එඒ ඔඕ";
    private static final int A = 0, AA = 1, AE = 2, AEE = 3, I = 4, II = 5, U = 6, UU = 7, E = 9, EE = 10, O = 12, OO = 13, NONE = 15;

    /** The spoken pieces of a word: letter, then vowel in bits 16-19, half-nasal (ඳ is ද with this bit) or ං in bit 20,
     *  doubled in bit 21, a separate vowel letter in bit 22. */
    private static List<Integer> pieces(CharSequence w) {
        List<Integer> out = new ArrayList<>(w.length());
        boolean doubled = false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            int letter = VOWEL_LETTERS.indexOf(c);
            if (letter >= 0 && c != ' ') {
                // නුවරඑළිය and අත්අඩංගුවට are typed as if the vowel belonged to the letter before it
                int last = out.size() - 1, v = last < 0 ? 0 : out.get(last) >> 16 & 15;
                if (last >= 0 && (v == NONE || v == A && (letter == A || letter == E)))
                    out.set(last, out.get(last) & ~(15 << 16) | (v == NONE ? letter : letter == A ? AA : AE) << 16 | 1 << 22);
                else out.add('-' | letter << 16);
                continue;
            }
            int nasal = 0;
            switch (c) {
                case 'ඓ': out.add('-' | A << 16); out.add('ය' | I << 16); continue;
                case 'ඖ': out.add('-' | A << 16); out.add('ව' | U << 16); continue;
                case 'ඍ': case 'ඎ': out.add('ර' | U << 16); continue;
                case 'ං': case 'ඞ': out.add('න' | NONE << 16 | 1 << 20); continue;
                case 'ඟ': nasal = 1 << 20; c = 'ග'; break;
                case 'ඦ': nasal = 1 << 20; c = 'ජ'; break;
                case 'ඬ': nasal = 1 << 20; c = 'ඩ'; break;
                case 'ඳ': nasal = 1 << 20; c = 'ද'; break;
                case 'ඹ': nasal = 1 << 20; c = 'බ'; break;
                case 'ඥ': out.add('ග' | NONE << 16); c = 'න'; break;
                case 'ඤ': out.add('ක' | NONE << 16); c = 'න'; break;
            }
            if (!Translit.isConsonant(c)) continue;
            char next = i + 1 < w.length() ? w.charAt(i + 1) : 0;
            int vowel = A;
            char extra = 0;
            switch (next) {
                case HAL: vowel = NONE; break;
                case 'ා': vowel = AA; break;
                case 'ැ': vowel = AE; break;
                case 'ෑ': vowel = AEE; break;
                case 'ි': vowel = I; break;
                case 'ී': vowel = II; break;
                case 'ු': vowel = U; break;
                case 'ූ': vowel = UU; break;
                case 'ෙ': vowel = E; break;
                case 'ේ': vowel = EE; break;
                case 'ො': vowel = O; break;
                case 'ෝ': vowel = OO; break;
                case 'ෘ': case 'ෲ': vowel = NONE; extra = 'ර'; break;
                case 'ෛ': extra = 'ය'; break;
                case 'ෞ': extra = 'ව'; break;
                default: next = 0;
            }
            if (next != 0) i++;
            if (next == HAL && i + 1 < w.length() && w.charAt(i + 1) != ZWJ && family(w.charAt(i + 1)) == family(c)) {
                doubled = true;                 // අම්මා sounds the same with one ම
                continue;
            }
            out.add(c | vowel << 16 | nasal | (doubled ? 1 << 21 : 0));
            doubled = false;
            if (extra != 0) out.add(extra | (extra == 'ය' ? I : next == 'ෲ' ? UU : U) << 16);
        }
        return out;
    }

    /** Letters that are easily typed for one another share a family. */
    private static char family(char c) {
        switch (c) {
            case 'ක': case 'ඛ': return 'k';
            case 'ග': case 'ඝ': return 'g';
            case 'ච': case 'ඡ': return 'c';
            case 'ජ': case 'ඣ': return 'j';
            case 'ට': case 'ඨ': case 'ත': case 'ථ': return 't';
            case 'ඩ': case 'ඪ': case 'ද': case 'ධ': return 'd';
            case 'න': case 'ණ': return 'n';
            case 'ප': case 'ඵ': return 'p';
            case 'බ': case 'භ': return 'b';
            case 'ල': case 'ළ': return 'l';
            case 'ස': case 'ශ': case 'ෂ': return 's';
            default: return c;
        }
    }

    /** The consonant skeleton of a word: spellings that sound alike have the same key, whatever their vowels. */
    static String key(CharSequence word) {
        List<Integer> p = pieces(word);
        char[] k = new char[p.size()];
        for (int i = 0; i < k.length; i++) k[i] = family((char) (int) p.get(i));
        return new String(k);
    }

    private static final String STRONG = "ඛඝඡඣඨඪථධඵභ";

    /** How differently two words with the same key are spelled: 0 is identical, about 1 is one plain mistake. */
    private static double distance(List<Integer> a, List<Integer> b) {
        double d = 0;
        for (int i = 0; i < a.size(); i++) {
            int x = a.get(i), y = b.get(i);
            char cx = (char) x, cy = (char) y;
            if (cx != cy) {
                char f = family(cx);
                if (f == 'n' || f == 'l') d += 0.2;
                else if (f == 's') d += cx == 'ස' || cy == 'ස' ? 0.7 : 0.15;
                else {
                    if (STRONG.indexOf(cx) >= 0 != STRONG.indexOf(cy) >= 0) d += 0.35;
                    if ((f == 't' || f == 'd') && dental(cx) != dental(cy)) d += 0.45;
                }
            }
            d += vowel(x >> 16 & 15, y >> 16 & 15, i == a.size() - 1);
            if ((x >> 20 & 1) != (y >> 20 & 1)) d += family(cx) == 'n' ? 0.15 : 0.35;      // ං for න්, or ද for ඳ
            if ((x >> 21 & 1) != (y >> 21 & 1)) d += 0.5;
            if ((x >> 22 & 1) != (y >> 22 & 1)) d += 0.3;
        }
        return d;
    }

    private static boolean dental(char c) { return c >= 'ත'; }

    private static double vowel(int x, int y, boolean last) {
        if (x == y) return 0;
        int lo = Math.min(x, y), hi = Math.max(x, y);
        if (hi == NONE) return lo == A ? 0.9 : 1.6;
        if (hi - lo == 1 && (lo == A || lo == AE || lo == I || lo == U || lo == E || lo == O)) return last ? 0.3 : 0.4;  // short, long
        if (hi <= AEE) return 0.6;                                     // a for ae
        if ((lo == AE || lo == AEE) && (hi == E || hi == EE)) return 0.6;
        return 1.6;
    }

    // ---- questions ----

    /** 0 when the word is not in the list. */
    public double uses(String word) {
        String key = key(word);
        for (int i = find(key), end = count; i < end; i++) {
            if (length(i) == word.length() && startsWith(i, word)) return uses(i);
            if (!key(word(i)).equals(key)) break;
        }
        return 0;
    }

    /**
     * The reading people most likely mean. A half-typed word is judged by the words it could become.
     *
     * Few people type the capitals that tell ණ from න or ළ from ල. So when no capital was typed, a word that sounds exactly the
     * same counts as a reading too, if it is far more common: puluwan is පුළුවන්. The h of dh is left out just as often: gedara
     * is ගෙදර.
     * @param own words this person uses, which come first
     * @param careful the word was typed with capitals, so every letter is meant
     */
    public String pick(List<String> readings, Collection<String> own, boolean careful) {
        for (String r : readings) if (own.contains(r)) return r;
        if (key(readings.get(0)).length() < 2) return readings.get(0);         // one letter says nothing about the word yet
        List<String> likely = new ArrayList<>();
        for (String r : readings) if ("ඓඖෛෞ".indexOf(r.charAt(r.length() - 1)) < 0) likely.add(r);
        if (!likely.isEmpty()) readings = likely;                              // no word ends in those four: offered, but not picked
        Map<String, Double> scores = new LinkedHashMap<>();
        String key = null;
        int from = 0, to = 0;
        for (String r : readings) {
            String k = key(r);
            if (!k.equals(key)) { key = k; from = find(k); to = end(k); }
            boolean open = !r.isEmpty() && r.charAt(r.length() - 1) == HAL;      // a last consonant waits for its vowel
            String stem = open ? r.substring(0, r.length() - 1) : r, soft = careful ? "" : softD(r) + softT(r);
            double typed = 0;
            for (int i = from; i < to; i++) {
                if (!open && !goesOn(i, stem.length())) continue;
                boolean same = startsWith(i, stem);
                double fit = same ? AS_TYPED : careful ? 0 : fit(i, stem, soft);
                if (fit == 0) continue;
                boolean whole = length(i) == r.length() && (!open || (data[start[i + 1] - 1] & 0xFF) == HAL - 0x0D00);
                double score = uses(i) * (whole ? EXACT : 1) * fit;
                if (same) typed += score;
                else scores.merge(word(i).substring(0, stem.length()) + (open ? String.valueOf(HAL) : ""), score, Double::sum);
            }
            if (typed > 0) scores.merge(r, typed, Double::sum);
            if (!careful) for (String w : own) if (fit(w, r, soft)) scores.merge(w, OWN * EXACT, Math::max);
            if (key.length() > 2) for (int i : joined)
                if (typedTogether(r, word(i), careful)) scores.put(word(i), uses(i) * EXACT * AS_TYPED);
        }
        if (scores.isEmpty()) return unknown(readings, careful);
        String best = readings.get(0);
        double top = 0;
        for (Map.Entry<String, Double> e : scores.entrySet()) if (e.getValue() > top) { top = e.getValue(); best = e.getKey(); }
        return best;
    }

    /**
     * A word that is not in the list is mostly one from the list with a rarer ending: සංගීතයයි begins like සංගීතය. So the reading
     * that agrees with a known word for longest is taken, and spelled like that word. Without one, a reading that is nearly a word.
     */
    private String unknown(List<String> readings, boolean careful) {
        String best = readings.get(0), key = null;
        int from = 0, to = 0, left = Integer.MAX_VALUE;
        double top = 0;
        for (String r : readings) {
            String k = key(r);
            k = k.substring(0, Math.min(3, k.length()));
            if (!k.equals(key)) { key = k; from = find(k); to = end(k); }
            String soft = careful ? "" : softD(r);
            for (int i = from; i < to; i++) {
                int n = agrees(i, r, !careful, soft);
                if (n < MIN_START) continue;
                int rest = 0;
                for (int c = n; c < r.length(); c++) rest += size(r.charAt(c));
                double score = uses(i) * (startsWith(i, r.substring(0, n)) ? AS_TYPED : 1);
                if (rest < left || rest == left && score > top) {
                    left = rest;
                    top = score;
                    best = word(i).substring(0, n) + r.substring(n);
                    if (!soft.isEmpty()) best = soften(best, n);
                }
            }
        }
        if (left == Integer.MAX_VALUE) {
            for (String r : readings) for (Scored s : near(r)) if (s.score > top) { top = s.score; best = r; }
            if (!careful && best.endsWith("ඩ") && !softD(best).isEmpty()) best = soften(best, best.length() - 1);        // oyaada = ඔයාද?
        }
        return best;
    }

    private static final int MIN_START = 4;

    /** The endings ද, දි and දී go on any word, so a d after the known part is one of them. Only කරන්ඩ keeps its ඩ. */
    private static String soften(String word, int from) {
        StringBuilder w = new StringBuilder(word);
        for (int i = from; i < w.length(); i++)
            if (w.charAt(i) == 'ඩ' && (w.charAt(i - 1) != HAL || "නණ".indexOf(w.charAt(i - 2)) < 0)) w.setCharAt(i, 'ද');
        return w.toString();
    }

    /** How many letters this word and the typed one have in common from the start. */
    private int agrees(int i, String typed, boolean plain, String soft) {
        int at = start[i] + 1, n = Math.min(start[i + 1] - at, typed.length()), k = 0;
        for (; k < n; k++) {
            int t = typed.charAt(k) == ZWJ ? 0 : typed.charAt(k) - 0x0D00, letter = data[at + k] & 0xFF;
            if (letter != t && (!plain || PLAIN[letter] != t) && !softened(letter, t, soft)) break;
        }
        return k;
    }

    /** ඳ, න්ද and ංද count the same: they are different spellings of the same keys. */
    private static int size(char c) {
        return c == ZWJ ? 0 : "ඟඬඳඹඦ".indexOf(c) >= 0 ? 5 : c == 'ං' ? 3 : c >= 'ක' && c <= 'ෆ' ? 2 : 1;
    }

    /** A word that begins with බන can still become බනවා or බනා when bana was typed, but not බනිනවා: the vowel is typed already. */
    private boolean goesOn(int i, int length) {
        int at = start[i] + 1 + length;
        if (at >= start[i + 1]) return true;
        int next = data[at] & 0xFF;
        return next != 0xCA && (next < 0xD2 || next > 0xDF);
    }

    /** The same word, typed without a stop before its inner vowel: nuwaraeliya, athadanguwata. */
    private static boolean typedTogether(String typed, String word, boolean careful) {
        if (typed.charAt(0) != word.charAt(0)) return false;
        List<Integer> a = pieces(typed), b = pieces(word);
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            int x = a.get(i) & ~(1 << 22), y = b.get(i) & ~(1 << 22);
            if (x != y && (careful || x >> 16 != y >> 16 || PLAIN[(char) y & 0xFF] != ((char) x & 0xFF))) return false;
        }
        return true;
    }

    /**
     * 1 when the word begins with these letters, or with rarer ones where a plain letter was typed: ණ for න, ධ for ද, ඳ for ද.
     * The letters in soft may have lost their h as well: ඩ for ද. 0 when the word begins differently.
     */
    private double fit(int i, String prefix, String soft) {
        int at = start[i] + 1;
        if (start[i + 1] - at < prefix.length()) return 0;
        double fit = 1;
        for (int k = 0; k < prefix.length(); k++) {
            char c = prefix.charAt(k);
            int typed = c == ZWJ ? 0 : c - 0x0D00, letter = data[at + k] & 0xFF;
            if (letter == typed || PLAIN[letter] == typed) continue;
            if (!softened(letter, typed, soft)) return 0;
            if (c == 'ට') fit = LOST_TH;
        }
        return fit;
    }

    /** The same question for a word of your own. */
    private static boolean fit(String word, String typed, String soft) {
        if (word.length() != typed.length()) return false;
        for (int k = 0; k < typed.length(); k++) {
            char c = word.charAt(k), t = typed.charAt(k);
            if (c != t && (c < 0x0D80 || c > 0x0DFF || PLAIN[c - 0x0D00] != t - 0x0D00 && !softened(c - 0x0D00, t - 0x0D00, soft))) return false;
        }
        return true;
    }

    /** Most people write gedara for ගෙදර. So a d may be ද too, unless the word has a dh: then the person knows the difference. */
    private static String softD(String typed) { return none(typed, "දධඳ") ? "ඩඬ" : ""; }
    private static String softT(String typed) { return none(typed, "තථ") ? "ට" : ""; }

    private static boolean none(String word, String letters) {
        for (int i = 0; i < word.length(); i++) if (letters.indexOf(word.charAt(i)) >= 0) return false;
        return true;
    }

    private static boolean softened(int letter, int typed, String soft) {
        return (HARD[letter] == typed || HARD[PLAIN[letter]] == typed) && soft.indexOf((char) (0x0D00 + typed)) >= 0;
    }

    /** The plain letter people type when they do not know, or do not bother with, the rarer one. */
    private static final int[] PLAIN = new int[256];
    static {
        for (int i = 0; i < 256; i++) PLAIN[i] = i;
        String pairs = "ණනළලෂශඛකඝගඡචඣජඨටඪඩථතධදඵපභබඳදඟගඬඩඹබඦජ";
        for (int i = 0; i < pairs.length(); i += 2) PLAIN[pairs.charAt(i) - 0x0D00] = pairs.charAt(i + 1) - 0x0D00;
    }

    /** The letter that comes out when the h is left out. */
    private static final int[] HARD = new int[256];
    static {
        HARD['ද' - 0x0D00] = 'ඩ' - 0x0D00;
        HARD['ඳ' - 0x0D00] = 'ඬ' - 0x0D00;
        HARD['ත' - 0x0D00] = 'ට' - 0x0D00;
    }

    // Measured with the 12,000 most used words: 99.9% come out right, 99.5% when no capitals are typed, and 97% of those with ද
    // when its h is left out. Of 10,000 rarer words that are not in the list: 96%, 91% and 72%.
    private static final double AS_TYPED = 5;           // the letters as typed count more than others that sound the same
    private static final double EXACT = 30;             // a whole word counts more than the longer words it begins
    private static final double LOST_TH = 0.05;         // hardly anyone writes t for ත, so ata stays අට
    private static final double OWN = 2000;             // a word of your own counts like a fairly common one

    /** The usual spellings of a word typed the way it sounds, best first. The typed readings themselves are left out. */
    public List<String> alike(List<String> readings, int max) {
        List<Scored> found = new ArrayList<>();
        for (String r : readings) found.addAll(near(r));
        List<String> words = best(found, max + readings.size());
        words.removeAll(readings);
        return words.subList(0, Math.min(max, words.size()));
    }

    private List<Scored> near(String word) {
        List<Scored> found = new ArrayList<>();
        List<Integer> mine = pieces(word);
        if (mine.isEmpty()) return found;
        String key = key(word);
        for (int i = find(key); i < count; i++) {
            String w = word(i);
            List<Integer> p = pieces(w);
            if (p.size() != mine.size() || !key(w).equals(key)) break;
            double d = distance(mine, p);
            if (!w.equals(word) && d <= LIMIT + 0.25 * mine.size()) found.add(new Scored(w, Math.log(uses(i)) / Math.log(2) - PENALTY * d));
        }
        return found;
    }

    private static final double LIMIT = 0.8, PENALTY = 4;

    /** Longer words that begin with these letters, most used first. */
    public List<String> complete(String prefix, int max) {
        String stem = prefix.endsWith(String.valueOf(HAL)) ? prefix.substring(0, prefix.length() - 1) : prefix;
        String key = key(stem);
        if (key.length() < 2 && stem.length() < 3) return Collections.emptyList();
        int[] top = new int[max];                              // the most used so far, best first
        int n = 0;
        for (int i = find(key), to = end(key); i < to; i++) {
            if (n == max && data[start[i]] <= data[start[top[n - 1]]] || !startsWith(i, stem)
                    || length(i) == prefix.length() && startsWith(i, prefix) || length(i) == stem.length() && stem.length() == prefix.length()) continue;
            int at = n < max ? n++ : n - 1;
            for (; at > 0 && data[start[top[at - 1]]] < data[start[i]]; at--) top[at] = top[at - 1];
            top[at] = i;
        }
        List<String> words = new ArrayList<>();
        for (int k = 0; k < n; k++) words.add(word(top[k]));
        return words;
    }

    private static final class Scored {
        final String word; final double score;
        Scored(String word, double score) { this.word = word; this.score = score; }
    }

    private static List<String> best(List<Scored> found, int max) {
        found.sort((a, b) -> Double.compare(b.score, a.score));
        List<String> words = new ArrayList<>();
        for (int i = 0; i < found.size() && words.size() < max; i++) if (!words.contains(found.get(i).word)) words.add(found.get(i).word);
        return words;
    }

    /**
     * The spelling to use instead of a finished word, or null to leave it alone. An unknown word gets its nearest known
     * spelling. A known one is changed only when a far more common word sounds exactly the same: පලමු to පළමු.
     */
    public String correct(String word) {
        if (word.length() < 3) return null;
        double mine = uses(word);
        List<Integer> typed = pieces(word);
        for (String w : best(near(word), 8))
            if (mine == 0 || sameSound(typed, pieces(w)) && uses(w) > 3 * mine) return w;
        return null;
    }

    /** Only letters that are pronounced alike differ: න ණ, ල ළ, ශ ෂ and the strong letters. Vowels must match. */
    private static boolean sameSound(List<Integer> a, List<Integer> b) {
        for (int i = 0; i < a.size(); i++) {
            int x = a.get(i), y = b.get(i);
            char cx = (char) x, cy = (char) y;
            if (x >> 16 != y >> 16) return false;
            if (cx != cy && (cx == 'ස' || cy == 'ස' || (family(cx) == 't' || family(cx) == 'd') && dental(cx) != dental(cy)))
                return false;
        }
        return true;
    }
}
