package mundia.amine.creditservice.service;

import jakarta.validation.Valid;
import mundia.amine.creditservice.dto.*;
import mundia.amine.creditservice.entities.*;
import mundia.amine.creditservice.exception.*;
import mundia.amine.creditservice.feign.CustomerRestClient;
import mundia.amine.creditservice.repository.CreditRequestRepository;
import mundia.amine.creditservice.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

/** Regles communes aux deux canaux : Angular (API REST) et Telegram (outils MCP). */
@Service
@Validated
public class CreditRequestService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");

    private final CreditRequestRepository repository;
    private final CustomerRestClient customerRestClient;

    public CreditRequestService(CreditRequestRepository repository, CustomerRestClient customerRestClient) {
        this.repository = repository;
        this.customerRestClient = customerRestClient;
    }

    /** Valide une demande sans l'enregistrer, pour le recapitulatif du chatbot. */
    public void check(@Valid NewCreditRequest request) {
        // La validation est faite par @Valid
    }

    public CreditRequestView submit(Long customerId, @Valid NewCreditRequest request, Channel channel) {
        return toView(repository.save(CreditRequest.create(
                customerId, request.amount(), request.durationMonths(), channel, Instant.now())));
    }

    public List<CreditRequestView> findAll() {
        return toViews(repository.findAllByOrderByCreatedAtDescIdDesc());
    }

    public List<CreditRequestView> findByCustomer(Long customerId) {
        return toViews(repository.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId));
    }

    /** Un client ne peut lire que ses propres demandes. */
    public CreditRequestView findByReference(String reference, CurrentUser user) {
        CreditRequest request = getByReference(reference);
        if (user.role() == CurrentUser.Role.CLIENT && !request.getCustomerId().equals(user.customerId())) {
            throw new ForbiddenException("Cette demande appartient à un autre client");
        }
        return toView(request);
    }

    public CreditRequestView decide(String reference, @Valid DecisionRequest decision, String advisor) {
        CreditRequest request = getByReference(reference);
        request.decide(decision.accepted() ? RequestStatus.ACCEPTED : RequestStatus.REJECTED,
                decision.reason().trim(), advisor, Instant.now());
        return toView(repository.save(request));
    }

    /** Indicateurs des demandes deposees entre deux jours inclus ; une borne absente n'est pas filtree. */
    public CreditStats stats(LocalDate from, LocalDate to) {
        Instant start = from == null ? Instant.EPOCH : from.atStartOfDay(ZONE).toInstant();
        Instant end = to == null ? Instant.now().plusSeconds(1) : to.plusDays(1).atStartOfDay(ZONE).toInstant();
        List<CreditRequest> requests = repository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end);

        Map<RequestStatus, Long> counts = requests.stream()
                .collect(Collectors.groupingBy(CreditRequest::getStatus, Collectors.counting()));
        OptionalDouble average = requests.stream()
                .filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).toSeconds())
                .average();
        return new CreditStats(
                counts.getOrDefault(RequestStatus.PENDING, 0L),
                counts.getOrDefault(RequestStatus.ACCEPTED, 0L),
                counts.getOrDefault(RequestStatus.REJECTED, 0L),
                average.isPresent() ? Math.round(average.getAsDouble()) : null);
    }

    private CreditRequest getByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));
    }

    private CreditRequestView toView(CreditRequest request) {
        return toViews(List.of(request)).getFirst();
    }

    private List<CreditRequestView> toViews(List<CreditRequest> requests) {
        // Un seul appel a customer-service par client
        Map<Long, String> names = new HashMap<>();
        return requests.stream()
                .map(r -> CreditRequestView.from(r, names.computeIfAbsent(r.getCustomerId(),
                        id -> customerRestClient.getCustomerById(id).name())))
                .toList();
    }
}
