package com.star.springcopilot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class SpringcopilotApplication {

    public static void main(String[] args) {
        // PostgreSQL rejects the legacy alias "Asia/Calcutta" that Windows JVMs report; use the canonical id.
        if ("Asia/Calcutta".equals(TimeZone.getDefault().getID())) {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        }
        SpringApplication.run(SpringcopilotApplication.class, args);
    }

}
