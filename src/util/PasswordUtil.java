package util;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class PasswordUtil {
    private PasswordUtil() {}

    public static String bam(char[] p, char[] again) {
        if (!Arrays.equals(p, again)) throw new IllegalArgumentException("Hai mật khẩu chưa khớp.");
        String s = new String(p);
        if (s.isBlank()
                || s.length() < 8
                || s.indexOf(0) >= 0
                || s.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException(
                    "Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8.");
        return BCrypt.hashpw(s, BCrypt.gensalt(12));
    }

    public static boolean dung(char[] p, String hash) {
        if (hash == null || !hash.matches("[$]2[aby][$](0[4-9]|1[0-4])[$][./0-9A-Za-z]{53}"))
            return false;
        String s = new String(p);
        return !s.isBlank()
                && s.indexOf(0) < 0
                && s.getBytes(StandardCharsets.UTF_8).length <= 72
                && BCrypt.checkpw(s, "$2a" + hash.substring(3));
    }
}
