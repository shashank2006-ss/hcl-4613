package org.abes.hrmsdatabase.controller;

import org.abes.hrmsdatabase.model.Employee;
import org.abes.hrmsdatabase.dto.LoginRequest;
import org.abes.hrmsdatabase.dto.LoginResponse;
import org.abes.hrmsdatabase.service.EmployeeService;
import org.abes.hrmsdatabase.service.EmployeeTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
@RequestMapping("/v1/user")
public class EmployeeController {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeTokenService employeeTokenService;

    @GetMapping("/")
    public String msg() {
        return "Welcome to SpringBoot App development";
    }

    @PostMapping("/addemp")
    @PreAuthorize("isAuthenticated()")
    public String addnewEmployee(@RequestBody Employee emp) {
        return employeeService.createnewEmployee(emp);
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody Employee emp) {
        String result = employeeService.createnewEmployee(emp);
        if (!"Employee is added successfully".equals(result)) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        if (loginRequest.admissionNo() == null || loginRequest.admissionNo() <= 0
                || loginRequest.password() == null || loginRequest.password().isBlank()) {
            return ResponseEntity.badRequest().body("Admission number and password are required");
        }

        Employee employee = employeeService.authenticate(loginRequest.admissionNo(), loginRequest.password());
        if (employee == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid admission number or password");
        }
        String accessToken = employeeTokenService.issueToken(employee);
        return ResponseEntity.ok(new LoginResponse(accessToken, "Bearer", 8 * 60 * 60, employee));
    }

    @GetMapping("/findbyid/{empid}")
    @PreAuthorize("isAuthenticated()")
    public Employee getEmpById(@PathVariable("empid") long empid) {
        return employeeService.getEmployeeById(empid);
    }

    @GetMapping("/all")
    @PreAuthorize("isAuthenticated()")
    public java.util.List<Employee> getAllEmployees() {
        return employeeService.getAllEmployees();
    }

    @DeleteMapping("/deletebyid/{empid}")
    @PreAuthorize("isAuthenticated()")
    public String deleteById(@PathVariable("empid") long empid) {
        return employeeService.deleteEmployeeById(empid);
    }

    @PutMapping("/updatebyid/{empid}")
    @PreAuthorize("isAuthenticated()")
    public String updateById(
            @PathVariable("empid") long empid,
            @RequestBody Employee emp) {
        return employeeService.updateEmployeeById(empid, emp);
    }
}
