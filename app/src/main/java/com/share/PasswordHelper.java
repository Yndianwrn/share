package com.share;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.security.MessageDigest;
import android.util.Base64;
public class PasswordHelper {
    private static byte[] derive(String password, byte[] salt)
    {
        PBEKeySpec spec = new
                PBEKeySpec(password.toCharArray(), salt, 600000, 256);
        try { return
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (Exception e) { throw new
                IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    public static String hash(String password) {
        byte[] salt = new byte[16]; new
                SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP) +
                ":" + Base64.encodeToString(derive(password,salt),
                Base64.NO_WRAP);
    }
    public static boolean verify(String password, String
            stored) {
        String[] parts = stored.split(":");
        return MessageDigest.isEqual(derive(password,
                        Base64.decode(parts[0],Base64.NO_WRAP)),
                Base64.decode(parts[1],Base64.NO_WRAP));
    }
}