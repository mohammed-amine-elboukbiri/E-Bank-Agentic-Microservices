package mundia.amine.ebankservice.dto;

import jakarta.validation.constraints.*;
import mundia.amine.ebankservice.entities.OperationType;

import java.math.BigDecimal;

public record OperationRequest(
        @NotNull(message = "Le type est obligatoire (DEBIT ou CREDIT)")
        OperationType type,
        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être positif")
        @Digits(integer = 12, fraction = 2, message = "Le montant accepte 2 décimales au maximum")
        BigDecimal amount,
        @Size(max = 255, message = "La description est trop longue")
        String description) {
}
