package com.orakuma.rogator.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class OAuth2IssuersPropertiesTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner().withUserConfiguration(Props.class);

  @Test
  void bindsAYamlList() {
    runner
        .withPropertyValues(
            "app.security.oauth2.issuers[0]=https://kc/realms/a",
            "app.security.oauth2.issuers[1]=https://kc/realms/b")
        .run(ctx -> assertThat(ctx.getBean(OAuth2IssuersProperties.class).issuers())
            .containsExactly("https://kc/realms/a", "https://kc/realms/b"));
  }

  @Test
  void bindsACommaSeparatedValueLikeTheEnvironmentOverride() {
    runner
        .withPropertyValues("app.security.oauth2.issuers=https://kc/realms/a,https://kc/realms/b")
        .run(ctx -> assertThat(ctx.getBean(OAuth2IssuersProperties.class).issuers())
            .containsExactly("https://kc/realms/a", "https://kc/realms/b"));
  }

  @Test
  void failsStartupWithoutIssuers() {
    runner
        .withPropertyValues("app.security.oauth2.issuers=")
        .run(ctx -> assertThat(ctx).hasFailed());
    runner.run(ctx -> assertThat(ctx).hasFailed());
  }

  @Test
  void dropsBlankAndDuplicateIssuers() {
    assertThat(new OAuth2IssuersProperties(Arrays.asList(" https://kc/realms/a ", "", null, "https://kc/realms/a"))
            .issuers())
        .containsExactly("https://kc/realms/a");
    assertThatIllegalArgumentException().isThrownBy(() -> new OAuth2IssuersProperties(List.of(" ")));
  }

  @Configuration
  @EnableConfigurationProperties(OAuth2IssuersProperties.class)
  static class Props {}
}
