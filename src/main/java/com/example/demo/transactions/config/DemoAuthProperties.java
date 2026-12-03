package com.example.demo.transactions.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties(prefix = "demo.auth")
public record DemoAuthProperties(@NotEmpty List<@Valid Token> tokens) {

    public DemoAuthProperties {
        tokens = List.copyOf(tokens);
    }

    public record Token(
            @NotBlank String value,
            @NotBlank String userId,
            List<String> authorities) {

        public Token {
            authorities = authorities == null ? List.of() : List.copyOf(authorities);
        }
    }
}
