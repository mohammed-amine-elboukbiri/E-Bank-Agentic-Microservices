package mundia.amine.analyticsservice.model;

import java.math.BigDecimal;
import java.time.Instant;

public record OperationEvent(Long operationId, String accountId, OperationType type, BigDecimal amount,
                             BigDecimal balanceAfter, Instant date) {

    public enum OperationType { DEBIT, CREDIT }
}
