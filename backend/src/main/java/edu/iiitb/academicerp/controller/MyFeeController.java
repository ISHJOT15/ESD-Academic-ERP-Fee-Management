package edu.iiitb.academicerp.controller;

import edu.iiitb.academicerp.dto.MyFeesOverviewResponse;
import edu.iiitb.academicerp.security.AuthenticatedUserPrincipal;
import edu.iiitb.academicerp.service.FeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/my")
public class MyFeeController {

    private final FeeService feeService;

    public MyFeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping("/fees")
    public ResponseEntity<MyFeesOverviewResponse> getMyFees(
            @AuthenticationPrincipal AuthenticatedUserPrincipal principal
    ) {
        return ResponseEntity.ok(feeService.getMyFeesOverview(principal));
    }
}
