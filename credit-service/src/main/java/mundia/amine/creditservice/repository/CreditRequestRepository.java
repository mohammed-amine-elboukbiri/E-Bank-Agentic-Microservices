package mundia.amine.creditservice.repository;

import mundia.amine.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findAllByOrderByCreatedAtDescIdDesc();

    List<CreditRequest> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
}
