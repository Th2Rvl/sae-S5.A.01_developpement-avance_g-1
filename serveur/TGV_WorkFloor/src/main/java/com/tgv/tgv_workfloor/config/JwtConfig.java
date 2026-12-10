package com.tgv.tgv_workfloor.config;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Signature (encodeur) et vérification (décodeur) des jetons JWT de l'API, en HMAC SHA-256. */
@Configuration
public class JwtConfig {

    /** HS256 exige une clé d'au moins 256 bits. */
    private static final int TAILLE_MIN_OCTETS = 32;

    private final SecretKey cle;

    public JwtConfig(@Value("${tgv.jwt.secret}") String secret) {
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < TAILLE_MIN_OCTETS) {
            throw new IllegalStateException(
                    "JWT_SECRET doit faire au moins " + TAILLE_MIN_OCTETS + " octets");
        }
        this.cle = new SecretKeySpec(octets, "HmacSHA256");
    }

    /** Signe les jetons émis à la connexion (en-tête HS256 par défaut). */
    @Bean
    public JwtEncoder jwtEncoder() {
        return NimbusJwtEncoder.withSecretKey(cle).build();
    }

    /** Vérifie la signature et l'expiration des jetons reçus sur /api/**. */
    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(cle).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
