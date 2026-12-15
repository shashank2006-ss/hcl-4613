package com.abes.hrmspayroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.abes.hrmspayroll.client.AttendanceClient;
import com.abes.hrmspayroll.config.SecurityConfig;
import com.abes.hrmspayroll.controller.PayrollController;
import com.abes.hrmspayroll.controller.PayrollExceptionHandler;
import com.abes.hrmspayroll.entity.SalaryStructure;
import com.abes.hrmspayroll.repository.PayrollRepository;
import com.abes.hrmspayroll.repository.SalaryStructureRepository;
import com.abes.hrmspayroll.service.PayrollService;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class PayrollServiceAndSecurityTest {

    @Test
    void corsConfigurationAllowsDeployedAndLocalOrigins() throws Exception {
        SecurityConfig config = new SecurityConfig();
        var method = SecurityConfig.class.getDeclaredMethod("corsConfigurationSource", List.class);
        method.setAccessible(true);
        CorsConfigurationSource source = (CorsConfigurationSource) method.invoke(
                config, List.of("http://localhost:5173", "http://3.25.78.128"));

        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("POST", "/api/payroll/structure"));
        assertEquals("http://3.25.78.128", cors.checkOrigin("http://3.25.78.128"));
        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
    }

    @Test
    void addSalaryStructureDefaultsNullComponentsAndReturnsProperHttpErrors() throws Exception {
        Map<Long, SalaryStructure> store = new HashMap<>();
        SalaryStructureRepository salaryRepo = (SalaryStructureRepository) Proxy.newProxyInstance(
                SalaryStructureRepository.class.getClassLoader(),
                new Class<?>[] { SalaryStructureRepository.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByEmployeeId" -> Optional.ofNullable(store.get((Long) args[0]));
                    case "save" -> {
                        SalaryStructure s = (SalaryStructure) args[0];
                        store.put(s.getEmployeeId(), s);
                        yield s;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        PayrollRepository payrollRepo = (PayrollRepository) Proxy.newProxyInstance(
                PayrollRepository.class.getClassLoader(),
                new Class<?>[] { PayrollRepository.class },
                (proxy, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                });
        AttendanceClient attendanceClient = (empId, month, year) -> {
            throw new UnsupportedOperationException("not needed");
        };

        PayrollService service = new PayrollService(salaryRepo, payrollRepo, attendanceClient);

        SalaryStructure input = new SalaryStructure();
        input.setEmployeeId(1L);
        input.setBasicSalary(new BigDecimal("50000"));
        SalaryStructure saved = service.addSalaryStructure(input);

        assertEquals(BigDecimal.ZERO, saved.getHra());
        assertEquals(BigDecimal.ZERO, saved.getOtherAllowance());
        assertEquals(BigDecimal.ZERO, saved.getPf());
        assertEquals(BigDecimal.ZERO, saved.getEsi());

        assertThrows(NoSuchElementException.class, () -> service.getSalaryStructure(99L));

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new PayrollController(service))
                .setControllerAdvice(new PayrollExceptionHandler())
                .build();

        mvc.perform(get("/api/payroll/structure/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Salary structure not found"));

        mvc.perform(get("/api/payroll/structure/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(1))
                .andExpect(jsonPath("$.basicSalary").value(50000));

        mvc.perform(post("/api/payroll/structure")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":1,\"basicSalary\":50000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Salary structure already exists"));
    }
}
