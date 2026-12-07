package com.tgv.tgv_workfloor.security;

import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Configuration de Spring Security : page de connexion /connexion et encodage BCrypt. */
@Configuration
public class SecurityConfig {

    /**
     * Règles d'accès : la page de connexion, la page d'erreur et les ressources statiques sont
     * publiques, tout le reste exige d'être connecté.
     */
    @Bean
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

    /** Encodeur des mots de passe (BCrypt), utilisé pour comparer avec le hash en base. */
    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder();
    }
}
