package com.orakuma.rogator.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.requestor-board")
public record RequestorBoardProperties(@DefaultValue("3") int latestPaidApplicationsLimit) {

  public RequestorBoardProperties {
    if (latestPaidApplicationsLimit < 1) {
      throw new IllegalArgumentException(
          "app.requestor-board.latest-paid-applications-limit must be at least 1, was "
              + latestPaidApplicationsLimit);
    }
  }
}
