package lk.offline.keyboard;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.security.DigestOutputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Emoji of other makers, to download. Only packs that their makers give away for everybody are here. The address of a pack
 * always leads to the same file, and a file with another fingerprint is thrown away.
 */
final class EmojiPacks {
    private EmojiPacks() {}

    /** In the setting emojiFont: this and the id of a pack. Anything else there is the name of the user's own font file. */
    private static final String MARK = "pack:";

    static final class Pack {
        final String id, name, about, url, sha256;
        final int bytes, picture;

        Pack(String id, String name, int picture, int bytes, String about, String url, String sha256) {
            this.id = id; this.name = name; this.picture = picture; this.bytes = bytes; this.about = about; this.url = url; this.sha256 = sha256;
        }

        String size() { return Math.round(bytes / 1e6) + "MB"; }
    }

    private static final String RAW = "https://raw.githubusercontent.com/", HUB = "https://github.com/";

    static final List<Pack> ALL = Arrays.asList(
        new Pack("noto", "Android", R.drawable.pack_noto, 10673480, "Noto Color Emoji 2.051 by Google. SIL Open Font License 1.1.",
                RAW + "googlefonts/noto-emoji/8998f5dd683424a73e2314a8c1f1e359c19e8742/fonts/NotoColorEmoji.ttf", "72a635cb3d2f3524c51620cdde406b217204e8a6a06c6a096ff8ed4b5fd6e27b"),
        new Pack("fluent", "Windows", R.drawable.pack_fluent, 26888932, "Fluent Emoji by Microsoft, made into a font by tetunori. MIT License.",
                RAW + "tetunori/fluent-emoji-webfont/b7fc5ad4ceb3c7d665087040073d4b64490af96f/dist/FluentEmojiFlat.ttf", "951da552e63bd9e6b4ee375fe711a0cf523553568dd9c203888a43f872ab0dbb"),
        new Pack("twemoji", "Twitter", R.drawable.pack_twemoji, 3857500, "Twemoji 17.0.3 by Twitter, Inc and other contributors, made into a font by JoeBlakeB. CC BY 4.0.",
                HUB + "JoeBlakeB/ttf-twemoji/releases/download/17.0.3/Twemoji-17.0.3.ttf", "e7c433a9847eeae644a76bd6b915febd97f8e7835e66b538525e08d36de73fc3"),
        new Pack("blobs", "Blobs", R.drawable.pack_blobs, 13201264, "Blobmoji by Constantin A., after the emoji of Android 7. SIL Open Font License 1.1.",
                HUB + "C1710/blobmoji/releases/download/v15.1-beta1/Blobmoji.ttf", "61b588efe9960443a89de442feeab863744dea9dd169cba08c66762eb4d6952b"),
        new Pack("openmoji", "OpenMoji", R.drawable.pack_openmoji, 6696312, "OpenMoji 17 by HfG Schwäbisch Gmünd. CC BY-SA 4.0.",
                RAW + "hfg-gmuend/openmoji/f9fc506a3f913be9897ab0181d611d4c910a4104/font/OpenMoji-color-cbdt/OpenMoji-color-cbdt.ttf", "a541ac344a05bf1aa12585790c86bb2a40649940866d317d492f944bbf139795"));

    // ---- which one is in use ----

    /** The pack that is switched on, or null. */
    static Pack chosen(Context c) { return byId(Prefs.get(c).getString("emojiFont", "")); }

    private static Pack byId(String setting) {
        for (Pack p : ALL) if (setting.equals(MARK + p.id)) return p;
        return null;
    }

    /** What the user calls the emoji that are in use. */
    static String chosenName(Context c) {
        String setting = Prefs.get(c).getString("emojiFont", "");
        Pack p = byId(setting);
        return p != null ? p.name : setting.isEmpty() || setting.startsWith(MARK) ? "Default" : setting;
    }

    /** An emoji without the mark that says "draw this as an emoji": Android takes ☺ from the phone if a pack does not know the mark. */
    static String face(String emoji) {
        int end = emoji.length() - 1;
        return end > 0 && emoji.charAt(end) == '\uFE0F' && emoji.codePointCount(0, end) == 1 ? emoji.substring(0, end) : emoji;
    }

    static void use(Context c, Pack p) { Prefs.get(c).edit().putString("emojiFont", MARK + p.id).apply(); }

    // ---- the files ----

    static File file(Context c, Pack p) { return new File(folder(c), p.id + ".ttf"); }
    private static File folder(Context c) { return new File(c.getFilesDir(), "packs"); }
    static boolean ready(Context c, Pack p) { return file(c, p).exists(); }

    static void delete(Context c, Pack p) {
        if (p == chosen(c)) Prefs.get(c).edit().putString("emojiFont", "").apply();
        file(c, p).delete();
    }

