package com.orakuma.rogator.config.security;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TrustedIssuersResolverTest {

  private static final String CITIZENS = "https://keycloak.example/realms/kumpo";
  private static final String EMPLOYEES = "https://keycloak.example/realms/kumpo-niasse";
  private static final String FOREIGN = "https://evil.example/realms/kumpo";

  /** Decoders created per issuer; each "verifies" by echoing the token's issuer and roles. */
  private final Map<String, AtomicInteger> decodersCreated = new ConcurrentHashMap<>();

  private final JwtIssuerAuthenticationManagerResolver resolver =
      SecurityConfig.trustedIssuersResolver(
          Set.of(CITIZENS, EMPLOYEES),
          SecurityConfig.keycloakJwtConverter(new KeycloakProperties("niasse", null)),
          this::fakeDecoder);

  @Test
  void authenticatesTokensOfEveryTrustedIssuerWithKeycloakRoles() {
    Authentication citizen = authenticate(token(CITIZENS, "citizen-1"));
    Authentication employee = authenticate(token(EMPLOYEES, "emp-1"));

    assertThat(citizen).isInstanceOf(JwtAuthenticationToken.class);
    assertThat(citizen.getName()).isEqualTo("citizen-1");
    assertThat(((JwtAuthenticationToken) employee).getToken().getIssuer()).hasToString(EMPLOYEES);
    assertThat(employee.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .contains("ROLE_EMPLOYEE", "ROLE_user");
  }

  @Test
  void rejectsTokensFromAnUntrustedIssuerWithoutContactingIt() {
    assertThatThrownBy(() -> authenticate(token(FOREIGN, "emp-1")))
        .isInstanceOf(InvalidBearerTokenException.class);
    assertThat(decodersCreated).doesNotContainKey(FOREIGN);
  }

  @Test
  void rejectsTokensWithoutIssuer() {
    String noIssuer = new PlainJWT(new JWTClaimsSet.Builder().subject("emp-1").build()).serialize();

    assertThatThrownBy(() -> authenticate(noIssuer)).isInstanceOf(InvalidBearerTokenException.class);
  }

  @Test
  void rejectsMalformedTokens() {
    assertThatThrownBy(() -> authenticate("not-a-jwt")).isInstanceOf(InvalidBearerTokenException.class);
  }

  @Test
  void reusesOneDecoderPerIssuer() {
    authenticate(token(EMPLOYEES, "emp-1"));
    authenticate(token(EMPLOYEES, "emp-2"));
    authenticate(token(CITIZENS, "citizen-1"));

    assertThat(decodersCreated.get(EMPLOYEES)).hasValue(1);
    assertThat(decodersCreated.get(CITIZENS)).hasValue(1);
  }

  private Authentication authenticate(String token) {
    AuthenticationManager manager = resolver.resolve(new MockHttpServletRequest());
    return manager.authenticate(new BearerTokenAuthenticationToken(token));
  }

  private static String token(String issuer, String subject) {
    return new PlainJWT(new JWTClaimsSet.Builder().issuer(issuer).subject(subject).build()).serialize();
  }

  private JwtDecoder fakeDecoder(String issuer) {
    decodersCreated.computeIfAbsent(issuer, i -> new AtomicInteger()).incrementAndGet();
    return token -> {
      try {
        JWTClaimsSet claims = PlainJWT.parse(token).getJWTClaimsSet();
        assertThat(claims.getIssuer()).as("decoder used for its own issuer only").isEqualTo(issuer);
        return Jwt.withTokenValue(token)
            .header("alg", "none")
            .issuer(issuer)
            .subject(claims.getSubject())
            .issuedAt(Instant.now())
            .claim("realm_access", Map.of("roles", List.of("user")))
            .claim("resource_access", Map.of("niasse", Map.of("roles", List.of("EMPLOYEE"))))
            .build();
      } catch (java.text.ParseException e) {
        throw new IllegalStateException(e);
      }
    };
  }
}
