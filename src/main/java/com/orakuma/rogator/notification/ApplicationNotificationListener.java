package com.orakuma.rogator.notification;

import com.orakuma.rogator.application.ApplicationFinishedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ApplicationNotificationListener {
  private final RequestNotification requestNotification;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleApplicationFinished(ApplicationFinishedEvent event) {
    requestNotification.notifyCompletion(
        event.serviceTitle(), event.trackingCode(), event.requestorEmail());
  }
}
