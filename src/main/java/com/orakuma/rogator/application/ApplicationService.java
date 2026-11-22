package com.orakuma.rogator.application;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public interface ApplicationService {
  ApplicationDto save(ApplicationDto applicationDto);

  ApplicationDto update(Long id, Map<String, Object> fieldsAndValuesMap);

  ApplicationDto findById(long id);

  /**
   * Assigns a waiting application to the employee. {@code unitAccessCheck} receives the
   * application's unit and throws when the employee may not act on it.
   */
  ApplicationDto assign(String publicId, String employeeId, Consumer<Long> unitAccessCheck);

  /** Releases an application the employee is processing back to the waiting queue. */
  ApplicationDto unassign(String publicId, String employeeId);

  ApplicationDto finishByEmployee(Long id, String employeeId);

  List<ApplicationDto> findAllByEmail(String email);

  List<ApplicationDto> getAllByEmailAndStatus(String email, String status);

  void deleteById(long id);

  List<ApplicationDto> getAll();

  List<ApplicationDto> getAllRelevantApplications(String employeeId, Long unitId);

  EmployeeDashboardDto getEmployeeDashboard(String employeeId, Long unitId, int finishedLimit);

  ApplicationDto getApplicationByPublicId(String publicId);

  void deleteByPublicId(String publicId);

  List<ApplicationDto> getApplicationsForRequestorTrack(String requestorId);
}
