package com.orakuma.rogator.config.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.SupplierJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Accepts bearer tokens from several trusted issuers (e.g. one Keycloak realm per audience). The
 * token's {@code iss} picks the issuer; tokens from any other issuer are rejected with 401. Every
 * issuer shares the same Keycloak role mapping, so authorities look the same whichever realm
 * signed the token.
 */
@Configuration
@EnableWebSecurity
@Profile("!noauth")
public class SecurityConfig {

    @Bean
    public JwtIssuerAuthenticationManagerResolver jwtIssuerAuthenticationManagerResolver(
            OAuth2IssuersProperties oauth2, KeycloakProperties keycloak) {
        return trustedIssuersResolver(
                Set.copyOf(oauth2.issuers()),
                keycloakJwtConverter(keycloak),
                // Discover each issuer's JWKS on first use: startup does not depend on Keycloak
                // being up, and a failed discovery is retried on the next request.
                issuer -> new SupplierJwtDecoder(() -> JwtDecoders.fromIssuerLocation(issuer)));
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http, JwtIssuerAuthenticationManagerResolver issuerResolver) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                // Takes precedence over (and must not be combined with) oauth2.jwt(...).
                .oauth2ResourceServer(oauth2 -> oauth2.authenticationManagerResolver(issuerResolver));
        return http.build();
    }

    static JwtAuthenticationConverter keycloakJwtConverter(KeycloakProperties keycloak) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRolesConverter(keycloak.clientId()));
        return converter;
    }

    /**
     * Like {@link JwtIssuerAuthenticationManagerResolver#fromTrustedIssuers}, but every issuer's
     * provider uses {@code converter} instead of the default (scopes-only) one.
     */
    static JwtIssuerAuthenticationManagerResolver trustedIssuersResolver(
            Set<String> trustedIssuers,
            Converter<Jwt, ? extends AbstractAuthenticationToken> converter,
            Function<String, JwtDecoder> decoderFactory) {
        Map<String, AuthenticationManager> managers = new ConcurrentHashMap<>();
        return new JwtIssuerAuthenticationManagerResolver(issuer -> {
            if (issuer == null || !trustedIssuers.contains(issuer)) {
                return null; // the resolver turns this into InvalidBearerTokenException -> 401
            }
            return managers.computeIfAbsent(issuer, trusted -> {
                JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoderFactory.apply(trusted));
                provider.setJwtAuthenticationConverter(converter);
                return provider::authenticate;
            });
        });
    }
}
