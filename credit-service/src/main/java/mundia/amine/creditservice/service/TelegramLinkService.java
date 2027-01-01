package mundia.amine.creditservice.service;

import mundia.amine.creditservice.dto.TelegramLinkView;
import mundia.amine.creditservice.entities.TelegramLink;
import mundia.amine.creditservice.exception.TelegramLinkException;
import mundia.amine.creditservice.repository.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Collectors;

/** Le client cree un code dans Angular, puis l'envoie au chatbot : c'est ce qui prouve son identite. */
@Service
public class TelegramLinkService {

    // Sans 0, O, 1 ni I, faciles a confondre
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration CODE_VALIDITY = Duration.ofMinutes(10);

    private final TelegramLinkRepository repository;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(TelegramLinkRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TelegramLinkView createCode(Long customerId) {
        TelegramLink link = repository.findById(customerId).orElseGet(() -> new TelegramLink(customerId));
        link.setCode(random.ints(8, 0, CODE_CHARS.length())
                .mapToObj(i -> String.valueOf(CODE_CHARS.charAt(i))).collect(Collectors.joining()));
        link.setCodeExpiresAt(Instant.now().plus(CODE_VALIDITY));
        return toView(repository.save(link));
    }

    public TelegramLinkView find(Long customerId) {
        return repository.findById(customerId).map(this::toView)
                .orElseGet(() -> new TelegramLinkView(false, null, null));
    }

    @Transactional
    public void link(String chatId, String code) {
        TelegramLink link = repository.findByCode(code.trim().toUpperCase())
                .filter(l -> l.getCodeExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new TelegramLinkException("Code invalide ou expiré"));
        // Une conversation Telegram n'est rattachee qu'a un seul client
        repository.findByChatId(chatId).filter(other -> !other.getCustomerId().equals(link.getCustomerId()))
                .ifPresent(other -> {
                    other.setChatId(null);
                    repository.saveAndFlush(other);
                });
        link.setChatId(chatId);
        link.setCode(null);
        link.setCodeExpiresAt(null);
        repository.save(link);
    }

    public Long getCustomerId(String chatId) {
        return repository.findByChatId(chatId).map(TelegramLink::getCustomerId)
                .orElseThrow(() -> new TelegramLinkException(
                        "Compte Telegram non associé : créez un code dans l'espace client E-Bank, puis envoyez-le ici"));
    }

    private TelegramLinkView toView(TelegramLink link) {
        boolean validCode = link.getCode() != null && link.getCodeExpiresAt().isAfter(Instant.now());
        return new TelegramLinkView(link.getChatId() != null,
                validCode ? link.getCode() : null, validCode ? link.getCodeExpiresAt() : null);
    }
}
