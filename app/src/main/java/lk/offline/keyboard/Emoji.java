package lk.offline.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Emoji categories in the usual chat-app order, and a small English + Sinhala search list. */
public final class Emoji {
    private Emoji() {}

    public static final String[] TABS = {"🕘", "😀", "👋", "🐶", "🍎", "🚗", "⚽", "💡", "❤️", "🏁"};

    private static final String[] GROUPS = {
        "",   // recent
        "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬",
        "👋 🤚 🖐️ ✋ 🖖 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 👐 🤲 🤝 🙏 ✍️ 💅 💪 👀 👄 🧠 👶 🧒 👦 👧 🧑 👨 👩 🧓 👴 👵 👮 👷 💂 🤱 🚶 🏃 💃 🕺",
        "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐘 🐔 🐧 🐦 🦆 🦅 🦉 🐝 🦋 🐌 🐞 🐢 🐍 🐙 🐠 🐬 🐳 🦚 🐊 🐆 🌸 🌹 🌺 🌻 🌼 🌷 🌱 🌴 🌳 🍀 🍁 🌞 🌝 🌚 🌧️ ⛈️ 🌈 🌊",
        "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥒 🌶️ 🌽 🥕 🍞 🧀 🍳 🥞 🍗 🍔 🍟 🍕 🌭 🥪 🌮 🍜 🍝 🍛 🍚 🍣 🍤 🍦 🍩 🍪 🍰 🍫 🍬 ☕ 🍵 🥤 🍹 🍺",
        "🚗 🚕 🚌 🚓 🚑 🚒 🚚 🚜 🏍️ 🛵 🚲 🛺 🚂 🚆 ✈️ 🚀 🚁 ⛵ 🚢 ⚓ 🏠 🏡 🏢 🏥 🏫 🏦 ⛪ 🛕 🕌 🏖️ 🏝️ ⛰️ 🌋 🏕️ 🗺️ 🌅 🌃",
        "⚽ 🏀 🏏 🏐 🎾 🏸 🏓 🏉 🥊 🥋 🏊 🚴 🏋️ 🧘 🎮 🎲 ♟️ 🎯 🎳 🎸 🎹 🥁 🎤 🎧 🎨 🎭 🎬 🏆 🥇 🥈 🥉 🎉 🎊 🎂 🎁 🎈 🪔",
        "📱 💻 ⌨️ 🖥️ 🖨️ 📷 📹 📺 📻 ☎️ 🔋 🔌 💡 🔦 ⏰ ⌚ 💰 💵 💳 📦 ✉️ 📧 📚 📖 📝 ✏️ 📌 📎 ✂️ 📅 🔒 🔑 🔨 🔧 💊 💉 🌂 👓 👜 👟",
        "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 💕 💞 💓 💗 💖 💘 💝 💯 ✨ ⭐ 🌟 🔥 💥 💫 ✅ ✔️ ❌ ❓ ❗ ⚠️ 🚫 🔔 🔕 💤 💬 ♻️ ➕ ➖ ➗ ✖️ ☸️ 🕉️ ✝️ ☪️",
        "🇱🇰 🏁 🚩 🏳️ 🏴 🏳️‍🌈 🇮🇳 🇲🇻 🇵🇰 🇧🇩 🇳🇵 🇨🇳 🇯🇵 🇰🇷 🇸🇬 🇲🇾 🇹🇭 🇦🇪 🇸🇦 🇶🇦 🇰🇼 🇮🇱 🇮🇹 🇫🇷 🇩🇪 🇬🇧 🇺🇸 🇨🇦 🇦🇺 🇳🇿 🇷🇺 🇧🇷"
    };

    private static final String[][] LISTS = new String[GROUPS.length][];
    private static final List<String> recent = new ArrayList<>();

    static {
        for (int i = 1; i < GROUPS.length; i++) LISTS[i] = GROUPS[i].split(" ");
        for (String s : "🇱🇰 😂 ❤️ 👍 🙏 😍 😊 😭 🔥 🎉".split(" ")) recent.add(s);
    }

    public static String[] group(int i) {
        return i == 0 ? recent.toArray(new String[0]) : LISTS[i];
    }

    /** Recent emoji are kept in memory only. */
    public static void used(String emoji) {
        recent.remove(emoji);
        recent.add(0, emoji);
        while (recent.size() > 32) recent.remove(recent.size() - 1);
    }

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

    public static List<String> search(String query) {
        List<String> found = new ArrayList<>();
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return found;
        for (String row : WORDS) {
            if (row.contains(" " + q)) found.add(row.substring(0, row.indexOf(' ')));
        }
        return found;
    }
}
