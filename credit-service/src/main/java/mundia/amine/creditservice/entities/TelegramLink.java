package mundia.amine.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Association entre un client E-Bank et sa conversation Telegram. */
@Entity
@Table(name = "telegram_links")
@Getter @Setter @NoArgsConstructor
public class TelegramLink {
    @Id
    private Long customerId;
    @Column(unique = true)
    private String chatId;
    // Code a usage unique, affiche dans Angular puis envoye au chatbot
    @Column(unique = true)
    private String code;
    private Instant codeExpiresAt;

    public TelegramLink(Long customerId) {
        this.customerId = customerId;
    }
}
