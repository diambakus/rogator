package com.orakuma.rogator.employee;

import java.util.Set;

/**
 * Where an employee works. stoa owns unit membership and copies it into a Keycloak user
 * attribute, which reaches rogator as an access-token claim (see {@link JwtEmployeeDirectory}).
 */
public interface EmployeeDirectory {
  /** Units the employee belongs to; empty when unknown. */
  Set<Long> unitsOf(String employeeId);
}
