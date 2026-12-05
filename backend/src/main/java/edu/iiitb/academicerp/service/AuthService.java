package edu.iiitb.academicerp.service;

import edu.iiitb.academicerp.dto.AuthConfigResponse;
import edu.iiitb.academicerp.dto.AuthLoginResponse;
import edu.iiitb.academicerp.dto.AuthUserResponse;
import edu.iiitb.academicerp.entity.Employee;
import edu.iiitb.academicerp.entity.Student;
import edu.iiitb.academicerp.repository.EmployeeRepository;
import edu.iiitb.academicerp.repository.StudentRepository;
import edu.iiitb.academicerp.security.AuthenticatedUserPrincipal;
import edu.iiitb.academicerp.security.GoogleTokenVerifier;
import edu.iiitb.academicerp.security.JwtTokenService;
import edu.iiitb.academicerp.security.VerifiedGoogleUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private static final String ACCOUNTS_DEPARTMENT = "Accounts";

    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtTokenService jwtTokenService;
    private final EmployeeRepository employeeRepository;
    private final StudentRepository studentRepository;
    private final String googleClientId;

    public AuthService(
            GoogleTokenVerifier googleTokenVerifier,
            JwtTokenService jwtTokenService,
            EmployeeRepository employeeRepository,
            StudentRepository studentRepository,
            @Value("${app.google.client-id:}") String googleClientId
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtTokenService = jwtTokenService;
        this.employeeRepository = employeeRepository;
        this.studentRepository = studentRepository;
        this.googleClientId = googleClientId == null ? "" : googleClientId.trim();
    }

    public AuthConfigResponse getConfig() {
        return new AuthConfigResponse(googleClientId, !googleClientId.isBlank());
    }

    @Transactional(readOnly = true)
    public AuthLoginResponse loginWithGoogle(String idToken) {
        VerifiedGoogleUser verified = googleTokenVerifier.verify(idToken);
        AuthenticatedUserPrincipal principal = resolvePrincipal(verified);
        String jwt = jwtTokenService.generateToken(principal);
        return new AuthLoginResponse(jwt, toUserResponse(principal));
    }

    public AuthUserResponse toUserResponse(AuthenticatedUserPrincipal p) {
        return new AuthUserResponse(
                p.email(),
                p.name(),
                p.picture(),
                p.role(),
                p.department(),
                p.employeeId(),
                p.studentId(),
                p.rollNumber(),
                p.domainName()
        );
    }

    private AuthenticatedUserPrincipal resolvePrincipal(VerifiedGoogleUser verified) {
        Optional<Employee> employeeOpt = employeeRepository.findByEmailIgnoreCaseWithDepartment(verified.email());
        if (employeeOpt.isPresent()) {
            Employee emp = employeeOpt.get();
            String deptName = emp.getDepartment().getName();
            boolean isAccountsAdmin = ACCOUNTS_DEPARTMENT.equalsIgnoreCase(deptName);
            return new AuthenticatedUserPrincipal(
                    verified.email(),
                    emp.getFullName(),
                    verified.picture(),
                    isAccountsAdmin ? "ADMIN" : "USER",
                    deptName,
                    emp.getEmployeeId(),
                    null,
                    null,
                    null
            );
        }

        Optional<Student> studentOpt = studentRepository.findByEmailIgnoreCaseWithDomain(verified.email());
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            String domainLabel = student.getDomain().getProgram() + " (" + student.getDomain().getBatch() + ")";
            return new AuthenticatedUserPrincipal(
                    verified.email(),
                    student.getFullName(),
                    verified.picture(),
                    "USER",
                    null,
                    null,
                    student.getStudentId(),
                    student.getRollNumber(),
                    domainLabel
            );
        }

        return new AuthenticatedUserPrincipal(
                verified.email(),
                verified.name(),
                verified.picture(),
                "USER",
                null,
                null,
                null,
                null,
                null
        );
    }
}
