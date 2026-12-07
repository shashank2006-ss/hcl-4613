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
import org.springframework.transaction.annotation.Transactional;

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

        LocalDate attendanceDate = attendance.getAttendancedate() == null
                ? LocalDate.now()
                : attendance.getAttendancedate();

        if (attendanceRepository.existsByEmployee_EmpIdAndAttendancedate(empId, attendanceDate)) {
            return "Attendance already marked for today";
        }

        attendance.setAttendancedate(attendanceDate);
        attendanceRepository.save(attendance);
        return "Attendance Marked Successfully";
    }

    @Transactional
    public String updateAttendance(long attendanceId, Attendance updatedAttendance) {
        Attendance existing = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new IllegalArgumentException("Attendance record not found: " + attendanceId));
        if (updatedAttendance.getAttendancedate() != null) {
            existing.setAttendancedate(updatedAttendance.getAttendancedate());
        }
        existing.setInTime(updatedAttendance.getInTime());
        existing.setOutTime(updatedAttendance.getOutTime());
        existing.setComment(updatedAttendance.getComment());
        attendanceRepository.save(existing);
        return "Attendance updated successfully";
    }
}
