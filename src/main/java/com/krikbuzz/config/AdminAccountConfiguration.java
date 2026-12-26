package com.krikbuzz.config;

import com.krikbuzz.service.AdminAccountBootstrap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminAccountConfiguration {

    @Bean
    ApplicationRunner provisionAdminAccount(
            AdminAccountBootstrap adminAccountBootstrap,
            @Value("${krikbuzz.admin.name:Administrator}") String name,
            @Value("${krikbuzz.admin.email:}") String email,
            @Value("${krikbuzz.admin.password:}") String password) {
        return arguments -> {
            if (email.isBlank() && password.isBlank()) {
                return;
            }
            if (email.isBlank() || password.isBlank()) {
                throw new IllegalStateException(
                        "Set both ADMIN_EMAIL and ADMIN_PASSWORD to provision an admin account.");
            }
            adminAccountBootstrap.provision(name, email, password);
        };
    }
}
