package com.orakuma.rogator.application.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The application is not in the state the action needs, e.g. someone else already took it. */
@ResponseStatus(HttpStatus.CONFLICT)
public class ApplicationStateConflictException extends RuntimeException {
  public ApplicationStateConflictException(String message) {
    super(message);
  }
}
