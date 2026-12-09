package com.supremeai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SupremeAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(SupremeAiApplication.class, args);
        System.out.println("\n============================================");
        System.out.println("  SupremeAI is LIVE at http://localhost:8080");
        System.out.println("============================================\n");
        System.err.println("Application Started........!");
    }
}
