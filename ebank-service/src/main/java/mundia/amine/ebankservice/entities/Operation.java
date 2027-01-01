package mundia.amine.ebankservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "operations", indexes = @Index(columnList = "accountId, date"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Operation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String accountId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperationType type;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    // Solde du compte juste apres l'operation
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;
    private String description;
    @Column(nullable = false)
    private Instant date;
    // Passe a true quand Kafka a confirme la reception de l'evenement
    @JsonIgnore
    @Column(nullable = false)
    private boolean published;
}
