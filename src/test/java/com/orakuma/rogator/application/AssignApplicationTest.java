package com.orakuma.rogator.application;

import com.orakuma.rogator.application.exceptions.ApplicationStateConflictException;
import com.orakuma.rogator.utils.RepositoriesHandler;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AssignApplicationTest {

  private static final String PUBLIC_ID = "app_1";
  private static final Consumer<Long> ANY_UNIT = unitId -> {};

  private final ApplicationRepository repository = mock(ApplicationRepository.class);
  private final RepositoriesHandler repositoriesHandler = mock(RepositoriesHandler.class);
  private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
  private final ApplicationServiceImpl service =
      new ApplicationServiceImpl(
          repository,
          Mappers.getMapper(ApplicationMapper.class),
          repositoriesHandler,
          new RequestorBoardProperties(3),
          eventPublisher);

  @Test
  void assignsPaidApplication() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PAID, null)));
    when(repository.assignIfUnassigned(
            PUBLIC_ID, "emp-1", ApplicationStatus.PAID, ApplicationStatus.PROCESSING))
        .thenReturn(1);

    ApplicationDto result = service.assign(PUBLIC_ID, "emp-1", ANY_UNIT);

    assertThat(result.status()).isEqualTo("PROCESSING");
    assertThat(result.assigneeId()).isEqualTo("emp-1");
  }

  @Test
  void rejectsWhenSomeoneElseWinsTheRace() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PAID, null)))
        .thenReturn(Optional.of(application(ApplicationStatus.PROCESSING, "emp-2")));
    when(repository.assignIfUnassigned(
            PUBLIC_ID, "emp-1", ApplicationStatus.PAID, ApplicationStatus.PROCESSING))
        .thenReturn(0);

    assertThatThrownBy(() -> service.assign(PUBLIC_ID, "emp-1", ANY_UNIT))
        .isInstanceOf(ApplicationStateConflictException.class);
  }

  @Test
  void doesNotAssignCreatedApplication() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.CREATED, null)));

    assertThatThrownBy(() -> service.assign(PUBLIC_ID, "emp-1", ANY_UNIT))
        .isInstanceOf(ApplicationStateConflictException.class);
    verify(repository, never()).assignIfUnassigned(anyString(), anyString(), any(), any());
  }

  @Test
  void assignIsIdempotentForTheSameEmployee() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PROCESSING, "emp-1")));

    assertThat(service.assign(PUBLIC_ID, "emp-1", ANY_UNIT).assigneeId()).isEqualTo("emp-1");
    verify(repository, never()).assignIfUnassigned(anyString(), anyString(), any(), any());
  }

  @Test
  void assignRespectsUnitCheck() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PAID, null)));

    assertThatThrownBy(
            () ->
                service.assign(
                    PUBLIC_ID,
                    "emp-1",
                    unitId -> {
                      throw new AccessDeniedException("other unit");
                    }))
        .isInstanceOf(AccessDeniedException.class);
    verify(repository, never()).assignIfUnassigned(anyString(), anyString(), any(), any());
  }

  @Test
  void unassignsBackToPaid() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PROCESSING, "emp-1")));
    when(repository.unassignIfAssignedTo(
            PUBLIC_ID, "emp-1", ApplicationStatus.PROCESSING, ApplicationStatus.PAID))
        .thenReturn(1);

    ApplicationDto result = service.unassign(PUBLIC_ID, "emp-1");

    assertThat(result.status()).isEqualTo("PAID");
    assertThat(result.assigneeId()).isNull();
  }

  @Test
  void rejectsUnassigningSomeoneElsesApplication() {
    when(repository.findByPublicId(PUBLIC_ID))
        .thenReturn(Optional.of(application(ApplicationStatus.PROCESSING, "emp-2")));
    when(repository.unassignIfAssignedTo(
            PUBLIC_ID, "emp-1", ApplicationStatus.PROCESSING, ApplicationStatus.PAID))
        .thenReturn(0);

    assertThatThrownBy(() -> service.unassign(PUBLIC_ID, "emp-1"))
        .isInstanceOf(ApplicationStateConflictException.class);
  }

  @Test
  void finishesOwnApplication() {
    when(repository.finishIfAssignedTo(
            1L, "emp-1", ApplicationStatus.PROCESSING, ApplicationStatus.DONE))
        .thenReturn(1);
    when(repositoriesHandler.getApplicationEntityById(1L))
        .thenReturn(application(ApplicationStatus.DONE, "emp-1"));

    assertThat(service.finishByEmployee(1L, "emp-1").status()).isEqualTo("DONE");
    verify(eventPublisher).publishEvent(any(ApplicationFinishedEvent.class));
  }

  @Test
  void rejectsFinishingSomeoneElsesApplication() {
    when(repository.finishIfAssignedTo(
            1L, "emp-1", ApplicationStatus.PROCESSING, ApplicationStatus.DONE))
        .thenReturn(0);
    when(repositoriesHandler.getApplicationEntityById(1L))
        .thenReturn(application(ApplicationStatus.PROCESSING, "emp-2"));

    assertThatThrownBy(() -> service.finishByEmployee(1L, "emp-1"))
        .isInstanceOf(ApplicationStateConflictException.class);
    verifyNoInteractions(eventPublisher);
  }

  private static ApplicationEntity application(ApplicationStatus status, String assigneeId) {
    ApplicationEntity entity = new ApplicationEntity();
    entity.setId(1L);
    entity.setPublicId(PUBLIC_ID);
    entity.setStatus(status);
    entity.setAssigneeId(assigneeId);
    entity.setCreated(LocalDateTime.now());
    return entity;
  }
}
