package com.orakuma.rogator.application;

import java.util.List;
import java.util.Map;

public class ApplicationServiceImplTest implements ApplicationService {
  @Override
  public ApplicationDto save(ApplicationDto applicationDto) {
    return null;
  }

  @Override
  public ApplicationDto update(Long id, Map<String, Object> fieldsAndValuesMap) {
    return null;
  }

  @Override
  public ApplicationDto assign(
      String publicId, String employeeId, java.util.function.Consumer<Long> unitAccessCheck) {
    return null;
  }

  @Override
  public ApplicationDto unassign(String publicId, String employeeId) {
    return null;
  }

  @Override
  public ApplicationDto finishByEmployee(Long id, String employeeId) {
    return null;
  }

  @Override
  public ApplicationDto findById(long id) {
    return null;
  }

  @Override
  public List<ApplicationDto> findAllByEmail(String email) {
    return List.of();
  }

  @Override
  public List<ApplicationDto> getAllByEmailAndStatus(String email, String status) {
    return List.of();
  }

  @Override
  public void deleteById(long id) {}

  @Override
  public List<ApplicationDto> getAll() {
    return List.of();
  }

  @Override
  public List<ApplicationDto> getAllRelevantApplications(String employeeId, Long unitId) {
    return List.of();
  }

  @Override
  public EmployeeDashboardDto getEmployeeDashboard(
      String employeeId, Long unitId, int finishedLimit) {
    return new EmployeeDashboardDto(List.of(), List.of(), List.of());
  }

  @Override
  public ApplicationDto getApplicationByPublicId(String publicId) {
    return null;
  }

  @Override
  public void deleteByPublicId(String publicId) {}

  @Override
  public List<ApplicationDto> getApplicationsForRequestorTrack(String requestorId) {
    return List.of();
  }
}
