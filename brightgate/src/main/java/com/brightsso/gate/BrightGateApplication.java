package com.brightsso.gate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.brightsso")
public class BrightGateApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrightGateApplication.class, args);
    }
}
