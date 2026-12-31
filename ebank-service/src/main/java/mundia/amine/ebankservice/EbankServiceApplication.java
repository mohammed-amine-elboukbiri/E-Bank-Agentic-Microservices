package mundia.amine.ebankservice;

import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.entities.OperationType;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import mundia.amine.ebankservice.service.EbankService;
import mundia.amine.ebankservice.service.OperationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    // Donnees fictives, creees uniquement si la base est vide
    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService, OperationService operationService,
                                        BankAccountRepository bankAccountRepository) {
        return args -> {
            if (bankAccountRepository.count() > 0) return;
            Instant now = Instant.now();
            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    BankAccount account = ebankService.saveBankAccount(BankAccount.builder()
                            .type(j % 2 == 0 ? "Current Account" : "Saving Account")
                            .balance(BigDecimal.valueOf(5000L * (j + 1)))
                            .customerId((long) i)
                            .build());
                    // Deux mois passes et aujourd'hui, pour alimenter les statistiques et les releves
                    for (int daysAgo : new int[]{60, 30, 0}) {
                        Instant date = now.minus(daysAgo, ChronoUnit.DAYS);
                        operationService.saveOperation(account.getId(), new OperationRequest(
                                OperationType.CREDIT, BigDecimal.valueOf(1000L * i + 100L * j), "Virement reçu"), date);
                        operationService.saveOperation(account.getId(), new OperationRequest(
                                OperationType.DEBIT, BigDecimal.valueOf(250L + 50L * j), "Paiement par carte"), date);
                    }
                }
            }
        };
    }
}
