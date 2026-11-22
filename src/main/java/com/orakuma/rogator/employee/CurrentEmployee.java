package com.orakuma.rogator.employee;

import com.orakuma.rogator.file_upload.FileAccessProperties;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Who the calling employee is, and whether they may act on a unit.
 *
 * <p>The id is the JWT subject. A client-sent id is only used under the "noauth" profile (local
 * development, no token); otherwise it must match the token or the call is refused.
 *
 * <p>Acting on a unit needs both the employee authority and the unit in the token's units claim.
 * The realm is shared with samay, whose citizens have neither.
 */
@Component
@RequiredArgsConstructor
public class CurrentEmployee {

  private final Environment environment;
  private final EmployeeDirectory directory;
  private final FileAccessProperties accessProperties;

  public String id(String requestedId) {
    Authentication auth = authentication();
    if (auth == null) {
      if (noAuth() && StringUtils.isNotBlank(requestedId)) {
        return requestedId;
      }
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "employeeId is required");
    }
    if (StringUtils.isNotBlank(requestedId) && !requestedId.equals(auth.getName())) {
      throw new AccessDeniedException("employeeId does not match the logged-in user");
    }
    return auth.getName();
  }

  public void requireUnit(String employeeId, Long unitId) {
    if (noAuth()) {
      return;
    }
    if (unitId == null
        || !hasEmployeeAuthority()
        || !directory.unitsOf(employeeId).contains(unitId)) {
      throw new AccessDeniedException("Employee does not belong to unit " + unitId);
    }
  }

  private boolean hasEmployeeAuthority() {
    Authentication auth = authentication();
    String authority = accessProperties.employeeAuthority();
    return auth != null
        && StringUtils.isNotBlank(authority)
        && auth.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority()));
  }

  private boolean noAuth() {
    return environment.acceptsProfiles(Profiles.of("noauth"));
  }

  private static Authentication authentication() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    return auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
        ? null
        : auth;
  }
}
