package com.orakuma.rogator.application;

import com.orakuma.rogator.employee.CurrentEmployee;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(path = "applications")
@AllArgsConstructor
@PreAuthorize("isAuthenticated()")
@Slf4j
public class ApplicationController {
  private static final int MAX_FINISHED_LIMIT = 100;

  private final ApplicationService applicationService;
  private final CurrentEmployee currentEmployee;

  @GetMapping(path = "/email/{email}")
  public List<ApplicationDto> getAllApplicationsByEmail(@PathVariable("email") String email) {
    return applicationService.findAllByEmail(email);
  }

  @GetMapping
  public List<ApplicationDto> getAllApplications(
      @RequestParam(required = false, name = "email") String email,
      @RequestParam(required = false, name = "status") String status,
      @RequestParam(required = false, name = "requestorId") String requestorId) {
    if (!StringUtils.isBlank(status) && !StringUtils.isBlank(email)) {
      return applicationService.getAllByEmailAndStatus(email, status);
    } else if (StringUtils.isNotBlank(email)) {
      return applicationService.findAllByEmail(email);
    } else if (StringUtils.isNotBlank(requestorId)) {
      return applicationService.getApplicationsForRequestorTrack(requestorId);
    }
    return applicationService.getAll();
  }

  @GetMapping("/display-after-login")
  public List<ApplicationDto> getInitialRelevantApplicationsForEmployee(
      @RequestParam(name = "employeeId") String employeeId,
      @RequestParam(name = "unitId") Long unitsId) {
    return applicationService.getAllRelevantApplications(employeeId, unitsId);
  }

  /**
   * Employee dashboard of one unit, split into unassigned / assigned to me / finished. The
   * employee is the token's subject ({@code employeeId} is only honoured without security).
   */
  @GetMapping("/dashboard")
  public EmployeeDashboardDto getEmployeeDashboard(
      @RequestParam(name = "employeeId", required = false) String employeeId,
      @RequestParam(name = "unitId") Long unitId,
      @RequestParam(name = "finishedLimit", defaultValue = "20") int finishedLimit) {
    String me = currentEmployee.id(employeeId);
    currentEmployee.requireUnit(me, unitId);
    int limit = Math.clamp(finishedLimit, 1, MAX_FINISHED_LIMIT);
    return applicationService.getEmployeeDashboard(me, unitId, limit);
  }

  @PostMapping
  public ApplicationDto createApplication(@RequestBody ApplicationDto applicationDto) {
    log.info("Creating application at date and time: {}", LocalDateTime.now());
    return applicationService.save(applicationDto);
  }

  /**
   * Assigns a waiting (PAID) application of the employee's unit to them and moves it to
   * PROCESSING. Idempotent. 403 other unit, 404 unknown, 409 already taken by someone else.
   */
  @PutMapping("/{publicId}/assignee")
  public ApplicationDto assignToMe(
      @PathVariable("publicId") String publicId,
      @RequestParam(name = "employeeId", required = false) String employeeId) {
    String me = currentEmployee.id(employeeId);
    return applicationService.assign(
        publicId, me, unitId -> currentEmployee.requireUnit(me, unitId));
  }

  /** Releases an application the employee is processing back to PAID. Idempotent; 409 if not theirs. */
  @DeleteMapping("/{publicId}/assignee")
  public ApplicationDto unassignMe(
      @PathVariable("publicId") String publicId,
      @RequestParam(name = "employeeId", required = false) String employeeId) {
    return applicationService.unassign(publicId, currentEmployee.id(employeeId));
  }

  /** Moves an application the employee is processing to DONE; 409 if it is not theirs/PROCESSING. */
  @PostMapping("/{id}/finish")
  public ApplicationDto finishByEmployee(
      @PathVariable("id") Long id,
      @RequestParam(name = "employeeId", required = false) String employeeId) {
    return applicationService.finishByEmployee(id, currentEmployee.id(employeeId));
  }

  @PatchMapping("/{publicId}")
  public ApplicationDto updateApplication(
      @PathVariable("publicId") Long publicId, @RequestBody Map<String, Object> fieldsValuesMap) {
    return applicationService.update(publicId, fieldsValuesMap);
  }

  @GetMapping("/{publicId}")
  public ApplicationDto getApplicationByPublicId(@PathVariable("publicId") String publicId) {
    return applicationService.getApplicationByPublicId(publicId);
  }

  @GetMapping("/internal/{id}")
  public ApplicationDto getApplicationById(@PathVariable("id") Long id) {
    return applicationService.findById(id);
  }

  @DeleteMapping("/{publicId}")
  public void deleteApplication(@PathVariable("publicId") String publicId) {
    applicationService.deleteByPublicId(publicId);
  }
}
