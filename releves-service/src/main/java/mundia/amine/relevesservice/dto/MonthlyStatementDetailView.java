package mundia.amine.relevesservice.dto;

import mundia.amine.relevesservice.entities.MonthlyStatement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record MonthlyStatementDetailView(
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
        Instant generatedAt,
        List<StatementLineView> lines
) {
    public static MonthlyStatementDetailView from(MonthlyStatement s) {
        return new MonthlyStatementDetailView(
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
                s.getGeneratedAt(),
                s.getLines().stream().map(StatementLineView::from).toList()
        );
    }
}
