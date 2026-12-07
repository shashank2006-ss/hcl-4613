package org.abes.hrmsdatabase.controller;

import org.abes.hrmsdatabase.dto.MonthlyAttendanceResponse;
import org.abes.hrmsdatabase.service.AttendanceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/v1/attendance")
public class PayrollAttendanceController {

    private final AttendanceService attendanceService;

    public PayrollAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/employee/{empId}/monthly")
    @PreAuthorize("isAuthenticated()")
    public MonthlyAttendanceResponse getMonthlyAttendance(
            @PathVariable long empId,
            @RequestParam int month,
            @RequestParam int year) {
        try {
            return attendanceService.getMonthlyAttendance(empId, month, year);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }
}
