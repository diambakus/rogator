package com.orakuma.rogator.employee;

import com.orakuma.rogator.config.security.KeycloakProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtEmployeeDirectoryTest {

  private final JwtEmployeeDirectory directory =
      new JwtEmployeeDirectory(new KeycloakProperties("niasse", null));

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  private void login(String sub, Map<String, Object> claims) {
    Jwt.Builder jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject(sub)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60));
    claims.forEach(jwt::claim);
    SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt.build()));
  }

  @Test
  void readsNumericAndStringUnitIds() {
    login("emp-1", Map.of("units", List.of(7, "12", 13L)));
    assertThat(directory.unitsOf("emp-1")).containsExactlyInAnyOrder(7L, 12L, 13L);
  }

  @Test
  void ignoresMalformedIds() {
    login("emp-1", Map.of("units", List.of("7", "x", "-3", "", "99999999999999999999")));
    assertThat(directory.unitsOf("emp-1")).containsExactly(7L);
  }

  @Test
  void noClaimMeansNoUnits() {
    login("citizen-1", Map.of());
    assertThat(directory.unitsOf("citizen-1")).isEmpty();
  }

  @Test
  void aScalarClaimIsNotAList() {
    login("emp-1", Map.of("units", "7"));
    assertThat(directory.unitsOf("emp-1")).isEmpty();
  }

  @Test
  void theTokenOnlySpeaksForItsOwnSubject() {
    login("emp-1", Map.of("units", List.of(7)));
    assertThat(directory.unitsOf("emp-2")).isEmpty();
    assertThat(directory.unitsOf(null)).isEmpty();
  }

  @Test
  void nonJwtAuthenticationHasNoUnits() {
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("emp-1", "n/a"));
    assertThat(directory.unitsOf("emp-1")).isEmpty();
  }

  @Test
  void claimNameIsConfigurable() {
    JwtEmployeeDirectory custom = new JwtEmployeeDirectory(new KeycloakProperties("niasse", "unit_ids"));
    login("emp-1", Map.of("unit_ids", List.of(5), "units", List.of(7)));
    assertThat(custom.unitsOf("emp-1")).containsExactly(5L);
  }
}
