package mundia.amine.creditservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record NewCreditRequest(
        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "1000", message = "Le montant minimum est de 1 000")
        @DecimalMax(value = "1000000", message = "Le montant maximum est de 1 000 000")
        @Digits(integer = 12, fraction = 2, message = "Le montant accepte 2 décimales au maximum")
        BigDecimal amount,
        @NotNull(message = "La durée est obligatoire")
        @Min(value = 6, message = "La durée minimum est de 6 mois")
        @Max(value = 300, message = "La durée maximum est de 300 mois")
        Integer durationMonths) {
}
