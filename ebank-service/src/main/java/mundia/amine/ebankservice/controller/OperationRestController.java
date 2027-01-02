package mundia.amine.ebankservice.controller;

import jakarta.validation.Valid;
import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import mundia.amine.ebankservice.security.AuthenticatedUser;
import mundia.amine.ebankservice.service.OperationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/accounts/{accountId}/operations")
public class OperationRestController {

    private final OperationService operationService;
    private final BankAccountRepository accounts;

    public OperationRestController(OperationService operationService, BankAccountRepository accounts) {
        this.operationService = operationService;
        this.accounts = accounts;
    }

    /** Un client n'accede qu'aux operations de ses propres comptes. Un compte inconnu donne 404 plus loin. */
    private void checkOwner(String accountId) {
        accounts.findById(accountId).map(BankAccount::getCustomerId).ifPresent(AuthenticatedUser::checkCustomer);
    }

    @GetMapping
    public List<Operation> getOperations(@PathVariable String accountId) {
        checkOwner(accountId);
        return operationService.getOperations(accountId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Operation saveOperation(@PathVariable String accountId, @Valid @RequestBody OperationRequest request) {
        checkOwner(accountId);
        return operationService.saveOperation(accountId, request, Instant.now());
    }
}
