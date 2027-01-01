package mundia.amine.creditservice.controller;

import mundia.amine.creditservice.dto.*;
import mundia.amine.creditservice.entities.Channel;
import mundia.amine.creditservice.security.*;
import mundia.amine.creditservice.service.CreditRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestRestController {

    private final CreditRequestService service;
    private final CurrentUserProvider currentUser;

    public CreditRequestRestController(CreditRequestService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequestView submit(@RequestBody NewCreditRequest request) {
        return service.submit(currentUser.get().requireClient(), request, Channel.ANGULAR);
    }

    /** Un client voit ses demandes, un conseiller les voit toutes. */
    @GetMapping
    public List<CreditRequestView> findAll() {
        CurrentUser user = currentUser.get();
        return user.role() == CurrentUser.Role.CONSEILLER
                ? service.findAll() : service.findByCustomer(user.requireClient());
    }

    @GetMapping("/{reference}")
    public CreditRequestView findByReference(@PathVariable String reference) {
        return service.findByReference(reference, currentUser.get());
    }

    @PostMapping("/{reference}/decision")
    public CreditRequestView decide(@PathVariable String reference, @RequestBody DecisionRequest decision) {
        CurrentUser user = currentUser.get();
        user.requireAdvisor();
        return service.decide(reference, decision, user.username());
    }

    @GetMapping("/stats")
    public CreditStats stats(@RequestParam(required = false) LocalDate from,
                             @RequestParam(required = false) LocalDate to) {
        currentUser.get().requireAdvisor();
        return service.stats(from, to);
    }
}
