package mundia.amine.ebankservice.repository;

import mundia.amine.ebankservice.entities.Operation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OperationRepository extends JpaRepository<Operation, Long> {
    List<Operation> findByAccountIdOrderByDateDescIdDesc(String accountId);

    List<Operation> findTop100ByPublishedFalseOrderById();
}
