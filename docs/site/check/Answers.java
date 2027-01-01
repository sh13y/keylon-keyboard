package lk.offline.keyboard;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/** Prints what the app writes for every line of typed letters. compare.mjs checks that the website writes the same. */
public class Answers {
    public static void main(String[] a) throws Exception {
        Lexicon words;
        try (InputStream in = new FileInputStream(a[0])) { words = Lexicon.read(in); }
        PrintStream out = new PrintStream(System.out, false, "UTF-8");
        Scanner s = new Scanner(System.in, StandardCharsets.UTF_8);
        while (s.hasNextLine()) {
            String typed = s.nextLine();
            List<String> r = Translit.readings(typed);
            String shown = words.pick(r, Collections.emptyList(), Translit.careful(typed));
            out.println(String.join("\t", typed, String.join(",", r), shown, String.join(",", words.alike(r, 3)), String.join(",", words.complete(shown, 5)),
                    String.valueOf(Translit.combination(typed.substring(0, typed.length() - 1), typed.substring(typed.length() - 1)))));
        }
        out.flush();
    }
}
