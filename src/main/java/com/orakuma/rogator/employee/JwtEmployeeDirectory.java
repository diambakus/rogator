package com.orakuma.rogator.employee;

import com.orakuma.rogator.config.security.KeycloakProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Reads unit membership from the caller's access token ({@link KeycloakProperties#unitsClaim()}).
 * Keycloak signs the token, so the client cannot change it; stoa keeps the underlying user
 * attribute in sync with its user profiles.
 *
 * <p>The token only speaks for its own subject: asking about anyone else yields no units (deny).
 * Changes become visible when the employee's token is refreshed.
 */
@Component
@RequiredArgsConstructor
public class JwtEmployeeDirectory implements EmployeeDirectory {

  private static final Pattern UNIT_ID = Pattern.compile("\\d{1,18}");

  private final KeycloakProperties keycloakProperties;

  @Override
  public Set<Long> unitsOf(String employeeId) {
    if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt)
        || employeeId == null
        || !employeeId.equals(jwt.getName())) {
      return Set.of();
    }
    // Keycloak emits numbers for "long" mappers and strings for "String" ones: accept both.
    if (!(jwt.getToken().getClaims().get(keycloakProperties.unitsClaim()) instanceof Collection<?> ids)) {
      return Set.of();
    }
    return ids.stream()
        .map(String::valueOf)
        .filter(id -> UNIT_ID.matcher(id).matches())
        .map(Long::valueOf)
        .collect(Collectors.toUnmodifiableSet());
  }
}
