package mundia.amine.relevesservice.repository;

import mundia.amine.relevesservice.entities.MonthlyStatement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyStatementRepository extends JpaRepository<MonthlyStatement, Long> {
    Optional<MonthlyStatement> findByAccountIdAndStatementMonth(String accountId, String statementMonth);

    List<MonthlyStatement> findByCustomerIdOrderByStatementMonthDescAccountIdAsc(Long customerId);

    List<MonthlyStatement> findByCustomerIdAndStatementMonthOrderByAccountIdAsc(Long customerId, String statementMonth);

    List<MonthlyStatement> findAllByOrderByStatementMonthDescAccountIdAsc();

    List<MonthlyStatement> findByStatementMonthOrderByAccountIdAsc(String statementMonth);

    long countByStatementMonth(String statementMonth);
}
