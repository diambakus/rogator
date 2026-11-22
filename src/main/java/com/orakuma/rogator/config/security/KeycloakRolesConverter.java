package com.orakuma.rogator.config.security;

import org.apache.commons.lang3.StringUtils;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps the default {@code SCOPE_*} authorities and adds Keycloak roles as {@code ROLE_<role>}:
 * realm roles ({@code realm_access.roles}) and the roles of one client ({@code
 * resource_access.<clientId>.roles}). Role names keep their case, e.g. {@code ROLE_EMPLOYEE}.
 */
public class KeycloakRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

  private final JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
  private final String clientId;

  public KeycloakRolesConverter(String clientId) {
    this.clientId = clientId;
  }

  @Override
  public Collection<GrantedAuthority> convert(Jwt jwt) {
    Set<GrantedAuthority> authorities = new LinkedHashSet<>(scopes.convert(jwt));
    addRoles(authorities, jwt.getClaimAsMap("realm_access"));
    Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
    if (resourceAccess != null && StringUtils.isNotBlank(clientId)
        && resourceAccess.get(clientId) instanceof Map<?, ?> client) {
      addRoles(authorities, client);
    }
    return authorities;
  }

  private static void addRoles(Set<GrantedAuthority> authorities, Map<?, ?> access) {
    if (access != null && access.get("roles") instanceof List<?> roles) {
      roles.stream()
          .filter(String.class::isInstance)
          .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
          .forEach(authorities::add);
    }
  }
}
