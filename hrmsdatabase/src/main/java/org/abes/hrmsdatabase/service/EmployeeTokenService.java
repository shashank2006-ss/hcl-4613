package org.abes.hrmsdatabase.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.abes.hrmsdatabase.model.Employee;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class EmployeeTokenService {

    private static final long TOKEN_LIFETIME_SECONDS = 8 * 60 * 60;
    private final JwtEncoder jwtEncoder;

    public EmployeeTokenService(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    public String issueToken(Employee employee) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("hrmsdatabase")
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_LIFETIME_SECONDS, ChronoUnit.SECONDS))
                .subject(Long.toString(employee.getEmpId()))
                .claim("roles", List.of(employee.getRole().name()))
                .claim("empId", employee.getEmpId())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
