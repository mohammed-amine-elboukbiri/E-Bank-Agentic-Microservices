package mundia.amine.ebankservice.kafka;

import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.repository.OperationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Publie les operations deja enregistrees en base. Si Kafka est indisponible, l'operation bancaire
 * reste valide et son evenement est renvoye plus tard, dans le meme ordre.
 */
@Component
public class OperationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OperationEventPublisher.class);

    private final OperationRepository operationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public OperationEventPublisher(OperationRepository operationRepository, KafkaTemplate<String, Object> kafkaTemplate,
                                   @Value("${ebank.kafka.operations-topic}") String topic) {
        this.operationRepository = operationRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Scheduled(initialDelayString = "${ebank.kafka.publish-delay-ms}", fixedDelayString = "${ebank.kafka.publish-delay-ms}")
    public void publishPendingOperations() {
        for (Operation operation : operationRepository.findTop100ByPublishedFalseOrderById()) {
            try {
                // La cle est le compte : ses evenements restent dans l'ordre
                kafkaTemplate.send(topic, operation.getAccountId(), OperationEvent.from(operation))
                        .get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Kafka indisponible, l'operation {} sera publiee plus tard : {}",
                        operation.getId(), e.getMessage());
                return;
            }
            operation.setPublished(true);
            operationRepository.save(operation);
        }
    }
}
