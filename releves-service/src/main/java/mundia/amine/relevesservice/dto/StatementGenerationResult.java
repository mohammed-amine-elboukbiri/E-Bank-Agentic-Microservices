package mundia.amine.relevesservice.dto;

import java.time.Instant;

public record StatementGenerationResult(
        String month,
        String status,
        int statementsCount,
        Instant generatedAt
) {
}
