package lk.offline.keyboard;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Makes app/src/main/assets/si.words. Only needed to rebuild that file; it is not part of the app.
 *
 *   curl -LO https://raw.githubusercontent.com/nlpcuom/Word-Frequency-List-for-Sinhala/main/verified_word_list_200K.si
 *   javac -encoding UTF-8 -d out app/src/main/java/lk/offline/keyboard/{Translit,Lexicon}.java tools/MakeLexicon.java
 *   java -cp out lk.offline.keyboard.MakeLexicon verified_word_list_200K.si tools app/src/main/assets/si.words
 *
 * Source: "A Word Frequency List for Sinhala", A. Fernando and G. Dias, National Languages Processing Centre,
 * University of Moratuwa, CC BY 4.0 (https://github.com/nlpcuom/Word-Frequency-List-for-Sinhala). chat-words.txt adds
 * spoken words that written text rarely has, not-suggested.txt keeps vulgar words out of the suggestions, and misspelled.txt
 * moves the uses of common misspellings to the right word.
 */
public final class MakeLexicon {
    private static final int SIZE = 40_000, CHAT_USES = 4_000;
    private static final Pattern WELL_FORMED = Pattern.compile("(?:[අ-ඖ][ංඃ]?|[ක-ෆ](?:\u0DCA\u200D?|[\u0DCF-\u0DDF\u0DF2])?[ංඃ]?)+");

    public static void main(String[] args) throws Exception {
        Path notes = Paths.get(args[1]);
        Set<String> blocked = new HashSet<>(words(notes.resolve("not-suggested.txt")));
        Map<String, Long> uses = new HashMap<>();
        for (String line : Files.readAllLines(Paths.get(args[0]), StandardCharsets.UTF_8)) {
            int space = line.lastIndexOf(' ');
            if (space <= 0) continue;
            String word = tidy(line.substring(0, space));
            if (word.length() < 2 || word.length() > 24 || !WELL_FORMED.matcher(word).matches()
                    || word.contains("\u200Dර\u0DCA\u200Dර") || blocked.contains(word)) continue;
            uses.merge(word, Long.parseLong(line.substring(space + 1).trim()), Long::sum);
        }
        for (String w : words(notes.resolve("chat-words.txt"))) uses.merge(w, (long) CHAT_USES, Math::max);
        correct(uses, words(notes.resolve("misspelled.txt")));

        List<String> top = new ArrayList<>(uses.keySet());
        top.sort(Comparator.comparing((String w) -> -uses.get(w)).thenComparing(Comparator.naturalOrder()));
        top = new ArrayList<>(top.subList(0, SIZE));
        System.out.println("least used word kept: " + uses.get(top.get(SIZE - 1)) + " uses");
        top.sort(Comparator.comparing((String w) -> Lexicon.key(w)).thenComparing(Comparator.naturalOrder()));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String w : top) {
            out.write((int) Math.max(1, Math.min(127, Math.round(4 * Math.log(uses.get(w)) / Math.log(2)))));
            for (char c : w.toCharArray()) out.write(c == '\u200D' ? 0 : c - 0x0D00);
        }
        Files.write(Paths.get(args[2]), out.toByteArray());
        System.out.println(top.size() + " words, " + out.size() / 1024 + " KB");
    }

    static void correct(Map<String, Long> uses, List<String> rules) {
        List<String> real = new ArrayList<>(), mostly = new ArrayList<>();
        Map<Pattern, String> fixes = new LinkedHashMap<>();
        for (String rule : rules) {
            int to = rule.indexOf('>');
            if (rule.indexOf('~') > 0) mostly.add(rule); else if (to < 0) real.add(rule.substring(1)); else fixes.put(Pattern.compile(rule.substring(0, to)), rule.substring(to + 1));
        }
        Pattern keep = Pattern.compile(String.join("|", real));
        int moved = 0;
        for (String w : new ArrayList<>(uses.keySet())) {
            if (keep.matcher(w).matches()) continue;
            String right = w;
            for (Map.Entry<Pattern, String> f : fixes.entrySet()) right = f.getKey().matcher(right).replaceAll(f.getValue());
            if (right.isEmpty()) uses.remove(w);
            else if (!right.equals(w) && uses.containsKey(right)) { uses.merge(right, uses.remove(w), Long::sum); moved++; }
        }
        // හොද is හොඳ without its half-nasal letter; but මගේ is not මඟේ, so only when the full spelling is used more
        for (String w : new ArrayList<>(uses.keySet())) {
            String plain = w.replace('ඳ', 'ද').replace('ඟ', 'ග').replace('ඬ', 'ඩ').replace('ඹ', 'බ').replace('ඦ', 'ජ');
            if (!plain.equals(w) && uses.containsKey(w) && uses.containsKey(plain) && uses.get(w) >= 1.25 * uses.get(plain) && !keep.matcher(plain).matches()) {
                uses.merge(w, uses.remove(plain), Long::sum);
                moved++;
            }
        }
        for (String rule : mostly) {
            String wrong = rule.substring(0, rule.indexOf('~')), right = rule.substring(wrong.length() + 1);
            long part = uses.get(wrong) * 9 / 10;
            uses.merge(wrong, -part, Long::sum);
            uses.merge(right, part, Long::sum);
        }
        System.out.println("misspellings moved: " + moved);
    }

    /** Joiners are kept only where ර and ය are joined; ක්‍ෂ and ධර්‍ම are written ක්ෂ and ධර්ම by most people. */
    static String tidy(String w) {
        return w.replaceAll("[\u200B\u200C\uFEFF]", "").replaceAll("\u200D(?![රය])", "")
                .replaceAll("(?<!\u0DCA)\u200D", "").replace("ර\u0DCA\u200D", "ර\u0DCA");
    }

    static List<String> words(Path file) throws Exception {
        List<String> all = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8))
            if (!line.startsWith("#")) for (String w : line.trim().split("\\s+")) if (!w.isEmpty()) all.add(w);
        return all;
    }
}
