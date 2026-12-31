package lk.offline.keyboard;

/** One entry of the suggestion bar. */
final class Suggestion {
    static final int WORD = 0, SUM = 1, SHORTCUT = 2, TYPED = 3;      // a word, a calculation, a text shortcut, the letters as typed

    final String text;
    final int kind;
    final boolean main;            // what the space bar will choose

    Suggestion(String text, int kind, boolean main) { this.text = text; this.kind = kind; this.main = main; }

    @Override public boolean equals(Object o) {
        return o instanceof Suggestion && ((Suggestion) o).text.equals(text) && ((Suggestion) o).kind == kind && ((Suggestion) o).main == main;
    }
    @Override public int hashCode() { return text.hashCode(); }
}
