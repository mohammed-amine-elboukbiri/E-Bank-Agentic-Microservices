package mundia.amine.ebankservice.service;

import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.entities.OperationType;
import mundia.amine.ebankservice.exception.AccountNotFoundException;
import mundia.amine.ebankservice.exception.InsufficientBalanceException;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import mundia.amine.ebankservice.repository.OperationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class OperationService {

    private final BankAccountRepository bankAccountRepository;
    private final OperationRepository operationRepository;

    public OperationService(BankAccountRepository bankAccountRepository, OperationRepository operationRepository) {
        this.bankAccountRepository = bankAccountRepository;
        this.operationRepository = operationRepository;
    }

    @Transactional
    public Operation saveOperation(String accountId, OperationRequest request, Instant date) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        BigDecimal newBalance = request.type() == OperationType.CREDIT
                ? account.getBalance().add(request.amount())
                : account.getBalance().subtract(request.amount());
        if (request.type() == OperationType.DEBIT && newBalance.signum() < 0) {
            throw new InsufficientBalanceException();
        }

        account.setBalance(newBalance);
        return operationRepository.save(Operation.builder()
                .accountId(accountId)
                .type(request.type())
                .amount(request.amount())
                .balanceAfter(newBalance)
                .description(request.description())
                .date(date)
                .build());
    }

    @Transactional(readOnly = true)
    public List<Operation> getOperations(String accountId) {
        if (!bankAccountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        return operationRepository.findByAccountIdOrderByDateDescIdDesc(accountId);
    }
}
