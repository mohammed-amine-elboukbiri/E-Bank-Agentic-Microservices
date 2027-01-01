package mundia.amine.analyticsservice.model;

import java.math.BigDecimal;

/** Statistiques d'un compte sur une periode. */
public record AccountStats(String accountId, long operationCount, BigDecimal totalDebit, BigDecimal totalCredit,
                           long lastOperationId) {

    public static AccountStats empty() {
        return new AccountStats(null, 0, BigDecimal.ZERO, BigDecimal.ZERO, 0);
    }

    public AccountStats add(OperationEvent event) {
        // Les evenements d'un compte arrivent dans l'ordre : un identifiant deja depasse est un doublon
        if (event.operationId() <= lastOperationId) return this;
        boolean debit = event.type() == OperationEvent.OperationType.DEBIT;
        return new AccountStats(event.accountId(), operationCount + 1,
                debit ? totalDebit.add(event.amount()) : totalDebit,
                debit ? totalCredit : totalCredit.add(event.amount()),
                event.operationId());
    }
}
