package com.puzzlerealm.backend.auth.domain;

import com.puzzlerealm.backend.common.exception.InvalidAvatarException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Decides whether uploaded bytes are an acceptable profile picture. Pure and stateless, so it is unit tested
 * without Spring.
 *
 * <p>The client-declared Content-Type and file name are never trusted: the type is derived from the file's own
 * magic bytes. Only JPEG, PNG and WebP are accepted. SVG and GIF are refused on purpose: SVG can carry script
 * and GIF can be animated or huge. Dimensions are read from the image header (no full decode), which stops
 * decompression bombs before any pixel memory is allocated.
 */
public final class AvatarImagePolicy {
    public static final int MAX_BYTES = 2 * 1024 * 1024;
    public static final int MAX_DIMENSION = 4096;
    public static final int MIN_DIMENSION = 32;

    private AvatarImagePolicy() {
    }

    /** A picture that passed every check, with the server-determined media type. */
    public record Accepted(String contentType) {
    }

    public static Accepted validate(byte[] bytes) {
        if (bytes == null || bytes.length == 0)
            throw new InvalidAvatarException("Choose an image to upload.");
        if (bytes.length > MAX_BYTES)
            throw new InvalidAvatarException("The image must be 2 MB or smaller.");
        String type = sniff(bytes);
        if (type == null)
            throw new InvalidAvatarException("Only JPEG, PNG or WebP images are supported.");
        int[] size = "image/webp".equals(type) ? webpSize(bytes) : rasterSize(bytes);
        if (size == null)
            throw new InvalidAvatarException("The image could not be read. Try a different file.");
        int width = size[0];
        int height = size[1];
        if (width < MIN_DIMENSION || height < MIN_DIMENSION)
            throw new InvalidAvatarException("The image is too small. Use at least 32 x 32 pixels.");
        if (width > MAX_DIMENSION || height > MAX_DIMENSION)
            throw new InvalidAvatarException("The image is too large. Use at most 4096 x 4096 pixels.");
        return new Accepted(type);
    }

    static String sniff(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A)
            return "image/png";
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF)
            return "image/jpeg";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W'
                && b[9] == 'E' && b[10] == 'B' && b[11] == 'P')
            return "image/webp";
        return null;
    }

    /** Reads width/height from a PNG or JPEG header without decoding the pixels. */
    private static int[] rasterSize(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext())
                return null;
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                return new int[] { reader.getWidth(0), reader.getHeight(0) };
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** The JDK has no WebP reader, so the three WebP header layouts (VP8, VP8L, VP8X) are parsed directly. */
    static int[] webpSize(byte[] b) {
        if (b.length < 30)
            return null;
        String chunk = new String(b, 12, 4, StandardCharsets.US_ASCII);
        switch (chunk) {
        case "VP8 ":
            // Key frame start code 9D 01 2A, then 14-bit little-endian width and height.
            if ((b[23] & 0xFF) != 0x9D || b[24] != 0x01 || b[25] != 0x2A)
                return null;
            return new int[] { ((b[27] & 0x3F) << 8) | (b[26] & 0xFF),
                    ((b[29] & 0x3F) << 8) | (b[28] & 0xFF) };
        case "VP8L":
            if ((b[20] & 0xFF) != 0x2F)
                return null;
            int bits = (b[21] & 0xFF) | (b[22] & 0xFF) << 8 | (b[23] & 0xFF) << 16 | (b[24] & 0xFF) << 24;
            return new int[] { (bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1 };
        case "VP8X":
            return new int[] { ((b[24] & 0xFF) | (b[25] & 0xFF) << 8 | (b[26] & 0xFF) << 16) + 1,
                    ((b[27] & 0xFF) | (b[28] & 0xFF) << 8 | (b[29] & 0xFF) << 16) + 1 };
        default:
            return null;
        }
    }
}
