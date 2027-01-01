package mundia.amine.creditservice.repository;

import mundia.amine.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    Optional<TelegramLink> findByChatId(String chatId);

    Optional<TelegramLink> findByCode(String code);
}
