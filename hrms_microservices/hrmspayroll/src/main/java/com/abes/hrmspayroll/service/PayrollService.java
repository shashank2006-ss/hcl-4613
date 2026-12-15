package com.abes.hrmspayroll.service;



import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import com.abes.hrmspayroll.client.AttendanceClient;
import com.abes.hrmspayroll.entity.Payroll;
import com.abes.hrmspayroll.entity.SalaryStructure;
import com.abes.hrmspayroll.repository.PayrollRepository;
import com.abes.hrmspayroll.repository.SalaryStructureRepository;
import org.springframework.stereotype.Service;
import com.abes.hrmspayroll.client.AttendanceResponse;
import org.springframework.transaction.annotation.Transactional;


@Service
public class PayrollService {

    private final SalaryStructureRepository salaryRepository;
    private final PayrollRepository payrollRepository;
    private final AttendanceClient attendanceClient;
    public PayrollService(
            SalaryStructureRepository salaryRepository,
            PayrollRepository payrollRepository, AttendanceClient attendanceClient) {

        this.salaryRepository = salaryRepository;
        this.payrollRepository = payrollRepository;
        this.attendanceClient = attendanceClient;
    }


    public Payroll calculateSalaryFromAttendance(
            Long empId,
            int month,
            int year,
            int totalWorkingDays) {

        // Cast removed: the Feign client now returns AttendanceResponse directly
        AttendanceResponse attendance =
                attendanceClient.getMonthlyAttendance(
                        empId, month, year
                );

        if (attendance.getPresentDays() > totalWorkingDays) {
            throw new IllegalArgumentException(
                    "Present days cannot exceed working days");
        }

        return calculateSalary(
                empId,
                month,
                year,
                totalWorkingDays,
                attendance.getPresentDays()
        );
    }



    // Add Salary Structure

    public SalaryStructure addSalaryStructure(SalaryStructure salaryStructure) {

        if (salaryStructure.getEmployeeId() == null) {
            throw new IllegalArgumentException(
                    "Employee ID is required");
        }
        if (salaryStructure.getBasicSalary() == null || salaryStructure.getBasicSalary().signum() < 0) {
            throw new IllegalArgumentException(
                    "Basic salary must be zero or positive");
        }

        salaryStructure.setHra(nonNegativeOrZero(salaryStructure.getHra(), "HRA"));
        salaryStructure.setOtherAllowance(nonNegativeOrZero(salaryStructure.getOtherAllowance(), "Other allowance"));
        salaryStructure.setPf(nonNegativeOrZero(salaryStructure.getPf(), "PF"));
        salaryStructure.setEsi(nonNegativeOrZero(salaryStructure.getEsi(), "ESI"));

        if (salaryRepository.findByEmployeeId(
                salaryStructure.getEmployeeId()).isPresent()) {

            throw new IllegalArgumentException(
                    "Salary structure already exists");
        }

        return salaryRepository.save(salaryStructure);
    }

    private static BigDecimal nonNegativeOrZero(BigDecimal value, String fieldName) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative");
        }
        return value;
    }

    // Get Salary Structure

    public SalaryStructure getSalaryStructure(Long employeeId) {

        return salaryRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Salary structure not found"));
    }

    // Calculate Monthly Salary

    @Transactional
    public Payroll calculateSalary(
            Long empId,
            int month,
            int year,
            int totalWorkingDays,
            int presentDays) {

        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Invalid month");
        }

        if (year < 2000) {
            throw new IllegalArgumentException("Invalid year");
        }

        if (totalWorkingDays <= 0 ||
                presentDays < 0 ||
                presentDays > totalWorkingDays) {

            throw new IllegalArgumentException(
                    "Invalid attendance details");
        }

        if (payrollRepository
                .findByEmployeeIdAndMonthAndYear(
                        empId, month, year).isPresent()) {

            throw new IllegalArgumentException(
                    "Payroll already calculated for this month");
        }

        SalaryStructure structure =
                getSalaryStructure(empId);

        BigDecimal basic = structure.getBasicSalary();
        BigDecimal hra = structure.getHra();
        BigDecimal allowance = structure.getOtherAllowance();

        BigDecimal pf = structure.getPf();
        BigDecimal esi = structure.getEsi();

        // Gross Salary

        BigDecimal grossSalary = basic
                .add(hra)
                .add(allowance);

        // Per Day Salary

        BigDecimal perDaySalary = grossSalary.divide(
                BigDecimal.valueOf(totalWorkingDays),
                2,
                RoundingMode.HALF_UP
        );

        // Absent Days

        int absentDays = totalWorkingDays - presentDays;

        // Absence Deduction

        BigDecimal absentDeduction = perDaySalary.multiply(
                BigDecimal.valueOf(absentDays)
        );

        // Net Salary

        BigDecimal netSalary = grossSalary
                .subtract(absentDeduction)
                .subtract(pf)
                .subtract(esi);

        if (netSalary.signum() < 0) {
            throw new IllegalArgumentException(
                    "Calculated salary cannot be negative");
        }

        // Save Payroll Record

        Payroll payroll = new Payroll();

        payroll.setEmployeeId(empId);
        payroll.setMonth(month);
        payroll.setYear(year);

        payroll.setTotalWorkingDays(totalWorkingDays);
        payroll.setPresentDays(presentDays);
        payroll.setAbsentDays(absentDays);

        payroll.setGrossSalary(grossSalary);
        payroll.setAbsentDeduction(absentDeduction);

        payroll.setPf(pf);
        payroll.setEsi(esi);

        payroll.setNetSalary(netSalary);

        payroll.setCalculatedAt(LocalDateTime.now());

        return payrollRepository.save(payroll);
    }

    // Get Employee Payroll History

    public List<Payroll> getPayrollHistory(Long employeeId) {

        return payrollRepository.findByEmployeeId(employeeId);
    }
}