package com.orakuma.rogator.config.security;

import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param clientId Keycloak client whose roles ({@code resource_access.<clientId>.roles}) become
 *     authorities, next to the realm roles. Blank maps realm roles only.
 * @param unitsClaim access-token claim holding the caller's unit ids (e.g. {@code "units": [7,
 *     12]}), set by a Keycloak user-attribute mapper. Defaults to {@code units}.
 */
@ConfigurationProperties(prefix = "app.security.keycloak")
public record KeycloakProperties(String clientId, String unitsClaim) {

  public KeycloakProperties {
    if (StringUtils.isBlank(unitsClaim)) {
      unitsClaim = "units";
    }
  }
}
