package mundia.amine.relevesservice.service;

import mundia.amine.relevesservice.dto.StatementGenerationResult;
import mundia.amine.relevesservice.exception.UpstreamServiceException;
import mundia.amine.relevesservice.repository.MonthlyStatementRepository;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@Service
public class StatementJobService {

    private final JobOperator jobOperator;
    private final Job monthlyStatementJob;
    private final MonthlyStatementRepository repository;

    public StatementJobService(JobOperator jobOperator,
                               Job monthlyStatementJob,
                               MonthlyStatementRepository repository) {
        this.jobOperator = jobOperator;
        this.monthlyStatementJob = monthlyStatementJob;
        this.repository = repository;
    }

    public StatementGenerationResult generate(String month) {
        YearMonth parsedMonth = parseMonth(month);
        String normalizedMonth = parsedMonth.toString();

        JobParameters params = new JobParametersBuilder()
                .addString("month", normalizedMonth)
                .addLong("runAt", System.currentTimeMillis())
                .toJobParameters();
        try {
            JobExecution execution = jobOperator.start(monthlyStatementJob, params);
            if (execution.getStatus() != BatchStatus.COMPLETED) {
                throw new UpstreamServiceException("Échec de la génération des relevés pour " + normalizedMonth
                        + " (statut : " + execution.getStatus() + ")", null);
            }
            int count = (int) repository.countByStatementMonth(normalizedMonth);
            return new StatementGenerationResult(normalizedMonth, execution.getStatus().name(), count, Instant.now());
        } catch (UpstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new UpstreamServiceException("Erreur lors de l'exécution du job Spring Batch : " + e.getMessage(), e);
        }
    }

    public YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            throw new IllegalArgumentException("Le paramètre month est obligatoire (format attendu : AAAA-MM)");
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Mois invalide, format attendu : AAAA-MM");
        }
    }
}
