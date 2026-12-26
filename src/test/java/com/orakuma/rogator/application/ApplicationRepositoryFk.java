package com.orakuma.rogator.application;

import org.springframework.data.domain.Limit;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ApplicationRepositoryFk implements ApplicationRepository {
  @Override
  public <S extends ApplicationEntity> S save(S entity) {
    return null;
  }

  @Override
  public <S extends ApplicationEntity> Iterable<S> saveAll(Iterable<S> entities) {
    return null;
  }

  @Override
  public Optional<ApplicationEntity> findById(Long aLong) {
    return Optional.empty();
  }

  @Override
  public boolean existsById(Long aLong) {
    return false;
  }

  @Override
  public Iterable<ApplicationEntity> findAll() {
    return null;
  }

  @Override
  public Iterable<ApplicationEntity> findAllById(Iterable<Long> longs) {
    return null;
  }

  @Override
  public long count() {
    return 0;
  }

  @Override
  public void deleteById(Long aLong) {}

  @Override
  public void delete(ApplicationEntity entity) {}

  @Override
  public void deleteAllById(Iterable<? extends Long> longs) {}

  @Override
  public void deleteAll(Iterable<? extends ApplicationEntity> entities) {}

  @Override
  public void deleteAll() {}

  @Override
  public List<ApplicationEntity> findByEmail(String email) {
    return List.of();
  }

  @Override
  public List<ApplicationEntity> findByEmailAndStatus(String email, String status) {
    return List.of();
  }

  @Override
  public List<ApplicationEntity> findRelevantApplications(
      String employeeId, Long unitId, ApplicationStatus pending, ApplicationStatus created) {
    return List.of();
  }

  @Override
  public List<ApplicationEntity> findRecentByUnitAndAssigneeAndStatus(
      String employeeId, Long unitId, ApplicationStatus status, Limit limit) {
    return List.of();
  }

  @Override
  public int assignIfUnassigned(
      String publicId, String employeeId, ApplicationStatus waiting, ApplicationStatus processing) {
    return 0;
  }

  @Override
  public int unassignIfAssignedTo(
      String publicId, String employeeId, ApplicationStatus processing, ApplicationStatus waiting) {
    return 0;
  }

  @Override
  public int finishIfAssignedTo(
      Long id, String employeeId, ApplicationStatus processing, ApplicationStatus done) {
    return 0;
  }

  @Override
  public Optional<ApplicationEntity> findByPublicId(String publicId) {
    return Optional.empty();
  }

  @Override
  public void deleteByPublicId(String publicId) {}

  @Override
  public List<ApplicationEntity> findByRequestorIdAndStatus(
      String requestorId, List<ApplicationStatus> statuses) {
    return List.of();
  }

  @Override
  public List<ApplicationEntity> findLatestByRequestorIdAndStatus(
      String requestorId, ApplicationStatus status, Limit limit) {
    return List.of();
  }

  @Override
  public int updateStatusForExpiredApplications(
      ApplicationStatus status, ApplicationStatus newStatus, LocalDateTime cutoffTime) {
    return 0;
  }
}
