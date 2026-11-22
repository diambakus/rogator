package com.orakuma.rogator.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRolesConverterTest {

  private final Jwt jwt =
      Jwt.withTokenValue("token")
          .header("alg", "none")
          .subject("emp-1")
          .issuedAt(Instant.now())
          .claim("scope", "openid profile")
          .claim("realm_access", Map.of("roles", List.of("employee", "offline_access")))
          .claim(
              "resource_access",
              Map.of(
                  "niasse", Map.of("roles", List.of("EMPLOYEE")),
                  "account", Map.of("roles", List.of("manage-account"))))
          .build();

  @Test
  void mapsScopesRealmRolesAndTheConfiguredClientsRoles() {
    assertThat(names(new KeycloakRolesConverter("niasse").convert(jwt)))
        .containsExactlyInAnyOrder(
            "SCOPE_openid", "SCOPE_profile",
            "ROLE_employee", "ROLE_offline_access",
            "ROLE_EMPLOYEE");
  }

  @Test
  void ignoresClientRolesWithoutAClientId() {
    assertThat(names(new KeycloakRolesConverter(null).convert(jwt))).doesNotContain("ROLE_EMPLOYEE");
  }

  private static List<String> names(java.util.Collection<GrantedAuthority> authorities) {
    return authorities.stream().map(GrantedAuthority::getAuthority).toList();
  }
}
