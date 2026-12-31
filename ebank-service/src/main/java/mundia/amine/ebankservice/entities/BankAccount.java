package mundia.amine.ebankservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import lombok.*;
import mundia.amine.ebankservice.model.Customer;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankAccount {
    @Id
    private String id;
    private Date CreatedAt;
    @Column(precision = 19, scale = 2)
    private BigDecimal balance;
    private String type;
    private Long customerId;
    @Transient
    private Customer customer;
}
