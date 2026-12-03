package com.campusresearchx.crx.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.openapi.server-url:http://localhost:8080}")
    private String serverUrl;

    @Bean
    public OpenAPI campusResearchXOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CampusResearchX API")
                        .version("1.0.0")
                        .description("REST API for the CampusResearchX university research, innovation and grant "
                                + "management platform. It covers authentication, researchers, projects, grants, "
                                + "funding, milestones, publications, patents, documents, notifications, audit "
                                + "trails, analytics and CSV reporting exports.")
                        .contact(new Contact().name("CampusResearchX API Team")
                                .email("api@campusresearchx.edu")
                                .url("https://campusresearchx.edu"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .servers(List.of(new Server().url(serverUrl).description("Configured API server")))
                .tags(List.of(
                        new Tag().name("Authentication").description("Login, token refresh and current-user endpoints"),
                        new Tag().name("Users").description("User administration and self-service profile management"),
                        new Tag().name("Projects").description("Research project lifecycle and reporting"),
                        new Tag().name("Grant Applications").description("Grant application submission, evaluation and reporting"),
                        new Tag().name("Funding").description("Budget utilization, disbursements and expense reporting"),
                        new Tag().name("Audit").description("Security and business audit trail")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().name("bearerAuth").type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
