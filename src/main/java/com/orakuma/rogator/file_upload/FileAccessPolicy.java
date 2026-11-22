package com.orakuma.rogator.file_upload;

import com.orakuma.rogator.application.ApplicationEntity;
import com.orakuma.rogator.employee.EmployeeDirectory;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Ownership rules for application files. The caller is identified by the JWT subject
 * ({@link Authentication#getName()}), compared with {@link ApplicationEntity#getRequestorId()} and
 * {@link ApplicationEntity#getAssigneeId()}.
 *
 * <ul>
 *   <li>read: requestor, assignee, staff, or an employee of the unit the application was sent to
 *   <li>upload: requestor or staff
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class FileAccessPolicy {

  private final Environment environment;
  private final FileAccessProperties properties;
  private final EmployeeDirectory employeeDirectory;

  public boolean canRead(ApplicationEntity application) {
    return bypass()
        || isStaff()
        || isSubject(application.getRequestorId())
        || isSubject(application.getAssigneeId())
        || isEmployeeOfUnit(application.getRequestedToUnitId());
  }

  public boolean canUpload(ApplicationEntity application) {
    return bypass() || isStaff() || isSubject(application.getRequestorId());
  }

  /** The "noauth" profile disables security entirely (local development only). */
  private boolean bypass() {
    return environment.acceptsProfiles(Profiles.of("noauth"));
  }

  private boolean isStaff() {
    return hasAuthority(properties.staffAuthority());
  }

  /** Unit ids come from the access token (see JwtEmployeeDirectory). */
  private boolean isEmployeeOfUnit(Long unitId) {
    Authentication auth = current();
    return unitId != null
        && hasAuthority(properties.employeeAuthority())
        && employeeDirectory.unitsOf(auth.getName()).contains(unitId);
  }

  private boolean hasAuthority(String authority) {
    Authentication auth = current();
    return auth != null
        && StringUtils.isNotBlank(authority)
        && auth.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority()));
  }

  private boolean isSubject(String ownerId) {
    Authentication auth = current();
    return auth != null && StringUtils.isNotBlank(ownerId) && ownerId.equals(auth.getName());
  }

  private static Authentication current() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
      return null;
    }
    return auth;
  }
}
