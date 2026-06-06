package com.socialdashboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ENTRY POINT: SocialDashboardApplication
 *
 * @SpringBootApplication è una meta-annotazione che combina:
 * - @Configuration: questa classe è una sorgente di bean Spring
 * - @EnableAutoConfiguration: Spring Boot configura automaticamente
 *   i componenti in base alle dipendenze nel classpath
 *   (es. trova PostgreSQL → configura DataSource)
 * - @ComponentScan: scansiona il package corrente e i sotto-package
 *   per trovare @Controller, @Service, @Repository, @Component
 *
 * All'avvio:
 * 1. Spring Boot legge application.properties
 * 2. Configura il DataSource PostgreSQL
 * 3. Hibernate crea/aggiorna le tabelle (ddl-auto=update)
 * 4. Spring Security configura i filtri
 * 5. Il server Tomcat embedded parte sulla porta 8080
 */
@SpringBootApplication
public class SocialDashboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(SocialDashboardApplication.class, args);
    }
}
