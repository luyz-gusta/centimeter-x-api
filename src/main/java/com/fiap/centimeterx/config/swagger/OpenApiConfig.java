package com.fiap.centimeterx.config.swagger;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentação viva da API REST (springdoc-openapi / Swagger UI em /api/v1/docs).
 * Define o esquema de segurança Bearer JWT usado por todas as rotas protegidas.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI()
                .info(new Info()
                        .title("Centimeter-X API")
                        .version("0.0.1")
                        .description("""
                                Correção de posicionamento GNSS de precisão centimétrica para equipamentos
                                de campo. Plataforma SOA da Global Solution FIAP 2026.1 (tema Space Connect),
                                que combina produtos GNSS de estações IGS reais com dados de clima espacial
                                da NASA e expõe a mesma regra de negócio via REST e SOAP. ODS 2 (Fome Zero e
                                Agricultura Sustentável) e ODS 4 (Cidades e Comunidades Sustentáveis).""")
                        .contact(new Contact().name("Equipe Centimeter-X").email("equipe@fiap.com.br"))
                        .license(new License().name("Uso acadêmico")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
