package mundia.amine.ebankbot.controllers;

import mundia.amine.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatbotController {
    private final EbankAIAgent ebankAIAgent;

    public EbankChatbotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE)
    public String chat(@RequestParam(name = "query", defaultValue = "bonjour") String query,
                       @RequestParam(name = "conversationId", defaultValue = EbankAIAgent.DEFAULT_CONVERSATION_ID) String conversationId,
                       Authentication user) {
        return ebankAIAgent.chat(new Prompt(query), conversationOf(user, conversationId));
    }

    @GetMapping(value = "/chatStream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chatStream(@RequestParam(name = "query", defaultValue = "bonjour") String query,
                                   @RequestParam(name = "conversationId", defaultValue = EbankAIAgent.DEFAULT_CONVERSATION_ID) String conversationId,
                                   Authentication user) {
        return ebankAIAgent.chatStream(new Prompt(query), conversationOf(user, conversationId));
    }

    /** La memoire de conversation est propre a chaque utilisateur connecte : un client ne voit jamais celle d'un autre. */
    private static String conversationOf(Authentication user, String conversationId) {
        return conversationId + "-" + user.getName();
    }
}
