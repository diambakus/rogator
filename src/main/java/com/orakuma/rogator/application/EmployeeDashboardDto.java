package com.orakuma.rogator.application;

import java.util.List;

/**
 * Applications of one unit, already split into the employee dashboard sections.
 *
 * @param unassigned waiting to be picked up by anyone in the unit (oldest first)
 * @param assignedToMe being processed by the requesting employee (oldest first)
 * @param finished recently finished by the requesting employee (newest first, capped)
 */
public record EmployeeDashboardDto(
    List<ApplicationDto> unassigned,
    List<ApplicationDto> assignedToMe,
    List<ApplicationDto> finished) {}
