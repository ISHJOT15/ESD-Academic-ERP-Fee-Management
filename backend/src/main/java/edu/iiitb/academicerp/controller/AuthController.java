package edu.iiitb.academicerp.controller;

import edu.iiitb.academicerp.dto.AuthConfigResponse;
import edu.iiitb.academicerp.dto.AuthLoginResponse;
import edu.iiitb.academicerp.dto.AuthUserResponse;
import edu.iiitb.academicerp.dto.GoogleLoginRequest;
import edu.iiitb.academicerp.security.AuthenticatedUserPrincipal;
import edu.iiitb.academicerp.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/config")
    public ResponseEntity<AuthConfigResponse> getConfig() {
        return ResponseEntity.ok(authService.getConfig());
    }

    @PostMapping("/google")
    public ResponseEntity<AuthLoginResponse> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        return ResponseEntity.ok(authService.loginWithGoogle(request.idToken()));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> me(@AuthenticationPrincipal AuthenticatedUserPrincipal principal) {
        return ResponseEntity.ok(authService.toUserResponse(principal));
    }
}
