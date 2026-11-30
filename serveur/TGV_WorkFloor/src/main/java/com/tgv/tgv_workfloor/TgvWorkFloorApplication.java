package com.tgv.tgv_workfloor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class TgvWorkFloorApplication {

    public static void main(String[] args) {

        SpringApplication.run(TgvWorkFloorApplication.class, args);
    }

}
