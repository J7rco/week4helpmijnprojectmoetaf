package org.examples.startcode_v2.services;

import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Versleutelt wachtwoorden en controleert ze.
 *
 * We slaan NOOIT het wachtwoord zelf op, alleen een "hash": een vingerafdruk waaruit je het wachtwoord
 * niet kunt terugrekenen. We gebruiken PBKDF2 (zit in Java zelf, geen extra library nodig):
 *  - een willekeurige "salt" per wachtwoord: twee mensen met hetzelfde wachtwoord krijgen een andere hash;
 *  - heel vaak herhalen (ITERATIES): raden met een computer duurt daardoor erg lang.
 *
 * Opgeslagen vorm: pbkdf2_sha256$ITERATIES$SALT$HASH   (salt en hash in Base64)
 */
@Service
public class WachtwoordService {

    private static final String ALGORITME = "PBKDF2WithHmacSHA256";
    private static final int ITERATIES = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final String PREFIX = "pbkdf2_sha256";

    private final SecureRandom random = new SecureRandom();

    /** Maakt een nieuwe hash van een wachtwoord (bij account aanmaken). */
    public String maakHash(String wachtwoord) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(wachtwoord, salt, ITERATIES);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIX + "$" + ITERATIES + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
    }

    /** Klopt dit wachtwoord bij de opgeslagen hash? (bij inloggen) */
    public boolean klopt(String wachtwoord, String opgeslagenHash) {
        if (wachtwoord == null || opgeslagenHash == null) return false;
        String[] delen = opgeslagenHash.split("\\$");
        if (delen.length != 4 || !delen[0].equals(PREFIX)) return false;
        try {
            int iteraties = Integer.parseInt(delen[1]);
            byte[] salt = Base64.getDecoder().decode(delen[2]);
            byte[] verwacht = Base64.getDecoder().decode(delen[3]);
            byte[] berekend = pbkdf2(wachtwoord, salt, iteraties);
            // MessageDigest.isEqual vergelijkt altijd alle bytes, zodat je aan de tijd niet kunt zien hoeveel er klopte
            return MessageDigest.isEqual(verwacht, berekend);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] pbkdf2(String wachtwoord, byte[] salt, int iteraties) {
        try {
            PBEKeySpec spec = new PBEKeySpec(wachtwoord.toCharArray(), salt, iteraties, HASH_BITS);
            return SecretKeyFactory.getInstance(ALGORITME).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Wachtwoord versleutelen mislukt", e);
        }
    }
}
