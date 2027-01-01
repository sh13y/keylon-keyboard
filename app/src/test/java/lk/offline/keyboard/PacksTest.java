package lk.offline.keyboard;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

public class PacksTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test public void everyPackIsTheSameFileForEver() {
        Set<String> seen = new HashSet<>();
        for (EmojiPacks.Pack p : EmojiPacks.ALL) {
            assertTrue(p.id, p.id.matches("[a-z]+") && seen.add(p.id) && seen.add(p.sha256) && seen.add(p.url));
            assertTrue(p.id, p.sha256.matches("[0-9a-f]{64}"));
            assertTrue("a commit or a release, never a branch: " + p.url,
                    p.url.matches("https://raw\\.githubusercontent\\.com/[^/]+/[^/]+/[0-9a-f]{40}/.+\\.ttf|https://github\\.com/[^/]+/[^/]+/releases/download/.+\\.ttf"));
            assertTrue("says whose it is: " + p.id, p.about.contains("License") || p.about.contains("CC BY"));
        }
    }

    @Test public void onlyThePicturesAreKept() throws IOException {
        byte[] small = Font.make("CBDT", "abcde", "COLR", "xx", "cmap", "123", "glyf", "yyyyyy", "head", "4567");
        File from = folder.newFile(), to = folder.newFile();
        Files.write(from.toPath(), small);
        EmojiPacks.keepPictures(from, to);
        byte[] expected = Font.make("CBDT", "abcde", "cmap", "123", "head", "4567");
        assertArrayEquals(expected, Files.readAllBytes(to.toPath()));

        Files.write(from.toPath(), Font.make("COLR", "xx", "glyf", "yyyy"));
        assertThrows(IOException.class, () -> EmojiPacks.keepPictures(from, to));
    }

    @Test public void faces() {
        assertEquals("☺", EmojiPacks.face("☺\uFE0F"));
        assertEquals("🌧", EmojiPacks.face("🌧\uFE0F"));
        assertEquals("👍", EmojiPacks.face("👍"));
        assertEquals("👁\uFE0F\u200D🗨\uFE0F", EmojiPacks.face("👁\uFE0F\u200D🗨\uFE0F"));
    }

    /** Fonts with nothing in them but a list of tables. */
    private static final class Font {
        static byte[] make(String... tables) throws IOException {
            int n = tables.length / 2, power = Integer.highestOneBit(n), at = 12 + 16 * n;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(0x00010000);
            for (int s : new int[] {n, power * 16, Integer.numberOfTrailingZeros(power), (n - power) * 16}) out.writeShort(s);
            for (int i = 0; i < n; i++) {
                out.writeBytes(tables[2 * i]);
                out.writeInt(7);
                out.writeInt(at);
                out.writeInt(tables[2 * i + 1].length());
                at += (tables[2 * i + 1].length() + 3) / 4 * 4;
            }
            for (int i = 0; i < n; i++) {
                String data = tables[2 * i + 1];
                out.write(i == n - 1 ? data.getBytes() : ByteBuffer.allocate((data.length() + 3) / 4 * 4).put(data.getBytes()).array());
            }
            return bytes.toByteArray();
        }
    }
}
