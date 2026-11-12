package com.loanapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the LoanApplication service: Tomcat on port 8082, the MySQL connection and every bean.
 * Named LoanAppApplication (not LoanApplication) so it is never confused with the
 * LoanApplication entity that comes in step 2.
 */
@SpringBootApplication
public class LoanAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanAppApplication.class, args);
    }
}
