package com.bugtracker.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bugTrackerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bug Tracking System API")
                        .description("""
                                Enterprise Bug Tracking System REST API.
                                
                                **Features:**
                                - Full bug lifecycle management (OPEN → IN_PROGRESS → RESOLVED → CLOSED)
                                - Jira ticket auto-creation on bug report
                                - Developer assignment with email & Google Chat notifications
                                - Advanced search with pagination
                                - Audit trail for every action
                                - AI-powered fix suggestions
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Bug Tracker Team")
                                .email("support@example.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local development"),
                        new Server().url("https://bugs.example.com").description("Production")))
                .tags(List.of(
                        new Tag().name("Bugs").description("Bug lifecycle management"),
                        new Tag().name("Developers").description("Developer profile management"),
                        new Tag().name("Audit").description("Immutable audit trail"),
                        new Tag().name("Health").description("System health and metrics")));
    }
}
