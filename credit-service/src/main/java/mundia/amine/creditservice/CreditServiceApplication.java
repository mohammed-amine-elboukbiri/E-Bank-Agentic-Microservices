package mundia.amine.creditservice;

import mundia.amine.creditservice.entities.*;
import mundia.amine.creditservice.repository.CreditRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class CreditServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditServiceApplication.class, args);
    }

    // Donnees fictives, creees uniquement si la base est vide
    @Bean
    CommandLineRunner demoData(CreditRequestRepository repository, @Value("${credit.demo-data}") boolean enabled) {
        return args -> {
            if (!enabled || repository.count() > 0) return;
            Instant now = Instant.now();
            CreditRequest accepted = CreditRequest.create(1L, new BigDecimal("50000"), 24, Channel.ANGULAR,
                    now.minus(Duration.ofDays(40)));
            accepted.decide(RequestStatus.ACCEPTED, "Revenus suffisants", "conseiller", now.minus(Duration.ofDays(38)));
            CreditRequest rejected = CreditRequest.create(2L, new BigDecimal("300000"), 12, Channel.ANGULAR,
                    now.minus(Duration.ofDays(10)));
            rejected.decide(RequestStatus.REJECTED, "Mensualité trop élevée", "conseiller", now.minus(Duration.ofDays(9)));
            CreditRequest pending = CreditRequest.create(3L, new BigDecimal("80000"), 36, Channel.ANGULAR,
                    now.minus(Duration.ofDays(1)));
            repository.saveAll(List.of(accepted, rejected, pending));
        };
    }
}
