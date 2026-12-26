package com.orakuma.rogator.application;

import com.orakuma.rogator.utils.RepositoriesHandler;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RequestorBoardTest {

  private static final String REQUESTOR_ID = "requestor-1";

  private final ApplicationRepository repository = mock(ApplicationRepository.class);

  private ApplicationServiceImpl serviceWithLatestPaidApplicationsLimit(int limit) {
    return new ApplicationServiceImpl(
        repository,
        Mappers.getMapper(ApplicationMapper.class),
        mock(RepositoriesHandler.class),
        new RequestorBoardProperties(limit),
        mock(ApplicationEventPublisher.class));
  }

  private static ApplicationEntity applicationWithStatus(ApplicationStatus status) {
    ApplicationEntity application = new ApplicationEntity();
    application.setStatus(status);
    application.setCreated(LocalDateTime.now());
    return application;
  }

  @Test
  void showsOtherStatusesAndOnlyTheLatestPaidApplications() {
    when(repository.findByRequestorIdAndStatus(eq(REQUESTOR_ID), anyList()))
        .thenReturn(List.of(applicationWithStatus(ApplicationStatus.CREATED)));
    when(repository.findLatestByRequestorIdAndStatus(
            REQUESTOR_ID, ApplicationStatus.PAID, Limit.of(3)))
        .thenReturn(
            List.of(
                applicationWithStatus(ApplicationStatus.PAID),
                applicationWithStatus(ApplicationStatus.PAID),
                applicationWithStatus(ApplicationStatus.PAID)));

    List<ApplicationDto> requestorBoard =
        serviceWithLatestPaidApplicationsLimit(3).getApplicationsForRequestorTrack(REQUESTOR_ID);

    assertThat(requestorBoard).extracting(ApplicationDto::status)
        .containsExactly("CREATED", "PAID", "PAID", "PAID");
  }

  @Test
  void neverLoadsPaidApplicationsWithoutTheLimit() {
    serviceWithLatestPaidApplicationsLimit(5).getApplicationsForRequestorTrack(REQUESTOR_ID);

    verify(repository)
        .findByRequestorIdAndStatus(
            REQUESTOR_ID,
            List.of(
                ApplicationStatus.CREATED,
                ApplicationStatus.PROCESSING,
                ApplicationStatus.ONGOING,
                ApplicationStatus.PAYMENT_FAILED,
                ApplicationStatus.APPROVED));
    verify(repository)
        .findLatestByRequestorIdAndStatus(REQUESTOR_ID, ApplicationStatus.PAID, Limit.of(5));
  }

  @Test
  void rejectsLimitBelowOne() {
    assertThatThrownBy(() -> new RequestorBoardProperties(0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
