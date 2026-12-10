package com.tgv.tgv_workfloor.service;

import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Génère le jeton JWT remis à l'application mobile après une connexion réussie. */
@Service
public class JetonService {

    /** Claim portant le rôle, sans le préfixe "ROLE_" (ex. LIVREUR). */
    public static final String CLAIM_ROLE = "role";

    private static final String PREFIXE_ROLE = "ROLE_";

    private final JwtEncoder jwtEncoder;
    private final Duration dureeValidite;

    public JetonService(JwtEncoder jwtEncoder,
                        @Value("${tgv.jwt.duree-validite}") Duration dureeValidite) {
        this.jwtEncoder = jwtEncoder;
        this.dureeValidite = dureeValidite;
    }

    /**
     * Crée un jeton signé pour l'utilisateur authentifié : login dans "sub", rôle dans "role",
     * expiration après la durée de validité configurée.
     *
     * @return le jeton ; {@code getTokenValue()} est la chaîne à renvoyer au mobile et
     *         {@code getExpiresAt()} sa date d'expiration
     */
    public Jwt generer(Authentication authentication) {
        Instant maintenant = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(authentication.getName())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(dureeValidite))
                .claim(CLAIM_ROLE, role(authentication))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claims));
    }

    /** Rôle de l'utilisateur (un seul par utilisateur), "ROLE_LIVREUR" devient "LIVREUR". */
    private String role(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autorite -> autorite.startsWith(PREFIXE_ROLE))
                .map(autorite -> autorite.substring(PREFIXE_ROLE.length()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun rôle pour l'utilisateur " + authentication.getName()));
    }
}
