package lk.offline.keyboard;

/** Optional Unicode text styles for English. These are characters, not app-level font settings. */
public final class EnglishFonts {
    private static final String[] NAMES = {
        "Normal", "Bold", "Italic", "Bold italic", "Script", "Bold script",
        "Fraktur", "Bold fraktur", "Double-struck", "Sans-serif", "Sans bold",
        "Sans italic", "Sans bold italic", "Monospace", "Circled", "Negative circled",
        "Squared", "Negative squared", "Small caps", "Tiny", "Wide", "Strikethrough", "Underline"
    };
    private static final int STRIKE = 21, UNDERLINE = 22;

    private EnglishFonts() {}

    public static int count() { return NAMES.length; }
    public static String name(int style) { return NAMES[style]; }
    public static String preview(int style) { return apply("Aa 123", style); }

    public static String apply(String input, int style) {
        if (style <= 0 || style >= NAMES.length) return input;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < input.length();) {
            int cp = input.codePointAt(i);
            i += Character.charCount(cp);
            out.appendCodePoint(map(cp, style));
            if (style >= STRIKE && cp > ' ') out.append(style == STRIKE ? '\u0336' : '\u0332');
        }
        return out.toString();
    }

    private static int map(int cp, int style) {
        if (style == 4) return mappedTable(cp, SCRIPT_UPPER, SCRIPT_LOWER);
        if (style == 6) return mappedTable(cp, FRAKTUR_UPPER, FRAKTUR_LOWER);
        if (style == 8) {
            if (cp >= '0' && cp <= '9') return 0x1D7D8 + cp - '0';
            return mappedTable(cp, DOUBLE_UPPER, DOUBLE_LOWER);
        }
        if (style == 14) return circled(cp);
        if (style == 15) return negativeCircled(cp);
        if (style == 16) return boxed(cp, 0x1F130);
        if (style == 17) return boxed(cp, 0x1F170);
        if (style == 18) return mappedTable(cp, null, SMALL_CAPS);
        if (style == 19) return mappedTable(cp, null, TINY);
        if (style == 20) return cp > ' ' && cp <= '~' ? 0xFF01 + cp - '!' : cp;

        int upper = 0, lower = 0, digits = 0;
        switch (style) {
            case 1: upper = 0x1D400; lower = 0x1D41A; digits = 0x1D7CE; break;
            case 2: upper = 0x1D434; lower = 0x1D44E; break;
            case 3: upper = 0x1D468; lower = 0x1D482; break;
            case 5: upper = 0x1D4D0; lower = 0x1D4EA; break;
            case 7: upper = 0x1D56C; lower = 0x1D586; break;
            case 9: upper = 0x1D5A0; lower = 0x1D5BA; break;
            case 10: upper = 0x1D5D4; lower = 0x1D5EE; digits = 0x1D7EC; break;
            case 11: upper = 0x1D608; lower = 0x1D622; break;
            case 12: upper = 0x1D63C; lower = 0x1D656; break;
            case 13: upper = 0x1D670; lower = 0x1D68A; digits = 0x1D7F6; break;
            default: return cp;
        }
        if (cp >= 'A' && cp <= 'Z') return upper + cp - 'A';
        if (cp >= 'a' && cp <= 'z') {
            if (style == 2 && cp == 'h') return 0x210E;
            return lower + cp - 'a';
        }
        if (digits != 0 && cp >= '0' && cp <= '9') return digits + cp - '0';
        return cp;
    }

    private static int mappedTable(int cp, String upper, String lower) {
        if (cp >= 'A' && cp <= 'Z' && upper != null) return upper.codePointAt(upper.offsetByCodePoints(0, cp - 'A'));
        if (cp >= 'a' && cp <= 'z') return lower.codePointAt(lower.offsetByCodePoints(0, cp - 'a'));
        return cp;
    }

    private static int circled(int cp) {
        if (cp >= 'A' && cp <= 'Z') return 0x24B6 + cp - 'A';
        if (cp >= 'a' && cp <= 'z') return 0x24D0 + cp - 'a';
        if (cp >= '1' && cp <= '9') return 0x2460 + cp - '1';
        if (cp == '0') return 0x24EA;
        return cp;
    }

    // these three styles only exist as capitals
    private static int negativeCircled(int cp) {
        if (cp >= 'a' && cp <= 'z') cp -= 'a' - 'A';
        if (cp >= 'A' && cp <= 'Z') return 0x1F150 + cp - 'A';
        if (cp >= '1' && cp <= '9') return 0x2776 + cp - '1';
        if (cp == '0') return 0x24FF;
        return cp;
    }

    private static int boxed(int cp, int upperStart) {
        if (cp >= 'a' && cp <= 'z') cp -= 'a' - 'A';
        if (cp >= 'A' && cp <= 'Z') return upperStart + cp - 'A';
        return cp;
    }

    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final String TINY = "ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖᑫʳˢᵗᵘᵛʷˣʸᶻ";
    private static final String SCRIPT_UPPER =
            "𝒜ℬ𝒞𝒟ℰℱ𝒢ℋℐ𝒥𝒦ℒℳ𝒩𝒪𝒫𝒬ℛ𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵";
    private static final String SCRIPT_LOWER =
            "𝒶𝒷𝒸𝒹ℯ𝒻ℊℎ𝒾𝒿𝓀𝓁𝓂𝓃ℴ𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏";
    private static final String FRAKTUR_UPPER =
            "𝔄𝔅ℭ𝔇𝔈𝔉𝔊ℌℑ𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ";
    private static final String FRAKTUR_LOWER =
            "𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷";
    private static final String DOUBLE_UPPER =
            "𝔸𝔹ℂ𝔻𝔼𝔽𝔾ℍ𝕀𝕁𝕂𝕃𝕄ℕ𝕆ℙℚℝ𝕊𝕋𝕌𝕍𝕎𝕏𝕐ℤ";
    private static final String DOUBLE_LOWER =
            "𝕒𝕓𝕔𝕕𝕖𝕗𝕘𝕙𝕚𝕛𝕜𝕝𝕞𝕟𝕠𝕡𝕢𝕣𝕤𝕥𝕦𝕧𝕨𝕩𝕪𝕫";
}
