package com.tgv.tgv_workfloor.security;

import com.tgv.tgv_workfloor.service.JetonService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration de Spring Security, en deux chaînes :
 * <ol>
 *   <li>API mobile (/api/**) : sans session, authentifiée par jeton JWT ;</li>
 *   <li>interface web : page de connexion /connexion et session.</li>
 * </ol>
 */
@Configuration
public class SecurityConfig {

    /**
     * Chaîne de l'API, essayée en premier : elle ne concerne que /api/**. Seule la connexion est
     * publique ; toute autre route exige l'en-tête "Authorization: Bearer <jeton>".
     * Une requête refusée reçoit un 401/403, jamais une redirection vers la page de connexion.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/connexion").permitAll()
                        .anyRequest().authenticated()
                )
                // Pas de cookie de session, donc pas d'attaque CSRF possible : protection inutile
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Vérifie le jeton avec le JwtDecoder de JwtConfig (signature + expiration)
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurRoles()))
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())  // 401
                        .accessDeniedHandler(new BearerTokenAccessDeniedHandler())            // 403
                );
        return http.build();
    }

    /**
     * Chaîne de l'interface web, pour tout ce que la chaîne de l'API n'a pas pris. La page de
     * connexion, la page d'erreur et les ressources statiques sont publiques, tout le reste exige
     * d'être connecté.
     */
    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   UtilisateurDetailsService utilisateurDetailsService) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/connexion", "/error", "/css/**", "/js/**", "/img/**").permitAll()
                        .anyRequest().authenticated()
                )
                // loginPage fixe aussi l'URL du POST (/connexion) et l'échec (/connexion?error)
                .formLogin(form -> form
                        .loginPage("/connexion")
                        // true : toujours /atelier après le login, même si une autre page avait été demandée
                        .defaultSuccessUrl("/atelier", true)
                )
                // Case "Rester connecté sur ce poste" (champ remember-me du formulaire)
                .rememberMe(rememberMe -> rememberMe.userDetailsService(utilisateurDetailsService))
                .logout(logout -> logout.logoutSuccessUrl("/connexion?logout"));
        return http.build();
    }

    /**
     * Transforme le claim "role" du jeton (ex. LIVREUR) en autorité ROLE_LIVREUR, pour que
     * hasRole("LIVREUR") fonctionne sur les routes de l'API.
     */
    private JwtAuthenticationConverter convertisseurRoles() {
        JwtGrantedAuthoritiesConverter autorites = new JwtGrantedAuthoritiesConverter();
        autorites.setAuthoritiesClaimName(JetonService.CLAIM_ROLE);
        autorites.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(autorites);
        return convertisseur;
    }

    /**
     * Vérifie un couple login / mot de passe : charge l'utilisateur depuis la base, compare avec
     * BCrypt et contrôle que le compte est actif. Utilisé par AuthService (connexion de l'API).
     */
    @Bean
    public AuthenticationManager authenticationManager(UtilisateurDetailsService utilisateurDetailsService,
                                                       PasswordEncoder encodeurMotDePasse) {
        DaoAuthenticationProvider fournisseur = new DaoAuthenticationProvider(utilisateurDetailsService);
        fournisseur.setPasswordEncoder(encodeurMotDePasse);
        return new ProviderManager(fournisseur);
    }

    /** Encodeur des mots de passe (BCrypt), utilisé pour comparer avec le hash en base. */
    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder();
    }
}
