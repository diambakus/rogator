package com.orakuma.rogator.application;

import com.orakuma.rogator.application.exceptions.ApplicationNotFoundException;
import com.orakuma.rogator.application.exceptions.ApplicationStateConflictException;
import com.orakuma.rogator.utils.RepositoriesHandler;
import com.orakuma.rogator.utils.TrackingCodeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

  /** A paid application waiting for an employee of its unit to take it. */
  static final ApplicationStatus WAITING_STATUS = ApplicationStatus.PAID;

  private static final List<ApplicationStatus> REQUESTOR_BOARD_STATUSES_WITHOUT_PAID =
      List.of(
          ApplicationStatus.CREATED,
          ApplicationStatus.PROCESSING,
          ApplicationStatus.ONGOING,
          ApplicationStatus.PAYMENT_FAILED,
          ApplicationStatus.APPROVED);

  private final ApplicationRepository applicationRepository;
  private final ApplicationMapper applicationMapper;
  private final RepositoriesHandler repositoriesHandler;
  private final RequestorBoardProperties requestorBoardProperties;
  private final ApplicationEventPublisher eventPublisher;

  @Override
  @Transactional
  public ApplicationDto save(ApplicationDto applicationDto) {
    ApplicationEntity applicationEntity = applicationMapper.toEntity(applicationDto);
    applicationEntity.setPublicId(String.format("app_%s", UUID.randomUUID()));
    applicationEntity.setCreated(LocalDateTime.now());
    applicationEntity.setTrackingCode(TrackingCodeUtils.generate(6));
    applicationEntity.setStatus(ApplicationStatus.CREATED);
    applicationEntity = applicationRepository.save(applicationEntity);
    return applicationMapper.toDto(applicationEntity);
  }

  @Override
  @Transactional
  public ApplicationDto update(Long id, Map<String, Object> fieldsAndValuesMap) {
    ApplicationEntity applicationEntity = repositoriesHandler.getApplicationEntityById(id);

    fieldsAndValuesMap.forEach(
        (key, value) -> {
          if (StringUtils.isNotBlank(key) && StringUtils.equals(key, "price")) {
            applicationEntity.setPrice((BigDecimal) value);
          } else if (StringUtils.isNotBlank(key) && StringUtils.equals(key, "status")) {
            applicationEntity.setStatus(ApplicationStatus.valueOf(value.toString()));
          } else if (StringUtils.isNotBlank(key) && StringUtils.equals(key, "requestedToUnitId")) {
            applicationEntity.setRequestedToUnitId((Long) value);
          } else if (StringUtils.isNotBlank(key) && StringUtils.equals(key, "assigneeId")) {
            applicationEntity.setAssigneeId(String.valueOf(value));
          } else if (StringUtils.isNotBlank(key) && StringUtils.equals(key, "serviceId")) {
            applicationEntity.setServiceId((Long) value);
          }
        });
    ApplicationEntity persisted = applicationRepository.save(applicationEntity);
    return applicationMapper.toDto(persisted);
  }

  @Override
  @Transactional
  public ApplicationDto assign(
      String publicId, String employeeId, Consumer<Long> unitAccessCheck) {
    ApplicationEntity application = findEntityByPublicId(publicId);
    unitAccessCheck.accept(application.getRequestedToUnitId());
    if (isProcessedBy(application, employeeId)) {
      return applicationMapper.toDto(application); // retried request: already ours
    }
    if (!isWaiting(application)
        || applicationRepository.assignIfUnassigned(
                publicId, employeeId, WAITING_STATUS, ApplicationStatus.PROCESSING)
            == 0) {
      // Lost the race (or it was never waiting): re-read, the update cleared the context.
      ApplicationEntity current = findEntityByPublicId(publicId);
      if (isProcessedBy(current, employeeId)) {
        return applicationMapper.toDto(current);
      }
      throw new ApplicationStateConflictException(
          String.format(
              "Application %s cannot be assigned: status %s, assignee %s",
              publicId, current.getStatus(), current.getAssigneeId()));
    }
    // The update cleared the persistence context, so this entity is detached: changing it only
    // shapes the response and saves a second select.
    application.setAssigneeId(employeeId);
    application.setStatus(ApplicationStatus.PROCESSING);
    log.info("Application {} assigned to employee {}", publicId, employeeId);
    return applicationMapper.toDto(application);
  }

  @Override
  @Transactional
  public ApplicationDto unassign(String publicId, String employeeId) {
    ApplicationEntity application = findEntityByPublicId(publicId);
    if (isWaiting(application)) {
      return applicationMapper.toDto(application); // retried request: already released
    }
    if (applicationRepository.unassignIfAssignedTo(
            publicId, employeeId, ApplicationStatus.PROCESSING, WAITING_STATUS)
        == 0) {
      ApplicationEntity current = findEntityByPublicId(publicId);
      if (isWaiting(current)) {
        return applicationMapper.toDto(current);
      }
      throw new ApplicationStateConflictException(
          String.format(
              "Application %s cannot be unassigned by %s: status %s, assignee %s",
              publicId, employeeId, current.getStatus(), current.getAssigneeId()));
    }
    application.setAssigneeId(null);
    application.setStatus(WAITING_STATUS);
    log.info("Application {} unassigned by employee {}", publicId, employeeId);
    return applicationMapper.toDto(application);
  }

  private ApplicationEntity findEntityByPublicId(String publicId) {
    return applicationRepository
        .findByPublicId(publicId)
        .orElseThrow(
            () -> new ApplicationNotFoundException("Application not found for ID:" + publicId));
  }

  private static boolean isWaiting(ApplicationEntity application) {
    return application.getStatus() == WAITING_STATUS && application.getAssigneeId() == null;
  }

  private static boolean isProcessedBy(ApplicationEntity application, String employeeId) {
    return application.getStatus() == ApplicationStatus.PROCESSING
        && employeeId.equals(application.getAssigneeId());
  }

  @Override
  @Transactional
  public ApplicationDto finishByEmployee(Long id, String employeeId) {
    int updated =
        applicationRepository.finishIfAssignedTo(
            id, employeeId, ApplicationStatus.PROCESSING, ApplicationStatus.DONE);
    ApplicationEntity application = repositoriesHandler.getApplicationEntityById(id);
    if (updated == 0) {
      throw new ApplicationStateConflictException(
          String.format(
              "Application %d cannot be finished by %s: status %s, assignee %s",
              id, employeeId, application.getStatus(), application.getAssigneeId()));
    }
    log.info("Application {} finished by employee {}", id, employeeId);
    publishFinished(application);
    return applicationMapper.toDto(application);
  }

  private void publishFinished(ApplicationEntity application) {
    eventPublisher.publishEvent(
        new ApplicationFinishedEvent(
            application.getName(), application.getTrackingCode(), application.getEmail()));
  }

  @Override
  public ApplicationDto findById(long id) {
    ApplicationEntity applicationEntity = repositoriesHandler.getApplicationEntityById(id);
    return applicationMapper.toDto(applicationEntity);
  }

  @Override
  public List<ApplicationDto> findAllByEmail(String email) {
    List<ApplicationEntity> applicationEntities = applicationRepository.findByEmail(email);
    return applicationMapper.toDtos(applicationEntities);
  }

  @Override
  public List<ApplicationDto> getAllByEmailAndStatus(String email, String status) {
    List<ApplicationEntity> applicationEntities =
        applicationRepository.findByEmailAndStatus(email, status);
    return applicationMapper.toDtos(applicationEntities);
  }

  @Override
  @Transactional
  public void deleteById(long id) {
    applicationRepository.deleteById(id);
  }

  @Override
  public List<ApplicationDto> getAll() {
    List<ApplicationEntity> applicationEntities =
        StreamSupport.stream(applicationRepository.findAll().spliterator(), false)
            .collect(Collectors.toList());
    return applicationMapper.toDtos(applicationEntities);
  }

  @Override
  public List<ApplicationDto> getAllRelevantApplications(String employeeId, Long unitId) {
    List<ApplicationEntity> applicationEntities =
        applicationRepository.findRelevantApplications(
            employeeId, unitId, ApplicationStatus.PROCESSING, WAITING_STATUS);
    return applicationMapper.toDtos(applicationEntities);
  }

  @Override
  @Transactional(readOnly = true)
  public EmployeeDashboardDto getEmployeeDashboard(
      String employeeId, Long unitId, int finishedLimit) {
    // One query for both active sections, split in memory by assignee.
    Map<Boolean, List<ApplicationDto>> active =
        applicationRepository
            .findRelevantApplications(
                employeeId, unitId, ApplicationStatus.PROCESSING, WAITING_STATUS)
            .stream()
            .map(applicationMapper::toDto)
            .collect(Collectors.partitioningBy(app -> StringUtils.isBlank(app.assigneeId())));

    // DONE grows forever: only the most recent ones are worth showing.
    List<ApplicationDto> finished =
        applicationMapper.toDtos(
            applicationRepository.findRecentByUnitAndAssigneeAndStatus(
                employeeId, unitId, ApplicationStatus.DONE, Limit.of(finishedLimit)));

    return new EmployeeDashboardDto(active.get(true), active.get(false), finished);
  }

  @Override
  public ApplicationDto getApplicationByPublicId(String publicId) {
    ApplicationEntity applicationEntity = applicationRepository
            .findByPublicId(publicId)
            .orElseThrow(()-> new ApplicationNotFoundException("Application not found for ID:" + publicId));
    return applicationMapper.toDto(applicationEntity);
  }

  @Override
  @Transactional
  public void deleteByPublicId(String publicId) {
    applicationRepository.deleteByPublicId(publicId);
  }

  @Override
  public List<ApplicationDto> getApplicationsForRequestorTrack(String requestorId) {
    List<ApplicationEntity> requestorBoardApplications =
        new ArrayList<>(
            applicationRepository.findByRequestorIdAndStatus(
                requestorId, REQUESTOR_BOARD_STATUSES_WITHOUT_PAID));
    requestorBoardApplications.addAll(
        applicationRepository.findLatestByRequestorIdAndStatus(
            requestorId,
            ApplicationStatus.PAID,
            Limit.of(requestorBoardProperties.latestPaidApplicationsLimit())));
    return applicationMapper.toDtos(requestorBoardApplications);
  }
}
