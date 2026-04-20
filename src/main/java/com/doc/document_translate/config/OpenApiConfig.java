package com.doc.document_translate.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("DocTranslator API")
                        .version("1.0")
                        .description("API REST para traducción de documentos PDF mediante Groq AI (Llama 3)")
                        .contact(new Contact()
                                .name("DocTranslator")
                        )
                );
    }
}
