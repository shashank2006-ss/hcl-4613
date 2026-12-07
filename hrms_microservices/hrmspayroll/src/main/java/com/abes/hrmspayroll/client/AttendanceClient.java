package com.abes.hrmspayroll.client;

import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.openfeign.FeignClient;
import com.abes.hrmspayroll.config.AttendanceClientAuthConfig;


@FeignClient(name = "hrmsdatabase", configuration = AttendanceClientAuthConfig.class)
public interface AttendanceClient {

    @GetMapping("/v1/attendance/employee/{empId}/monthly")
    AttendanceResponse getMonthlyAttendance(
            @PathVariable("empId") Long empId,
            @RequestParam("month") int month,
            @RequestParam("year") int year
    );
}
