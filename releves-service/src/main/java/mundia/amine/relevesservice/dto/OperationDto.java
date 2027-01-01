package mundia.amine.relevesservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record OperationDto(
        Long id,
        String accountId,
        String type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        Instant date
) {
}
