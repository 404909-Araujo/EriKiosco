package org.example.erikiosco;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class EriKioscoApplication {

    public static void main(String[] args) {
        SpringApplication.run(EriKioscoApplication.class, args);
    }

}
