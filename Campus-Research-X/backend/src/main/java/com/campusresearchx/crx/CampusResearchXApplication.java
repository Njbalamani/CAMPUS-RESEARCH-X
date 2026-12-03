package com.campusresearchx.crx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableCaching
@EnableScheduling
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "com.campusresearchx.crx")
public class CampusResearchXApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusResearchXApplication.class, args);
    }
}
