package mundia.amine.creditservice.dto;

import java.time.Instant;

public record TelegramLinkView(boolean linked, String code, Instant codeExpiresAt) {
}
