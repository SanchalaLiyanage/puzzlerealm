package com.puzzlerealm.backend.auth.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.puzzlerealm.backend.common.exception.InvalidAvatarException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Upload safety rules for profile pictures: real type from magic bytes, size and dimension limits. */
class AvatarImagePolicyTest {
    private static byte[] image(String format, int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    /** Builds just enough of a WebP container for the header parser (no decodable pixels needed). */
    private static byte[] webp(String chunk, int w, int h) {
        byte[] b = new byte[40];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, b, 0, 4);
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, b, 8, 4);
        System.arraycopy(chunk.getBytes(StandardCharsets.US_ASCII), 0, b, 12, 4);
        switch (chunk) {
        case "VP8X" -> {
            int cw = w - 1, ch = h - 1;
            b[24] = (byte) cw;
            b[25] = (byte) (cw >> 8);
            b[26] = (byte) (cw >> 16);
            b[27] = (byte) ch;
            b[28] = (byte) (ch >> 8);
            b[29] = (byte) (ch >> 16);
        }
        case "VP8 " -> {
            b[23] = (byte) 0x9D;
            b[24] = 0x01;
            b[25] = 0x2A;
            b[26] = (byte) w;
            b[27] = (byte) (w >> 8);
            b[28] = (byte) h;
            b[29] = (byte) (h >> 8);
        }
        default -> {
            int bits = (w - 1) | ((h - 1) << 14);
            b[20] = 0x2F;
            b[21] = (byte) bits;
            b[22] = (byte) (bits >> 8);
            b[23] = (byte) (bits >> 16);
            b[24] = (byte) (bits >> 24);
        }
        }
        return b;
    }

    @Test
    void acceptsPngAndJpegAndReportsServerDeterminedType() throws IOException {
        assertEquals("image/png", AvatarImagePolicy.validate(image("png", 256, 256)).contentType());
        assertEquals("image/jpeg", AvatarImagePolicy.validate(image("jpg", 256, 128)).contentType());
    }

    @Test
    void acceptsAllWebpLayouts() {
        for (String chunk : new String[] { "VP8X", "VP8 ", "VP8L" }) {
            assertEquals("image/webp", AvatarImagePolicy.validate(webp(chunk, 512, 512)).contentType(),
                    chunk);
        }
        assertEquals(300, AvatarImagePolicy.webpSize(webp("VP8X", 300, 200))[0]);
        assertEquals(200, AvatarImagePolicy.webpSize(webp("VP8L", 300, 200))[1]);
    }

    @Test
    void rejectsNonImagesAndRiskyFormatsWhateverTheirName() {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>"
                .getBytes(StandardCharsets.UTF_8);
        byte[] gif = "GIF89a............".getBytes(StandardCharsets.US_ASCII);
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        for (byte[] bad : new byte[][] { svg, gif, html }) {
            assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(bad));
        }
    }

    @Test
    void rejectsEmptyOversizedAndCorruptFiles() throws IOException {
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(new byte[0]));
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(null));
        byte[] big = new byte[AvatarImagePolicy.MAX_BYTES + 1];
        System.arraycopy(image("png", 64, 64), 0, big, 0, 40);
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(big));
        // PNG signature with no valid body: the header cannot be read.
        byte[] corrupt = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0 };
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(corrupt));
    }

    @Test
    void enforcesDimensionBounds() throws IOException {
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(image("png", 16, 16)));
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(webp("VP8X", 5000, 100)));
        assertThrows(InvalidAvatarException.class, () -> AvatarImagePolicy.validate(webp("VP8X", 100, 5000)));
    }
}
