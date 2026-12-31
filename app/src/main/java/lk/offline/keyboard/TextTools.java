package lk.offline.keyboard;

/** Small questions about the text before the cursor. Pure functions. */
final class TextTools {
    private TextTools() {}

    private static final char HAL = '\u0DCA', ZWJ = '\u200D';

    /** Letters, digits, vowel signs, and the invisible joiner inside ක්‍ය and ප්‍ර. */
    static boolean inWord(int cp) {
        int type = Character.getType(cp);
        return Character.isLetterOrDigit(cp) || type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK || cp == ZWJ;
    }

    /** The word that ends at the cursor, or "". An apostrophe between letters belongs to it: don't. */
    static String lastWord(CharSequence before) {
        if (before == null) return "";
        int end = before.length(), start = end;
        while (start > 0) {
            int cp = Character.codePointBefore(before, start), size = Character.charCount(cp);
            boolean apostrophe = (cp == '\'' || cp == '’') && start < end && start > size
                    && Character.isLetter(Character.codePointBefore(before, start - size));
            if (!inWord(cp) && !apostrophe) break;
            start -= size;
        }
        while (start < end && before.charAt(start) == ZWJ) start++;      // left over from an emoji
        return before.subSequence(start, end).toString();
    }

    /**
     * How many characters one backspace takes. Sinhala joins (්‍ර, ්‍ය, ර්‍) go as a whole, or an invisible joiner would stay
     * behind. 0 means: let the app decide, it knows best about emoji.
     */
    static int lastUnit(CharSequence before) {
        if (before == null || before.length() == 0) return 0;
        char last = before.charAt(before.length() - 1);
        if (last == '\u0336' || last == '\u0332') return Math.min(2, before.length());      // struck through, underlined
        int n = Wijesekara.lastKey(before);
        return n > 1 && !before.toString().endsWith("ළු") ? n : 0;
    }

    /** How many characters "delete word" takes: spaces, then a word, or else a run of the same kind of sign. */
    static int wordLength(CharSequence before) {
        int end = before.length(), i = end;
        while (i > 0 && Character.isWhitespace(before.charAt(i - 1))) i--;
        String word = lastWord(before.subSequence(0, i));
        if (!word.isEmpty()) return end - i + word.length();
        while (i > 0) {
            int cp = Character.codePointBefore(before, i);
            if (Character.isWhitespace(cp) || Character.isLetterOrDigit(cp)) break;
            i -= Character.charCount(cp);
        }
        return end - i;
    }

    /** True if a full stop may follow this: a letter, a digit, a vowel sign, a closing bracket or quote. */
    static boolean endsWord(char c) { return inWord(c) && c != ZWJ || ")]}\"'”’%".indexOf(c) >= 0; }

    /** A consonant that can still take a vowel (ක or ක්) right before the cursor, or 0. */
    static char openConsonant(CharSequence before) {
        int n = before == null ? 0 : before.length();
        if (n == 0) return 0;
        char last = before.charAt(n - 1);
        if (Translit.isConsonant(last)) return last;
        return last == HAL && n > 1 && Translit.isConsonant(before.charAt(n - 2)) ? before.charAt(n - 2) : 0;
    }
}
