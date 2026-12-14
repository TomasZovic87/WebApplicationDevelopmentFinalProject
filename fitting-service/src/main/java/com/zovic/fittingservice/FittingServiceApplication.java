package com.zovic.fittingservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Club Locker Fitting Service (port 8081).
 * Stores club fitting sessions in its own H2 database and does the fitting maths:
 * smash factor, recommended shaft flex, launch/spin verdicts, a 0-100 fit score and advice.
 */
@SpringBootApplication
public class FittingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FittingServiceApplication.class, args);
    }
}
