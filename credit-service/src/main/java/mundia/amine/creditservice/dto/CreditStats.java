package mundia.amine.creditservice.dto;

/** averageDecisionSeconds est null tant qu'aucune demande de la periode n'est traitee. */
public record CreditStats(long pending, long accepted, long rejected, Long averageDecisionSeconds) {
}
