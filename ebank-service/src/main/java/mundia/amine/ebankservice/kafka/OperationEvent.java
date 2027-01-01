package mundia.amine.ebankservice.kafka;

import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.Instant;

public record OperationEvent(Long operationId, String accountId, OperationType type, BigDecimal amount,
                             BigDecimal balanceAfter, Instant date) {

    public static OperationEvent from(Operation operation) {
        return new OperationEvent(operation.getId(), operation.getAccountId(), operation.getType(),
                operation.getAmount(), operation.getBalanceAfter(), operation.getDate());
    }
}