    /** Removes what is left of a download that ended because the phone was switched off. */
    static void tidy(Context c) {
        File[] all = folder(c).listFiles();
        if (all != null && !busy()) for (File f : all) if (!f.getName().endsWith(".ttf")) f.delete();
    }

    // ---- downloading ----

    private static final class Job { volatile int percent; volatile boolean stop; }

    private static final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private static volatile String problem;

    static boolean busy() { return !jobs.isEmpty(); }

    /** 0 to 100, or -1 when this pack is not being downloaded. */
    static int percent(Pack p) {
        Job j = jobs.get(p.id);
        return j == null ? -1 : j.percent;
    }

    static void stop(Pack p) {
        Job j = jobs.get(p.id);
        if (j != null) j.stop = true;
    }

    /** What went wrong, told once. */
    static String problem() {
        String s = problem;
        problem = null;
        return s;
    }

    /** Downloads a pack and switches it on. It goes on when the screen is closed. */
    static void download(Context context, Pack p) {
        Context c = context.getApplicationContext();
        Job job = new Job();
        if (jobs.putIfAbsent(p.id, job) != null) return;
        problem = null;
        new Thread(() -> {
            File part = new File(folder(c), p.id + ".part"), font = new File(folder(c), p.id + ".new");
            try {
                folder(c).mkdirs();
                if (folder(c).getUsableSpace() < p.bytes + 10_000_000L) problem = "There is not enough free space on this phone.";
                else if (fetch(p, part, job)) {
                    keepPictures(part, font);
                    if (!font.renameTo(file(c, p))) throw new IOException("Could not save the file");
                    use(c, p);
                }
            } catch (IOException | GeneralSecurityException e) {
                problem = "The " + p.name + " emoji could not be downloaded. Is the phone online?";
            } finally {
                part.delete();
                font.delete();
                jobs.remove(p.id);
            }
        }, "emoji pack").start();
    }

    /** @return false if the user stopped it */
    private static boolean fetch(Pack p, File to, Job job) throws IOException, GeneralSecurityException {
        MessageDigest sum = MessageDigest.getInstance("SHA-256");
        long[] done = {0};
        try (OutputStream out = new DigestOutputStream(new FileOutputStream(to), sum)) {
            Updater.download(p.url, out, n -> {
                done[0] += n;
                job.percent = (int) Math.min(100, done[0] * 100 / p.bytes);
                return !job.stop && done[0] <= p.bytes;
            });
        }
        if (job.stop) return false;
        StringBuilder hex = new StringBuilder();
        for (byte b : sum.digest()) hex.append(String.format("%02x", b));
        if (!hex.toString().equals(p.sha256)) throw new IOException("This is not the expected file");
        return true;
    }

    /**
     * Copies a font without its shapes. Some fonts have every emoji twice: as a picture, which every Android can draw, and as
     * coloured shapes, which need Android 13. With both in the file, older phones would draw neither.
     */
    static void keepPictures(File from, File to) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(from, "r"); RandomAccessFile out = new RandomAccessFile(to, "rw")) {
            int version = in.readInt(), count = in.readUnsignedShort();
            in.skipBytes(6);
            List<int[]> tables = new ArrayList<>();                 // tag, checksum, offset, length
            boolean pictures = false;
            for (int i = 0; i < count; i++) {
                int[] t = {in.readInt(), in.readInt(), in.readInt(), in.readInt()};
                pictures |= t[0] == tag("CBDT");
                tables.add(t);
            }
            if (!pictures) throw new IOException("A font without pictures");
            for (String shapes : new String[] {"glyf", "loca", "COLR", "CPAL", "SVG "}) tables.removeIf(t -> t[0] == tag(shapes));
            int n = tables.size(), log = 31 - Integer.numberOfLeadingZeros(n), at = 12 + 16 * n;
            out.setLength(0);
            out.writeInt(version);
            for (int s : new int[] {n, 16 << log, log, 16 * n - (16 << log)}) out.writeShort(s);
            for (int[] t : tables) {
                for (int v : new int[] {t[0], t[1], at, t[3]}) out.writeInt(v);
                at += t[3] + 3 & ~3;
            }
            for (int[] t : tables) {
                out.seek(out.getFilePointer() + 3 & ~3);
                long done = 0;
                while (done < t[3]) {
                    long some = in.getChannel().transferTo(t[2] + done, t[3] - done, out.getChannel());
                    if (some <= 0) throw new IOException("The font is cut off");
                    done += some;
                }
            }
        }
    }

    private static int tag(String s) { return s.charAt(0) << 24 | s.charAt(1) << 16 | s.charAt(2) << 8 | s.charAt(3); }
}
