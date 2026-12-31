package lk.offline.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.BeforeClass;
import org.junit.Test;

/** What the Sinhala keys write. If a word comes out wrong, add it here first. */
public class SinhalaTest {
    private static Lexicon words;

    @BeforeClass public static void openDictionary() throws IOException {
        try (InputStream in = new FileInputStream("src/main/assets/si.words")) { words = Lexicon.read(in); }
    }

    private static String singlish(String keys) {
        return words.pick(Translit.readings(keys), Collections.emptyList(), Translit.careful(keys));
    }

    /** The table is keys, result, keys, result ... All mistakes are reported together. */
    private static void check(String table, UnaryOperator<String> type) {
        String[] t = table.trim().split("\\s+");
        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < t.length; i += 2) {
            String got = type.apply(t[i]);
            if (!got.equals(t[i + 1])) wrong.add(t[i] + " gave " + got + ", not " + t[i + 1]);
        }
        assertEquals("[]", wrong.toString());
    }

    @Test public void everyCombinationInTheGuide() {
        for (String[] c : Translit.CONSONANTS) assertEquals(c[0], c[1] + "ා", Translit.convert(c[0] + "aa"));
        for (String[] v : Translit.VOWELS) {
            assertEquals(v[0], v[1] + "ක්", Translit.convert(v[0] + "k"));
            assertEquals("k" + v[0], "ක" + v[2] + "ක්", Translit.convert("k" + v[0] + "k"));
            assertTrue(v[0], Translit.readings(v[0]).contains(v[1]));
            assertTrue("k" + v[0], Translit.readings("k" + v[0]).contains("ක" + v[2]));
        }
        for (String[] s : Translit.SIGNS) assertEquals(s[0], "ක" + s[1], Translit.convert("ka" + s[0]));
    }

    @Test public void singlishWords() {
        check("ammaa අම්මා  thaaththaa තාත්තා  akkaa අක්කා  malli මල්ලි  nangii නංගී  ayyaa අයියා  oyaata ඔයාට  eyaa එයා "
            + "kohomadha කොහොමද  sthuthiyi ස්තුතියි  aayuboovan ආයුබෝවන්  hodhai හොඳයි  aeyi ඇයි  kaudha කවුද  koi කොයි "
            + "mokakdha මොකක්ද  monavadha මොනවද  epaa එපා  hari හරි  naehae නැහැ  naee නෑ  ov ඔව්  dhaen දැන් "
            + "yanavaa යනවා  yanawaa යනවා  karanna කරන්න  kiyanna කියන්න  gedhara ගෙදර  paasala පාසල  issellaa ඉස්සෙල්ලා "
            + "eka එක  dheka දෙක  thuna තුන  hathara හතර  adha අද  heta හෙට  iiyee ඊයේ  passee පස්සේ "
            + "kaeema කෑම  bath බත්  vathura වතුර  samboola සම්බෝල  aadharei ආදරෙයි  owungee ඔවුන්ගේ "
            + "sinhala සිංහල  lankaawa ලංකාව  indhiyaawa ඉන්දියාව  hambanthota හම්බන්තොට  nuwaraeliya නුවරඑළිය", SinhalaTest::singlish);
    }

    @Test public void keysThatCombineLightUp() {
        assertEquals("ත", Translit.combination("kat", "h"));
        assertEquals("ථ", Translit.combination("th", "h"));
        assertEquals("ථ", Translit.combination("t", "H"));                // with the shift held down
        assertEquals("ඟ", Translit.combination("nn", "g"));
        assertEquals("ආ", Translit.combination("ma", "a"));
        assertEquals("ඈ", Translit.combination("nae", "e"));
        assertNull("the long vowel is complete", Translit.combination("maa", "a"));
        assertNull(Translit.combination("naee", "e"));
        assertNull(Translit.combination("yanavaa", "i"));
        assertNull(Translit.combination("k", "a"));
        assertNull(Translit.combination("", "h"));
    }

    /** At the end of a word ai and au are two sounds. Typed alone they are also offered as the letters ඓ and ඖ. */
    @Test public void aiAndAu() {
        check("ai අයි  kai කයි  shai ශයි  au අව්  nai නයි  hodhai හොඳයි  kaudha කවුද  waidhya වෛද්‍ය  aithihaasika ඓතිහාසික", SinhalaTest::singlish);
    }

    @Test public void joinedLetters() {
        check("shrii ශ්‍රී  prashnaya ප්‍රශ්නය  pradhaana ප්‍රධාන  raathriya රාත්‍රිය  vidhyaawa විද්‍යාව  waidhya වෛද්‍ය "
            + "nyaaya න්‍යාය  aachaarya ආචාර්ය  krushi කෘෂි  dharma ධර්ම  bauddha බෞද්ධ  gnaanaya ඥානය", SinhalaTest::singlish);
    }

    @Test public void nasalLetters() {
        check("ganga ගඟ  gangaa ගංගා  sangiithaya සංගීතය  machang මචං  singha සිංහ  kolamba කොළඹ  handha හඳ  sandhahaa සඳහා "
            + "kandha කන්ද  kandhu කඳු  sindhu සින්දු", SinhalaTest::singlish);
    }

    /** Capitals say exactly which letter is meant. Without them the usual word is chosen. */
    @Test public void withAndWithoutCapitals() {
        check("puLuwan පුළුවන්  puluwan පුළුවන්  karuNaakara කරුණාකර  karunaakara කරුණාකර  kaLaa කළා  kalaa කළා  kaLu කළු  kalu කළු "
            + "Ayi ඇයි  saraNayi සරණයි  saranayi සරණයි  bana බණ  wisha විෂ  visheesha විශේෂ  bhaashaava භාෂාව  raajapaksha රාජපක්ෂ",
            SinhalaTest::singlish);
    }

    /** Most people leave out the h of dh. The letters as typed still win when they are a word: adu, bada, ata. */
    @Test public void withoutTheH() {
        check("gedara ගෙදර  kohomada කොහොමද  hodai හොඳයි  deka දෙක  ada අද  dennam දෙන්නම්  monawada මොනවද  gedaradi ගෙදරදි "
            + "oyaada ඔයාද  mathakada මතකද  widyaawa විද්‍යාව  karanda කරන්ඩ  adu අඩු  podi පොඩි  bada බඩ  wadaa වඩා  mata මට  ata අට "
            + "kota කොට  da ඩ", SinhalaTest::singlish);
        assertEquals("a name you added", "දිල්ශානි", words.pick(Translit.readings("dilshaani"), List.of("දිල්ශානි"), false));
        assertEquals("a common word stays", "මල", words.pick(Translit.readings("mala"), List.of("මළ"), false));
    }

    /** The keys in the order they are pressed: the kombuva comes before its consonant. */
    @Test public void wijesekara() {
        String rakaransaya = "\u0DCA\u200Dර", yansaya = "\u0DCA\u200Dය";
        check("ෙගදර ගෙදර  ෙකාෙහාමද කොහොමද  ෙකා් කෝ  ෙක් කේ  ෙකෟ කෞ  ෙෙක කෛ  ෙප" + rakaransaya + "්ම ප්‍රේම  විද" + yansaya + "ාව විද්‍යාව "
            + "අා ආ  අැ ඇ  අෑ ඈ  උෟ ඌ  එ් ඒ  ෙඑ ඓ  ඔ් ඕ  ඔෟ ඖ  ෙකාළඹ කොළඹ  ශ" + rakaransaya + "ී ශ්‍රී", Wijesekara::convert);
    }

    @Test public void backspaceTakesWhatOneKeyWrote() {
        assertEquals(1, Wijesekara.lastKey("කා"));
        assertEquals(2, Wijesekara.lastKey("පළු"));
        assertEquals(3, Wijesekara.lastKey("විද්\u200Dය"));
        assertEquals(3, TextTools.lastUnit("ප්\u200Dර"));        // no invisible joiner stays behind
        assertEquals(0, TextTools.lastUnit("ගෙදර"));             // the app decides
    }

    @Test public void dictionary() {
        assertTrue(words.uses("ගෙදර") > words.uses("ගෙදරට"));
        assertEquals(0, words.uses("ගෙදරරර"), 0);
        assertTrue(words.complete("ගෙද", 5).contains("ගෙදර"));
        assertEquals("පළමු", words.correct("පලමු"));
        assertNull(words.correct("ගෙදර"));
        assertTrue(words.alike(Translit.readings("yanawa"), 3).contains("යනවා"));
        assertEquals("a word of your own comes first", "ගංග", words.pick(Translit.readings("ganga"), List.of("ගංග"), false));
    }
}
