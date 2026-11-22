package com.orakuma.rogator.employee;

import com.orakuma.rogator.file_upload.FileAccessProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentEmployeeTest {

  private final EmployeeDirectory directory = id -> "emp-1".equals(id) ? Set.of(7L) : Set.of();

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  private CurrentEmployee currentEmployee(String... profiles) {
    MockEnvironment env = new MockEnvironment();
    env.setActiveProfiles(profiles);
    return new CurrentEmployee(env, directory, new FileAccessProperties(null, "ROLE_EMPLOYEE"));
  }

  private void login(String sub, String... authorities) {
    TestingAuthenticationToken auth = new TestingAuthenticationToken(sub, "n/a", authorities);
    auth.setAuthenticated(true);
    SecurityContextHolder.getContext().setAuthentication(auth);
  }

  @Test
  void usesTheTokenSubject() {
    login("emp-1");
    assertThat(currentEmployee().id(null)).isEqualTo("emp-1");
    assertThat(currentEmployee().id("emp-1")).isEqualTo("emp-1");
  }

  @Test
  void refusesSomeoneElsesId() {
    login("emp-1");
    assertThatThrownBy(() -> currentEmployee().id("emp-2")).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void acceptsTheSentIdOnlyWithoutSecurity() {
    assertThat(currentEmployee("noauth").id("emp-2")).isEqualTo("emp-2");
    assertThatThrownBy(() -> currentEmployee().id("emp-2")).isInstanceOf(ResponseStatusException.class);
  }

  @Test
  void checksUnitMembership() {
    login("emp-1", "ROLE_EMPLOYEE");
    assertThatCode(() -> currentEmployee().requireUnit("emp-1", 7L)).doesNotThrowAnyException();
    assertThatThrownBy(() -> currentEmployee().requireUnit("emp-1", 8L))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void unitMembershipWithoutTheEmployeeRoleIsDenied() {
    login("emp-1");
    assertThatThrownBy(() -> currentEmployee().requireUnit("emp-1", 7L))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void noauthSkipsTheUnitCheck() {
    assertThatCode(() -> currentEmployee("noauth").requireUnit("emp-2", 8L))
        .doesNotThrowAnyException();
  }
}
