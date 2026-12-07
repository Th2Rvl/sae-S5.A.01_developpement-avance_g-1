package com.tgv.tgv_workfloor.service;

import com.tgv.tgv_workfloor.dto.AuthentificationReponseDto;
import com.tgv.tgv_workfloor.dto.AuthentificationRequeteDto;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/** Connexion de l'application mobile : vérifie les identifiants puis délivre un jeton JWT. */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JetonService jetonService;

    public AuthService(AuthenticationManager authenticationManager, JetonService jetonService) {
        this.authenticationManager = authenticationManager;
        this.jetonService = jetonService;
    }

    /**
     * Authentifie l'utilisateur et lui renvoie son jeton.
     *
     * @throws org.springframework.security.core.AuthenticationException si le login est inconnu,
     *         le mot de passe faux ou le compte désactivé (transformée en 401 par ApiExceptionHandler)
     */
    public AuthentificationReponseDto connecter(AuthentificationRequeteDto requete) {
        Authentication authentification = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        requete.identifiant(), requete.motDePasse()));

        Jwt jeton = jetonService.generer(authentification);
        return new AuthentificationReponseDto(
                jeton.getTokenValue(),
                jeton.getExpiresAt(),
                jeton.getClaimAsString(JetonService.CLAIM_ROLE));
    }
}
