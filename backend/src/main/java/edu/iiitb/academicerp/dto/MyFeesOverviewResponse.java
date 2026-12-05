package edu.iiitb.academicerp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MyFeesOverviewResponse(
        AuthUserResponse user,
        StudentSummaryResponse student,
        BigDecimal totalBilled,
        BigDecimal totalPaid,
        BigDecimal totalPending,
        List<StudentBillResponse> bills,
        List<PaymentItem> payments
) {
    public record PaymentItem(
            Long paymentId,
            Long billId,
            String billDescription,
            String paymentDescription,
            BigDecimal amount,
            LocalDate paymentDate
    ) {}
}
