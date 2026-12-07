package org.abes.hrmsdatabase.service;

import org.abes.hrmsdatabase.model.Attendance;
import org.abes.hrmsdatabase.dto.MonthlyAttendanceResponse;
import org.abes.hrmsdatabase.model.Employee;
import org.abes.hrmsdatabase.repository.AttendanceRepository;
import org.abes.hrmsdatabase.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class AttendanceService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    public List<Attendance> getAttendanceForEmployee(long empId) {
        return attendanceRepository.findByEmployee_EmpIdOrderByAttendancedateDesc(empId);
    }

    public MonthlyAttendanceResponse getMonthlyAttendance(long empId, int month, int year) {
        Employee employee = employeeRepository.findById(empId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + empId));
        YearMonth requestedMonth = YearMonth.of(year, month);
        int presentDays = Math.toIntExact(attendanceRepository.countByEmployee_EmpIdAndAttendancedateBetween(
                empId, requestedMonth.atDay(1), requestedMonth.atEndOfMonth()));

        return new MonthlyAttendanceResponse(empId, employee.getEmpName(), employee.getDesignation(),
                month, year, presentDays);
    }

    public String markAttendance(Attendance attendance) {
        if (attendance.getEmployee() == null) {
            return "Attendance not marked: Employee information missing";
        }

        long empId = attendance.getEmployee().getEmpId();

        if (!employeeRepository.existsById(empId)) {
            return "Attendance not marked: Employee does not exist";
        }

        LocalDate today = LocalDate.now();

        if (attendanceRepository.existsByEmployee_EmpIdAndAttendancedate(empId, today)) {
            return "Attendance already marked for today";
        }

        attendance.setAttendancedate(today);
        attendanceRepository.save(attendance);
        return "Attendance Marked Successfully";
    }
}
