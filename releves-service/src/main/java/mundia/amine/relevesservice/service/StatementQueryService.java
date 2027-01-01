package mundia.amine.relevesservice.service;

import mundia.amine.relevesservice.entities.MonthlyStatement;
import mundia.amine.relevesservice.exception.ForbiddenException;
import mundia.amine.relevesservice.exception.StatementNotFoundException;
import mundia.amine.relevesservice.repository.MonthlyStatementRepository;
import mundia.amine.relevesservice.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StatementQueryService {

    private final MonthlyStatementRepository repository;
    private final StatementJobService jobService;

    public StatementQueryService(MonthlyStatementRepository repository, StatementJobService jobService) {
        this.repository = repository;
        this.jobService = jobService;
    }

    @Transactional(readOnly = true)
    public List<MonthlyStatement> list(CurrentUser user, String month) {
        String normalizedMonth = (month == null || month.isBlank()) ? null : jobService.parseMonth(month).toString();
        if (user.role() == CurrentUser.Role.CONSEILLER) {
            return normalizedMonth == null
                    ? repository.findAllByOrderByStatementMonthDescAccountIdAsc()
                    : repository.findByStatementMonthOrderByAccountIdAsc(normalizedMonth);
        }
        Long customerId = user.requireClient();
        return normalizedMonth == null
                ? repository.findByCustomerIdOrderByStatementMonthDescAccountIdAsc(customerId)
                : repository.findByCustomerIdAndStatementMonthOrderByAccountIdAsc(customerId, normalizedMonth);
    }

    @Transactional(readOnly = true)
    public MonthlyStatement getAccessible(CurrentUser user, Long id) {
        MonthlyStatement statement = repository.findById(id)
                .orElseThrow(() -> new StatementNotFoundException(id));
        if (user.role() != CurrentUser.Role.CONSEILLER
                && !statement.getCustomerId().equals(user.customerId())) {
            throw new ForbiddenException("Accès interdit au relevé d'un autre client");
        }
        return statement;
    }
}
