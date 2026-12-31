package mundia.amine.ebankservice.controller;

import jakarta.validation.Valid;
import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.service.OperationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/accounts/{accountId}/operations")
public class OperationRestController {

    private final OperationService operationService;

    public OperationRestController(OperationService operationService) {
        this.operationService = operationService;
    }

    @GetMapping
    public List<Operation> getOperations(@PathVariable String accountId) {
        return operationService.getOperations(accountId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Operation saveOperation(@PathVariable String accountId, @Valid @RequestBody OperationRequest request) {
        return operationService.saveOperation(accountId, request, Instant.now());
    }
}
