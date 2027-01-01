package mundia.amine.relevesservice.batch;

import mundia.amine.relevesservice.dto.AccountMonthlyOperationsDto;
import mundia.amine.relevesservice.dto.CustomerDto;
import mundia.amine.relevesservice.dto.OperationDto;
import mundia.amine.relevesservice.entities.MonthlyStatement;
import mundia.amine.relevesservice.entities.StatementLine;
import mundia.amine.relevesservice.exception.UpstreamServiceException;
import mundia.amine.relevesservice.feign.CustomerRestClient;
import mundia.amine.relevesservice.feign.EbankRestClient;
import mundia.amine.relevesservice.repository.MonthlyStatementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Configuration
public class MonthlyStatementBatchConfig {

    private static final Logger log = LoggerFactory.getLogger(MonthlyStatementBatchConfig.class);

    @Bean
    @StepScope
    public ItemReader<AccountMonthlyOperationsDto> monthlyOperationsReader(
            EbankRestClient ebankRestClient,
            @Value("#{jobParameters['month']}") String month) {
        List<AccountMonthlyOperationsDto> data;
        try {
            List<AccountMonthlyOperationsDto> fetched = ebankRestClient.getMonthlyOperations(month);
            data = fetched == null ? List.of() : fetched.stream()
                    .filter(a -> a.operations() != null && !a.operations().isEmpty())
                    .toList();
        } catch (Exception e) {
            throw new UpstreamServiceException("Impossible de récupérer les opérations depuis ebank-service : " + e.getMessage(), e);
        }
        Iterator<AccountMonthlyOperationsDto> iterator = data.iterator();
        return () -> iterator.hasNext() ? iterator.next() : null;
    }

    @Bean
    @StepScope
    public ItemProcessor<AccountMonthlyOperationsDto, MonthlyStatement> monthlyStatementProcessor(
            CustomerRestClient customerRestClient,
            @Value("#{jobParameters['month']}") String month) {
        return account -> {
            List<OperationDto> sorted = account.operations().stream()
                    .sorted(Comparator.comparing(OperationDto::date).thenComparing(OperationDto::id))
                    .toList();

            OperationDto first = sorted.getFirst();
            OperationDto last = sorted.getLast();

            BigDecimal openingBalance = "CREDIT".equalsIgnoreCase(first.type())
                    ? first.balanceAfter().subtract(first.amount())
                    : first.balanceAfter().add(first.amount());

            BigDecimal totalCredits = BigDecimal.ZERO;
            BigDecimal totalDebits = BigDecimal.ZERO;
            List<StatementLine> lines = new ArrayList<>(sorted.size());

            for (OperationDto op : sorted) {
                BigDecimal amount = scale(op.amount());
                if ("CREDIT".equalsIgnoreCase(op.type())) {
                    totalCredits = totalCredits.add(amount);
                } else {
                    totalDebits = totalDebits.add(amount);
                }
                lines.add(StatementLine.builder()
                        .operationId(op.id())
                        .operationDate(op.date())
                        .type(op.type())
                        .amount(amount)
                        .balanceAfter(scale(op.balanceAfter()))
                        .description(op.description())
                        .build());
            }

            MonthlyStatement statement = MonthlyStatement.builder()
                    .accountId(account.accountId())
                    .customerId(account.customerId())
                    .customerName(resolveCustomerName(customerRestClient, account.customerId()))
                    .accountType(account.accountType() == null ? "Bank Account" : account.accountType())
                    .statementMonth(month)
                    .openingBalance(scale(openingBalance))
                    .totalCredits(scale(totalCredits))
                    .totalDebits(scale(totalDebits))
                    .closingBalance(scale(last.balanceAfter()))
                    .operationCount(sorted.size())
                    .generatedAt(Instant.now())
                    .build();
            statement.replaceLines(lines);
            return statement;
        };
    }

    @Bean
    public ItemWriter<MonthlyStatement> monthlyStatementWriter(MonthlyStatementRepository repository) {
        return chunk -> {
            for (MonthlyStatement incoming : chunk) {
                Optional<MonthlyStatement> existingOpt = repository
                        .findByAccountIdAndStatementMonth(incoming.getAccountId(), incoming.getStatementMonth());
                if (existingOpt.isPresent()) {
                    MonthlyStatement existing = existingOpt.get();
                    existing.setCustomerId(incoming.getCustomerId());
                    existing.setCustomerName(incoming.getCustomerName());
                    existing.setAccountType(incoming.getAccountType());
                    existing.setOpeningBalance(incoming.getOpeningBalance());
                    existing.setTotalCredits(incoming.getTotalCredits());
                    existing.setTotalDebits(incoming.getTotalDebits());
                    existing.setClosingBalance(incoming.getClosingBalance());
                    existing.setOperationCount(incoming.getOperationCount());
                    existing.setGeneratedAt(incoming.getGeneratedAt());
                    existing.replaceLines(new ArrayList<>(incoming.getLines()));
                    repository.save(existing);
                } else {
                    repository.save(incoming);
                }
            }
        };
    }

    @Bean
    public Step generateMonthlyStatementsStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            ItemReader<AccountMonthlyOperationsDto> monthlyOperationsReader,
            ItemProcessor<AccountMonthlyOperationsDto, MonthlyStatement> monthlyStatementProcessor,
            ItemWriter<MonthlyStatement> monthlyStatementWriter) {
        return new StepBuilder("generateMonthlyStatementsStep", jobRepository)
                .<AccountMonthlyOperationsDto, MonthlyStatement>chunk(10)
                .transactionManager(transactionManager)
                .reader(monthlyOperationsReader)
                .processor(monthlyStatementProcessor)
                .writer(monthlyStatementWriter)
                .build();
    }

    @Bean
    public Job monthlyStatementJob(JobRepository jobRepository, Step generateMonthlyStatementsStep) {
        return new JobBuilder("monthlyStatementJob", jobRepository)
                .start(generateMonthlyStatementsStep)
                .build();
    }

    private String resolveCustomerName(CustomerRestClient client, Long customerId) {
        try {
            CustomerDto customer = client.getCustomerById(customerId);
            if (customer != null && customer.name() != null && !customer.name().isBlank()) {
                return customer.name();
            }
        } catch (Exception e) {
            log.warn("Impossible de récupérer le nom du client {} : {}", customerId, e.getMessage());
        }
        return "Client #" + customerId;
    }

    private BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
