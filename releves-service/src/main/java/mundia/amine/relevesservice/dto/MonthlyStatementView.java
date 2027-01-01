package mundia.amine.relevesservice.dto;

import mundia.amine.relevesservice.entities.MonthlyStatement;

import java.math.BigDecimal;
import java.time.Instant;

public record MonthlyStatementView(
        Long id,
        String accountId,
        Long customerId,
        String customerName,
        String accountType,
        String statementMonth,
        BigDecimal openingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        BigDecimal closingBalance,
        int operationCount,
        Instant generatedAt
) {
    public static MonthlyStatementView from(MonthlyStatement s) {
        return new MonthlyStatementView(
                s.getId(),
                s.getAccountId(),
                s.getCustomerId(),
                s.getCustomerName(),
                s.getAccountType(),
                s.getStatementMonth(),
                s.getOpeningBalance(),
                s.getTotalCredits(),
                s.getTotalDebits(),
                s.getClosingBalance(),
                s.getOperationCount(),
                s.getGeneratedAt()
        );
    }
}
