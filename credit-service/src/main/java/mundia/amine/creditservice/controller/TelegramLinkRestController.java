package mundia.amine.creditservice.controller;

import mundia.amine.creditservice.dto.TelegramLinkView;
import mundia.amine.creditservice.security.CurrentUserProvider;
import mundia.amine.creditservice.service.TelegramLinkService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/telegram-link")
public class TelegramLinkRestController {

    private final TelegramLinkService service;
    private final CurrentUserProvider currentUser;

    public TelegramLinkRestController(TelegramLinkService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public TelegramLinkView find() {
        return service.find(currentUser.get().requireClient());
    }

    @PostMapping
    public TelegramLinkView createCode() {
        return service.createCode(currentUser.get().requireClient());
    }
}
