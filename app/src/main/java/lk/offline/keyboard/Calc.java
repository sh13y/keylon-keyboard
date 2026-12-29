package lk.offline.keyboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Offline sums ("50+25=") and unit conversion ("5 km to m"). */
public final class Calc {
    private Calc() {}

    private static final Pattern SUM = Pattern.compile("(?<![\\p{L}\\d.])[-(]*\\d[0-9.+\\-*/×÷() ]*=$");
    private static final Pattern UNIT = Pattern.compile(
            "(?<![\\d.])(\\d+(?:\\.\\d+)?) ?([a-z]{1,2}) to ([a-z]{1,2})$", Pattern.CASE_INSENSITIVE);

    // {name, kind, size in the base unit}
    private static final String[][] UNITS = {
        {"mm","L","0.001"}, {"cm","L","0.01"}, {"m","L","1"}, {"km","L","1000"}, {"in","L","0.0254"},
        {"ft","L","0.3048"}, {"yd","L","0.9144"}, {"mi","L","1609.344"},
        {"mg","W","0.001"}, {"g","W","1"}, {"kg","W","1000"}, {"oz","W","28.349523125"}, {"lb","W","453.59237"},
        {"ml","V","1"}, {"l","V","1000"}
    };

    /** Returns the text to add at the cursor, or null. */
    public static String suggest(String before) {
        Matcher m = SUM.matcher(before);
        if (m.find()) {
            String e = m.group().substring(0, m.group().length() - 1)
                    .replace(" ", "").replace('×', '*').replace('÷', '/');
            if (e.length() > 40 || !e.matches(".*[\\d)][-+*/].*")) return null;
            try {
                int[] at = {0};
                double v = sum(e, at);
                return at[0] == e.length() ? format(v) : null;
            } catch (RuntimeException bad) {
                return null;
            }
        }
        m = UNIT.matcher(before);
        if (!m.find()) return null;
        String from = m.group(2).toLowerCase(Locale.ROOT), to = m.group(3).toLowerCase(Locale.ROOT);
        double n = Double.parseDouble(m.group(1));
        String result;
        if (from.equals("c") && to.equals("f")) result = format(n * 9 / 5 + 32);
        else if (from.equals("f") && to.equals("c")) result = format((n - 32) * 5 / 9);
        else {
            String[] a = unit(from), b = unit(to);
            if (a == null || b == null || !a[1].equals(b[1])) return null;
            result = format(n * Double.parseDouble(a[2]) / Double.parseDouble(b[2]));
        }
        return result == null ? null : " = " + result + " " + to;
    }

    private static String[] unit(String name) {
        for (String[] u : UNITS) if (u[0].equals(name)) return u;
        return null;
    }

    private static String format(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        BigDecimal d = BigDecimal.valueOf(v).setScale(8, RoundingMode.HALF_UP);
        return d.signum() == 0 ? "0" : d.stripTrailingZeros().toPlainString();
    }

    private static double sum(String e, int[] at) {
        double v = product(e, at);
        while (at[0] < e.length() && "+-".indexOf(e.charAt(at[0])) >= 0) {
            char op = e.charAt(at[0]++);
            double r = product(e, at);
            v = op == '+' ? v + r : v - r;
        }
        return v;
    }

    private static double product(String e, int[] at) {
        double v = value(e, at);
        while (at[0] < e.length() && "*/".indexOf(e.charAt(at[0])) >= 0) {
            char op = e.charAt(at[0]++);
            double r = value(e, at);
            v = op == '*' ? v * r : v / r;
        }
        return v;
    }

    private static double value(String e, int[] at) {
        if (e.charAt(at[0]) == '-') { at[0]++; return -value(e, at); }
        if (e.charAt(at[0]) == '(') {
            at[0]++;
            double v = sum(e, at);
            if (e.charAt(at[0]++) != ')') throw new IllegalArgumentException();
            return v;
        }
        int start = at[0];
        while (at[0] < e.length() && (Character.isDigit(e.charAt(at[0])) || e.charAt(at[0]) == '.')) at[0]++;
        return Double.parseDouble(e.substring(start, at[0]));
    }
}
