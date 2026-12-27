package com.campus.placement.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Normalizes cloud-provided DATABASE_URL (e.g. Render postgres:// or mysql:// URLs)
 * into Spring Boot's spring.datasource.* properties before DataSource initialization.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String dbUrl = environment.getProperty("DATABASE_URL");
        if (dbUrl == null || dbUrl.isBlank()) {
            return;
        }
        if (dbUrl.startsWith("jdbc:")) {
            Map<String, Object> props = Map.of("spring.datasource.url", dbUrl);
            environment.getPropertySources().addFirst(new MapPropertySource("databaseUrlProps", props));
            return;
        }

        try {
            if (dbUrl.startsWith("postgres://") || dbUrl.startsWith("postgresql://")) {
                URI uri = URI.create(dbUrl);
                String[] userInfo = uri.getUserInfo() != null ? uri.getUserInfo().split(":", 2) : new String[0];
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String jdbc = "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath();
                if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
                    jdbc += "?" + uri.getQuery();
                }
                Map<String, Object> props = new HashMap<>();
                props.put("spring.datasource.url", jdbc);
                if (userInfo.length >= 1) props.put("spring.datasource.username", userInfo[0]);
                if (userInfo.length == 2) props.put("spring.datasource.password", userInfo[1]);
                environment.getPropertySources().addFirst(new MapPropertySource("databaseUrlProps", props));
            } else if (dbUrl.startsWith("mysql://")) {
                URI uri = URI.create(dbUrl);
                String[] userInfo = uri.getUserInfo() != null ? uri.getUserInfo().split(":", 2) : new String[0];
                int port = uri.getPort() > 0 ? uri.getPort() : 3306;
                String jdbc = "jdbc:mysql://" + uri.getHost() + ":" + port + uri.getPath();
                Map<String, Object> props = new HashMap<>();
                props.put("spring.datasource.url", jdbc);
                if (userInfo.length >= 1) props.put("spring.datasource.username", userInfo[0]);
                if (userInfo.length == 2) props.put("spring.datasource.password", userInfo[1]);
                environment.getPropertySources().addFirst(new MapPropertySource("databaseUrlProps", props));
            }
        } catch (Exception ignored) {
            // Fall back to default H2 datasource if DATABASE_URL cannot be parsed
        }
    }
}
