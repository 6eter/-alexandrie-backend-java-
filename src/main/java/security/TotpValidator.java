package security;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Locale;

public final class TotpValidator {

    private static final int PERIOD_SECONDS = 30;
    private static final int SKEW = 1;
    private static final int DIGITS = 6;
    private static final int[] POW10 = {
            1, 10, 100, 1_000, 10_000, 100_000, 1_000_000, 10_000_000, 100_000_000
    };
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private TotpValidator() {
    }

    public static boolean validate(String passcode, String secretBase32) {
        return validate(passcode, secretBase32, Instant.now());
    }

    public static boolean validate(String passcode, String secretBase32, Instant now) {
        if (passcode == null || secretBase32 == null || now == null) {
            return false;
        }

        String normalizedCode = passcode.trim();
        if (!normalizedCode.matches("\\d{" + DIGITS + "}")) {
            return false;
        }

        byte[] keyBytes;
        try {
            keyBytes = decodeBase32(secretBase32);
        } catch (IllegalArgumentException ex) {
            return false;
        }

        long counter = Math.floorDiv(now.getEpochSecond(), PERIOD_SECONDS);

        long[] countersToCheck = new long[1 + SKEW * 2];
        int idx = 0;
        countersToCheck[idx++] = counter;
        for (int i = 1; i <= SKEW; i++) {
            countersToCheck[idx++] = counter + i;
            countersToCheck[idx++] = counter - i;
        }

        for (long c : countersToCheck) {
            if (c < 0) {
                continue;
            }
            String expected = generateHotp(keyBytes, c, DIGITS);
            if (constantTimeEquals(expected, normalizedCode)) {
                return true;
            }
        }
        return false;
    }

    private static String generateHotp(byte[] secret, long counter, int digits) {
        try {
            byte[] counterBytes = ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secret, "HmacSHA1"));
            byte[] hash = mac.doFinal(counterBytes);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % POW10[digits];
            return String.format(Locale.ROOT, "%0" + digits + "d", otp);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA1 for TOTP", ex);
        }
    }

    private static byte[] decodeBase32(String input) {
        String cleaned = input.trim().replace("=", "").toUpperCase(Locale.ROOT);
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Empty Base32 secret");
        }

        int buffer = 0;
        int bitsLeft = 0;
        byte[] out = new byte[(cleaned.length() * 5) / 8];
        int outPos = 0;

        for (int i = 0; i < cleaned.length(); i++) {
            char ch = cleaned.charAt(i);
            int val = BASE32_ALPHABET.indexOf(ch);
            if (val < 0) {
                throw new IllegalArgumentException("Invalid Base32 character: " + ch);
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[outPos++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return out;
    }

    private static boolean constantTimeEquals(String a, String b) {
        byte[] x = a.getBytes(StandardCharsets.UTF_8);
        byte[] y = b.getBytes(StandardCharsets.UTF_8);
        if (x.length != y.length) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < x.length; i++) {
            diff |= x[i] ^ y[i];
        }
        return diff == 0;
    }
}