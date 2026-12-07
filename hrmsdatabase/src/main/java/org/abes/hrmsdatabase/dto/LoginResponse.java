package org.abes.hrmsdatabase.dto;

import org.abes.hrmsdatabase.model.Employee;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, Employee employee) {
}
