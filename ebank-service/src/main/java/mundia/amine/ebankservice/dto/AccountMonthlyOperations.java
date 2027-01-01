package mundia.amine.ebankservice.dto;

import mundia.amine.ebankservice.entities.Operation;

import java.math.BigDecimal;
import java.util.List;

public record AccountMonthlyOperations(
        String accountId,
        Long customerId,
        String accountType,
        BigDecimal currentBalance,
        List<Operation> operations
) {
}
