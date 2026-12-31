package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Every emoji of Unicode 16, from assets/emoji.txt, with a search in English and Sinhala. */
public final class Emoji {
    private Emoji() {}

    public static final String[] TABS = {"🕘", "😀", "👋", "🐶", "🍎", "🚗", "⚽", "💡", "❤️", "🏁"};
    public static final String[] TITLES = {"Recent", "Smileys", "People", "Animals & nature", "Food & drink", "Travel & places",
            "Activities", "Objects", "Symbols", "Flags"};
    private static final int RECENT = 32;
    private static final String FIRST = "🇱🇰 😂 ❤️ 👍 🙏 😍 😊 😭 🔥 🎉";

    public static final class Item {
        public final String emoji, name;
        final boolean tones;
        final String[] people;             // the man and the woman
        Item(String line) {
            String[] f = line.split("\t");
            emoji = f[0];
            tones = f[1].endsWith("*");
            name = tones ? f[1].substring(0, f[1].length() - 1) : f[1];
            people = f.length > 2 ? f[2].split(" ") : new String[0];
        }
    }

    private static List<List<Item>> groups;                 // groups[0] is empty: recent ones are kept apart
    private static List<String> recent;

    /** Reads the list. Emoji this phone (or the chosen emoji font) can not draw are left out, unless all is set. */
    public static synchronized void load(Context c, Typeface font, boolean all) {
        List<List<Item>> list = new ArrayList<>();
        list.add(new ArrayList<>());
        Paint paint = new Paint();
        paint.setTypeface(font);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getAssets().open("emoji.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.startsWith("# ")) { list.add(new ArrayList<>()); continue; }
                Item item = new Item(line);
                if (all || paint.hasGlyph(item.emoji)) list.get(list.size() - 1).add(item);
            }
        } catch (IOException missing) {
            // the emoji page then only shows recent ones
        }
        while (list.size() < TABS.length) list.add(new ArrayList<>());
        groups = list;
    }

    public static synchronized boolean loaded() { return groups != null; }

    public static synchronized List<Item> group(int i) { return groups == null ? Collections.emptyList() : groups.get(i); }

    // ---- recent ----

    public static synchronized List<String> recent(Context c) {
        if (recent == null) recent = new ArrayList<>(Arrays.asList(Prefs.get(c).getString("recentEmoji", FIRST).split(" ")));
        return new ArrayList<>(recent);
    }

    /** Puts an emoji in front of the recent ones. The keyboard does not call this in private mode. */
    public static synchronized void used(Context c, String emoji) {
        recent(c);
        recent.remove(emoji);
        recent.add(0, emoji);
        while (recent.size() > RECENT) recent.remove(recent.size() - 1);
        Prefs.get(c).edit().putString("recentEmoji", String.join(" ", recent)).apply();
    }

    static synchronized void reload() { recent = null; }

    // ---- skin tones ----

    /** Other versions of an emoji: skin tones, then the man and the woman. Empty if there are none. */
    public static List<String> versions(String emoji) {
        List<String> list = new ArrayList<>();
        for (int g = 1; g < TABS.length; g++)
            for (Item i : group(g)) {
                if (!i.emoji.equals(emoji)) continue;
                if (i.tones) for (int colour = 0x1F3FB; colour <= 0x1F3FF; colour++) list.add(tone(emoji, colour));
                list.addAll(Arrays.asList(i.people));
                if (!list.isEmpty()) list.add(0, emoji);
                return list;
            }
        return list;
    }

    /** The colour goes after the first character, in place of the mark that says "draw this as an emoji". */
    static String tone(String emoji, int colour) {
        int first = Character.charCount(emoji.codePointAt(0));
        String rest = emoji.substring(first);
        return emoji.substring(0, first) + new String(Character.toChars(colour)) + (rest.startsWith("\uFE0F") ? rest.substring(1) : rest);
    }

    // ---- search ----

    private static final String[] WORDS = {
        "😀 smile happy හිනා සතුට", "😂 laugh lol හිනා", "🤣 rofl laugh හිනා", "😊 blush happy සතුට",
        "😍 love eyes ආදරය", "😘 kiss හාදු", "😉 wink ඇහැ", "😎 cool sunglasses", "🤔 think හිතනවා",
        "😴 sleep නින්ද", "😷 mask sick ලෙඩ", "🤒 fever sick උණ ලෙඩ", "😢 sad cry දුක ඇඬීම",
        "😭 cry sob ඇඬීම දුක", "😡 angry කේන්ති තරහ", "😱 scared shock බය", "🥳 party පාටි", "🥺 please අනේ",
        "👍 ok yes good like හොඳයි හරි", "👎 no bad dislike නරකයි", "👌 ok perfect හරි", "👏 clap අප්පුඩි",
        "🙏 thanks please ස්තූතියි ආයුබෝවන්", "👋 hi bye wave ආයුබෝවන්", "💪 strong ශක්තිය", "👀 eyes look ඇස්",
        "💃 dance නැටුම්", "🏃 run දුවනවා", "👶 baby බබා", "👩 woman mother අම්මා", "👨 man father තාත්තා",
        "🐶 dog බල්ලා", "🐱 cat පූසා", "🐘 elephant අලියා", "🐆 leopard කොටියා", "🦁 lion සිංහයා",
        "🐵 monkey වඳුරා", "🐍 snake නයා සර්පයා", "🐠 fish මාළු", "🐔 chicken කුකුළා", "🐦 bird කුරුල්ලා",
        "🦚 peacock මොනරා", "🐊 crocodile කිඹුලා", "🌸 flower මල්", "🌹 rose රෝස මල්", "🌴 palm coconut tree පොල් ගස",
        "🌳 tree ගස", "🌞 sun ඉර", "🌝 moon හඳ", "🌧️ rain වැස්ස", "🌈 rainbow දේදුන්න", "🌊 sea wave මුහුද",
        "🍌 banana කෙසෙල්", "🥭 mango අඹ", "🍍 pineapple අන්නාසි", "🥥 coconut පොල්", "🍚 rice බත්",
        "🍛 curry rice බත් කරි", "🍞 bread පාන්", "🍳 egg බිත්තර", "🍗 chicken meat මස්", "🍰 cake කේක්",
        "☕ coffee tea තේ කෝපි", "🍵 tea තේ", "🚗 car කාර්", "🚌 bus බස්", "🛺 tuk threewheel ත්‍රීවීල්",
        "🚂 train කෝච්චිය දුම්රිය", "✈️ plane flight ගුවන් යානය", "🚲 bicycle බයිසිකල්", "🚢 ship නැව",
        "🏠 home house ගෙදර", "🏫 school පාසල ඉස්කෝලේ", "🏥 hospital රෝහල", "🛕 temple kovil කෝවිල",
        "☸️ buddhism dharma බුදු දහම", "🏖️ beach වෙරළ", "⛰️ mountain කන්ද", "🏏 cricket ක්‍රිකට්",
        "⚽ football soccer පාපන්දු", "🏆 trophy win ජය", "🎉 celebrate party සැමරුම", "🎂 birthday cake උපන්දිනය",
        "🎁 gift තෑග්ග", "🪔 lamp පහන", "🎤 sing mic සින්දු", "🎧 music headphones සංගීතය",
        "📱 phone ෆෝන් දුරකථනය", "💻 laptop computer පරිගණකය", "📷 camera photo කැමරාව", "💡 idea light අදහස",
        "⏰ alarm time වෙලාව", "💰 money සල්ලි මුදල්", "📚 books පොත්", "✏️ pencil write පැන්සල", "🔒 lock",
        "🔑 key යතුර", "💊 medicine pill බෙහෙත්", "❤️ love heart ආදරය හදවත", "💔 broken heart දුක",
        "🔥 fire hot ගිනි", "✨ sparkle දිලිසෙන", "⭐ star තරුව", "💯 hundred සියය", "✅ done check හරි",
        "❌ wrong cross වැරදියි", "❓ question ප්‍රශ්නය", "⚠️ warning අවවාදයයි", "🇱🇰 sri lanka flag ලංකා ධජය කොඩිය"
    };

    /** Emoji whose English or Sinhala name has a word that starts with the query. */
    public static List<String> search(String query) {
        String q = " " + query.trim().toLowerCase(Locale.ROOT);
        if (q.length() < 2) return Collections.emptyList();
        Set<String> found = new LinkedHashSet<>();
        for (String row : WORDS) if (row.contains(q)) found.add(row.substring(0, row.indexOf(' ')));
        for (int g = 1; g < TABS.length; g++)
            for (Item i : group(g)) if ((" " + i.name.toLowerCase(Locale.ROOT)).contains(q)) found.add(i.emoji);
        return new ArrayList<>(found);
    }
}
