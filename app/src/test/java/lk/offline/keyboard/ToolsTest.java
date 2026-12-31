package lk.offline.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ToolsTest {
    @Test public void sumsAndUnits() {
        assertEquals("75", Calc.suggest("50+25="));
        assertEquals("14", Calc.suggest("rice 2+3×4="));
        assertEquals("0.3", Calc.suggest("0.1+0.2="));
        assertEquals("-9", Calc.suggest("-(4+5)="));
        assertEquals(" = 5000 m", Calc.suggest("5 km to m"));
        assertEquals(" = 98.6 f", Calc.suggest("37 c to f"));
        assertNull(Calc.suggest("5/0="));
        assertNull(Calc.suggest("5="));
        assertNull(Calc.suggest("5 km to kg"));
    }

    @Test public void lastWord() {
        assertEquals("විද්\u200Dයාව", TextTools.lastWord("මම විද්\u200Dයාව"));
        assertEquals("don't", TextTools.lastWord("I don't"));
        assertEquals("", TextTools.lastWord("hello "));
        assertEquals("", TextTools.lastWord(null));
    }

    @Test public void deleteWord() {
        assertEquals(5, TextTools.wordLength("මම ගෙදර "));
        assertEquals(3, TextTools.wordLength("what???"));
        assertEquals(0, TextTools.wordLength(""));
    }

    @Test public void doubleSpaceFullStop() {
        assertTrue(TextTools.endsWord('ු'));
        assertTrue(TextTools.endsWord(')'));
        assertFalse(TextTools.endsWord('.'));
        assertFalse(TextTools.endsWord('?'));
        assertFalse(TextTools.endsWord(' '));
    }

    @Test public void textStyles() {
        assertEquals("Aa 1", EnglishFonts.apply("Aa 1", 0));
        assertEquals("𝐀𝐚 𝟏", EnglishFonts.apply("Aa 1", 1));
        assertEquals("𝐴ℎ", EnglishFonts.apply("Ah", 2));                 // italic h has its own place in Unicode
        for (int style = 1; style < EnglishFonts.count(); style++)
            assertFalse(EnglishFonts.name(style), EnglishFonts.apply("a", style).equals("a"));
        assertEquals("Sinhala stays as it is", "අම්මා", EnglishFonts.apply("අම්මා", 1));
    }
}
