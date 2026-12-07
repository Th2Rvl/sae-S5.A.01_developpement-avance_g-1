package com.tgv.tgv_workfloor.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Horloge de l'application, à l'heure de l'atelier (Rodez).
 * Les services la reçoivent par injection plutôt que d'appeler LocalDate.now() :
 * les tests peuvent ainsi fixer la date du jour.
 */
@Configuration
public class HorlogeConfig {

    public static final ZoneId FUSEAU_ATELIER = ZoneId.of("Europe/Paris");

    @Bean
    public Clock horloge() {
        return Clock.system(FUSEAU_ATELIER);
    }
}
