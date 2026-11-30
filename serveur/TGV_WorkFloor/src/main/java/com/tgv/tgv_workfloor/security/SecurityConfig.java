package com.tgv.tgv_workfloor.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration de Spring Security : page de connexion /connexion et encodage BCrypt.
 *
 * TODO : ajouter @Configuration et @EnableWebSecurity sur la classe une fois les deux
 * méthodes écrites. Tant qu'elles lèvent une exception, ces annotations empêcheraient
 * l'application (et le test contextLoads) de démarrer.
 */
@Configuration
public class SecurityConfig {

    /** Règles d'accès : /connexion et les ressources statiques publiques, le reste authentifié. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/connexion", "/error", "/css/**", "/js/**", "/img/**").permitAll()
                        .anyRequest().authenticated()
                )
                .formLogin(Customizer.withDefaults());
        return http.build();
    }
    /** Encodeur des mots de passe (BCrypt), utilisé pour comparer avec le hash en base. */
    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        throw new UnsupportedOperationException("À implémenter");
    }
}
