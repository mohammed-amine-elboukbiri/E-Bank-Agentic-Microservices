package mundia.amine.relevesservice.dto;

import mundia.amine.relevesservice.entities.StatementLine;

import java.math.BigDecimal;
import java.time.Instant;

public record StatementLineView(
        Long operationId,
        Instant operationDate,
        String type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description
) {
    public static StatementLineView from(StatementLine line) {
        return new StatementLineView(
                line.getOperationId(),
                line.getOperationDate(),
                line.getType(),
                line.getAmount(),
                line.getBalanceAfter(),
                line.getDescription()
        );
    }
}
