package mundia.amine.creditservice.dto;

import jakarta.validation.constraints.*;

public record DecisionRequest(
        @NotNull(message = "La décision est obligatoire (true pour accepter, false pour refuser)")
        Boolean accepted,
        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 255, message = "Le motif est trop long")
        String reason) {
}
