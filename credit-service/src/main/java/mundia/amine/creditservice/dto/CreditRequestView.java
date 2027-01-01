package mundia.amine.creditservice.dto;

import mundia.amine.creditservice.entities.*;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestView(String reference, Long customerId, String customerName, BigDecimal amount,
                                int durationMonths, Channel channel, RequestStatus status, Instant createdAt,
                                String decisionReason, String decidedBy, Instant decidedAt) {

    public static CreditRequestView from(CreditRequest r, String customerName) {
        return new CreditRequestView(r.getReference(), r.getCustomerId(), customerName, r.getAmount(),
                r.getDurationMonths(), r.getChannel(), r.getStatus(), r.getCreatedAt(),
                r.getDecisionReason(), r.getDecidedBy(), r.getDecidedAt());
    }
}
