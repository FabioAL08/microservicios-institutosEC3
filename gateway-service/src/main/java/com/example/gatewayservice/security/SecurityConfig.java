package com.example.gatewayservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeExchange(exchange -> exchange
                        // GET → USER o ADMIN
                        .pathMatchers("/instituto/alumnos").hasAnyRole("USER", "ADMIN")

                        // POST, PUT, DELETE → SOLO ADMIN
                        .pathMatchers("/instituto/alumnos/**").hasRole("ADMIN")

                        .anyExchange().authenticated()
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    @Bean
    public Converter<Jwt, reactor.core.publisher.Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        return jwt -> {
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

            // Validamos que exista realm_access y tenga roles para evitar el Error 500
            if (realmAccess == null || !realmAccess.containsKey("roles")) {
                return reactor.core.publisher.Mono.just(new JwtAuthenticationToken(jwt, List.of()));
            }

            List<String> roles = (List<String>) realmAccess.get("roles");

            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            return reactor.core.publisher.Mono.just(
                    new JwtAuthenticationToken(jwt, authorities)
            );
        };
    }
}
