package org.abes.hrmsdatabase.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

public record LoginRequest(
        @JsonAlias({"admission_no", "empId"}) Long admissionNo,
        String password) {
}
