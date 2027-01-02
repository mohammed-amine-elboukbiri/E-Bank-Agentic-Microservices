package mundia.amine.ebankservice.controller;

import mundia.amine.ebankservice.dto.AccountMonthlyOperations;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.security.AuthenticatedUser;
import mundia.amine.ebankservice.service.EbankService;
import mundia.amine.ebankservice.service.OperationService;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
public class EbankRestController {
    private final EbankService ebankService;
    private final OperationService operationService;

    public EbankRestController(EbankService ebankService, OperationService operationService) {
        this.ebankService = ebankService;
        this.operationService = operationService;
    }

    @GetMapping("/accounts")
    public List<BankAccount> getAllBankAccounts() {
        // Un client ne voit que ses comptes ; le conseiller voit tous les comptes
        if (AuthenticatedUser.isClientOnly()) return ebankService.getBankAccountsByCustomer(AuthenticatedUser.customerId());
        return ebankService.getAllBankAccounts();
    }

    @GetMapping("/accounts/customer/{customerId}")
    public List<BankAccount> getBankAccountsByCustomer(@PathVariable Long customerId) {
        AuthenticatedUser.checkCustomer(customerId);
        return ebankService.getBankAccountsByCustomer(customerId);
    }

    @GetMapping("/accounts/monthly-operations")
    public List<AccountMonthlyOperations> getMonthlyOperations(@RequestParam String month) {
        try {
            return operationService.getMonthlyOperations(YearMonth.parse(month));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Mois invalide, format attendu : AAAA-MM");
        }
    }

    @GetMapping("/accounts/{id}")
    public BankAccount findBankAccountById(@PathVariable String id) {
        BankAccount account = ebankService.findBankAccountById(id);
        AuthenticatedUser.checkCustomer(account.getCustomerId());
        return account;
    }

    @PostMapping("/accounts")
    public BankAccount saveBankAccount(@RequestBody BankAccount bankAccount) {
        return ebankService.saveBankAccount(bankAccount);
    }
}
