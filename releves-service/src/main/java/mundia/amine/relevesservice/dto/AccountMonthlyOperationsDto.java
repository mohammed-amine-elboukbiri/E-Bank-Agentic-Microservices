package mundia.amine.relevesservice.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountMonthlyOperationsDto(
        String accountId,
        Long customerId,
        String accountType,
        BigDecimal currentBalance,
        List<OperationDto> operations
) {
}
