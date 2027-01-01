package mundia.amine.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;
import mundia.amine.creditservice.exception.AlreadyDecidedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_requests", indexes = {@Index(columnList = "customerId"), @Index(columnList = "createdAt")})
@Getter @NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String reference;
    @Column(nullable = false)
    private Long customerId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;
    @Column(nullable = false)
    private Instant createdAt;
    private String decisionReason;
    private String decidedBy;
    private Instant decidedAt;
    // Deux conseillers ne peuvent pas traiter la meme demande en meme temps
    @Version
    private long version;

    public static CreditRequest create(Long customerId, BigDecimal amount, int durationMonths, Channel channel,
                                       Instant createdAt) {
        CreditRequest request = new CreditRequest();
        request.reference = "CR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        request.customerId = customerId;
        request.amount = amount;
        request.durationMonths = durationMonths;
        request.channel = channel;
        request.status = RequestStatus.PENDING;
        request.createdAt = createdAt;
        return request;
    }

    /** Une demande traitee conserve sa decision : elle ne peut plus etre modifiee. */
    public void decide(RequestStatus decision, String reason, String advisor, Instant date) {
        if (status != RequestStatus.PENDING) throw new AlreadyDecidedException(reference);
        status = decision;
        decisionReason = reason;
        decidedBy = advisor;
        decidedAt = date;
    }
}
