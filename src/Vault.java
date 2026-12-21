package io.github.hunter23912.seuwlan;

import android.content.Context;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    private static final String ALIAS = "campus-v1";
    private static KeyStore store() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        return ks;
    }
    static synchronized void save(Context c, String user, String password) throws Exception {
        KeyStore ks = store();
        if (!ks.containsAlias(ALIAS)) {
            KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            gen.generateKey();
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, ks.getKey(ALIAS, null));
        byte[] data = new JSONArray().put(user).put(password).toString().getBytes(UTF_8);
        if (!c.getSharedPreferences("local",0).edit()
                .putString("iv",Base64.encodeToString(cipher.getIV(),2))
                .putString("data",Base64.encodeToString(cipher.doFinal(data),2)).commit())
            throw new java.io.IOException();
    }
    static synchronized JSONArray read(Context c) throws Exception {
        android.content.SharedPreferences p = c.getSharedPreferences("local",0);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,store().getKey(ALIAS,null),
                new GCMParameterSpec(128, Base64.decode(p.getString("iv",""),2)));
        return new JSONArray(new String(cipher.doFinal(Base64.decode(p.getString("data",""),2)),UTF_8));
    }
    static synchronized void clear(Context c) throws Exception {
        store().deleteEntry(ALIAS);
        if (!c.getSharedPreferences("local",0).edit().clear().commit()) throw new java.io.IOException();
    }
}
