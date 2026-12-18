package com.example.gym;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GymBookingApplication {
    public static void main(String[] args) {
        SpringApplication.run(GymBookingApplication.class, args);
    }

    @Bean
    Clock gymClock() {
        return Clock.system(ZoneId.of("Europe/Copenhagen"));
    }
}
