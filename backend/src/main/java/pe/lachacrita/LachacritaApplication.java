package pe.lachacrita;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** La Chacrita: marketplace que conecta agricultores con compradores, sin intermediarios. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class LachacritaApplication {

    public static void main(String[] args) {
        SpringApplication.run(LachacritaApplication.class, args);
    }
}
