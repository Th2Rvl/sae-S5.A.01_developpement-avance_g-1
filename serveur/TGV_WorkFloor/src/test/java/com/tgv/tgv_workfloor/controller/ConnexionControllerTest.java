package com.tgv.tgv_workfloor.controller;

import com.tgv.tgv_workfloor.controller.vue.ConnexionController;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

@Disabled("À implémenter")
@WebMvcTest(ConnexionController.class)
class ConnexionControllerTest {

    @Test
    void afficherConnexion_renvoieLaPageDeConnexion() {
    }

    @Test
    void pageProtegee_sansConnexion_redirigeVersConnexion() {
    }
}
