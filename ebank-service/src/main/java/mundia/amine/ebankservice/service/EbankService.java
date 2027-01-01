package mundia.amine.ebankservice.service;

import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.exception.AccountNotFoundException;
import mundia.amine.ebankservice.feign.CustomerRestClient;
import mundia.amine.ebankservice.model.Customer;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class EbankService {

    private BankAccountRepository bankAccountRepository;
    private CustomerRestClient customerRestClient;

    public EbankService(BankAccountRepository bankAccountRepository, CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(description = "Get all bank accounts")
    public List<BankAccount> getAllBankAccounts() {
        return bankAccountRepository.findAll();
    }

    public List<BankAccount> getBankAccountsByCustomer(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId);
    }

    @McpTool(description = "Get a bank account by id")
    public BankAccount findBankAccountById(@McpToolParam(description = "the bank account id")String id) {
        BankAccount bankAccount = bankAccountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        bankAccount.setCustomer(
                customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    @McpTool(description = "Save a new bank account")
    public BankAccount saveBankAccount(@McpToolParam(description = "THe bank account to save(balance, type, customerId)")BankAccount bankAccount) {
        try {
            Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId());
            bankAccount.setId(UUID.randomUUID().toString());
            bankAccount.setCreatedAt(new Date());
            if (bankAccount.getBalance() == null) bankAccount.setBalance(BigDecimal.ZERO);
            return bankAccountRepository.save(bankAccount);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }
}
