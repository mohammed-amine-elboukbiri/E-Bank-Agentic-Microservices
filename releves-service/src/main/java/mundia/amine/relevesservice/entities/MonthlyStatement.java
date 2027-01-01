package mundia.amine.relevesservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "monthly_statements",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_statement_account_month",
                columnNames = {"account_id", "statement_month"}
        )
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MonthlyStatement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "account_type", nullable = false)
    private String accountType;

    @Column(name = "statement_month", nullable = false, length = 7)
    private String statementMonth;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal openingBalance;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCredits;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalDebits;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal closingBalance;

    @Column(nullable = false)
    private int operationCount;

    @Column(nullable = false)
    private Instant generatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "statement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("operationDate ASC, operationId ASC")
    private List<StatementLine> lines = new ArrayList<>();

    public void replaceLines(List<StatementLine> newLines) {
        this.lines.clear();
        if (newLines == null) {
            return;
        }
        for (StatementLine line : newLines) {
            line.setStatement(this);
            this.lines.add(line);
        }
    }
}
