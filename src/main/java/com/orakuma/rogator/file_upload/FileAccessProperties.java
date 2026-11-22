package com.orakuma.rogator.file_upload;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Who may touch an application's files besides the application's requestor/assignee. Keycloak
 * roles appear as {@code ROLE_<role>} (see {@code KeycloakRolesConverter}).
 *
 * @param staffAuthority authority granting read and upload access to every application's files,
 *     in every unit (e.g. an administrator role). Blank disables it.
 * @param employeeAuthority authority of unit employees: they may read the files of applications
 *     sent to a unit they belong to (e.g. {@code ROLE_EMPLOYEE}). Blank disables it.
 */
@ConfigurationProperties(prefix = "app.files.access")
public record FileAccessProperties(String staffAuthority, String employeeAuthority) {}
