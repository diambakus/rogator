package com.orakuma.rogator.config.security;

import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param issuers exact {@code iss} values whose access tokens are accepted, e.g. {@code
 *     https://keycloak.orakuma.de/realms/kumpo}. Each issuer's signing keys are discovered lazily
 *     from its OpenID configuration on the first token it sends. At least one is required.
 */
@ConfigurationProperties(prefix = "app.security.oauth2")
public record OAuth2IssuersProperties(List<String> issuers) {

  public OAuth2IssuersProperties {
    issuers =
        issuers == null
            ? List.of()
            : issuers.stream().filter(StringUtils::isNotBlank).map(String::strip).distinct().toList();
    if (issuers.isEmpty()) {
      throw new IllegalArgumentException(
          "app.security.oauth2.issuers must list at least one trusted token issuer");
    }
  }
}
