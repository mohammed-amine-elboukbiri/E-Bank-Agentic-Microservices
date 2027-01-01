package mundia.amine.ebankbot.agents;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Verifie dans le code (independamment du LLM) qu'un recapitulatif de demande de credit
 * a bien ete affiche lors d'un message precedent avant d'autoriser l'enregistrement (confirmed=true).
 */
@Component
public class CreditConfirmationGuard {

    private static final Duration SUMMARY_TTL = Duration.ofMinutes(15);

    private final ConcurrentHashMap<String, AtomicLong> turns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PendingSummary> pendingSummaries = new ConcurrentHashMap<>();
    private final Clock clock;

    public CreditConfirmationGuard() {
        this(Clock.systemUTC());
    }

    CreditConfirmationGuard(Clock clock) {
        this.clock = clock;
    }

    public long beginTurn(String chatId) {
        if (chatId == null || chatId.isBlank()) {
            return 0L;
        }
        return turns.computeIfAbsent(chatId, k -> new AtomicLong(0L)).incrementAndGet();
    }

    public void recordSummaryShown(String chatId, BigDecimal amount, int durationMonths) {
        if (chatId == null || chatId.isBlank() || amount == null) {
            return;
        }
        long currentTurn = turns.computeIfAbsent(chatId, k -> new AtomicLong(0L)).get();
        pendingSummaries.put(chatId, new PendingSummary(
                normalize(amount),
                durationMonths,
                currentTurn,
                clock.instant()
        ));
    }

    public Optional<String> validateConfirmation(String chatId, BigDecimal amount, Integer durationMonths) {
        if (chatId == null || chatId.isBlank()) {
            return Optional.of("Refusé : identifiant de conversation Telegram manquant. Cet outil est réservé à Telegram.");
        }
        if (amount == null || durationMonths == null) {
            return Optional.of("Refusé : montant et durée requis pour confirmer la demande.");
        }

        PendingSummary pending = pendingSummaries.get(chatId);
        if (pending == null) {
            return Optional.of("Refusé : aucun récapitulatif n'a encore été affiché pour cette conversation. "
                    + "Appelez d'abord submitCreditRequest avec confirmed=false, affichez le récapitulatif au client "
                    + "et attendez sa confirmation explicite dans un nouveau message.");
        }

        if (Duration.between(pending.shownAt(), clock.instant()).compareTo(SUMMARY_TTL) > 0) {
            pendingSummaries.remove(chatId, pending);
            return Optional.of("Refusé : le récapitulatif précédent a expiré. "
                    + "Veuillez appeler submitCreditRequest avec confirmed=false pour générer un nouveau récapitulatif "
                    + "et demander une nouvelle confirmation au client.");
        }

        if (pending.normalizedAmount().compareTo(normalize(amount)) != 0 || pending.durationMonths() != durationMonths) {
            return Optional.of("Refusé : le montant ou la durée ne correspond pas au dernier récapitulatif présenté au client. "
                    + "Appelez d'abord submitCreditRequest avec confirmed=false pour ces nouvelles valeurs et attendez "
                    + "la confirmation explicite du client.");
        }

        long currentTurn = turns.computeIfAbsent(chatId, k -> new AtomicLong(0L)).get();
        if (currentTurn <= pending.summaryTurn()) {
            return Optional.of("Refusé : le récapitulatif vient d'être généré dans ce même message. "
                    + "Affichez d'abord ce récapitulatif au client et attendez sa confirmation explicite dans un message suivant "
                    + "avant d'appeler submitCreditRequest avec confirmed=true.");
        }

        return Optional.empty();
    }

    public void consumeSummary(String chatId) {
        if (chatId != null) {
            pendingSummaries.remove(chatId);
        }
    }

    private BigDecimal normalize(BigDecimal amount) {
        return amount.stripTrailingZeros();
    }

    private record PendingSummary(BigDecimal normalizedAmount, int durationMonths, long summaryTurn, Instant shownAt) {
    }
}
