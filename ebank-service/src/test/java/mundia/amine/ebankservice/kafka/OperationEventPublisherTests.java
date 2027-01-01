package mundia.amine.ebankservice.kafka;

import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.entities.OperationType;
import mundia.amine.ebankservice.repository.OperationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OperationEventPublisherTests {

    private final OperationRepository repository = mock();
    private final KafkaTemplate<String, Object> kafkaTemplate = mock();
    private final OperationEventPublisher publisher = new OperationEventPublisher(repository, kafkaTemplate, "topic");
    private final Operation first = operation(1L);
    private final Operation second = operation(2L);

    private static Operation operation(Long id) {
        return Operation.builder().id(id).accountId("compte").type(OperationType.CREDIT)
                .amount(BigDecimal.TEN).balanceAfter(BigDecimal.TEN).date(Instant.now()).build();
    }

    @Test
    void operationsArePublishedOnceConfirmed() {
        when(repository.findTop100ByPublishedFalseOrderById()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(eq("topic"), eq("compte"), any())).thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishPendingOperations();

        assertThat(first.isPublished()).isTrue();
        assertThat(second.isPublished()).isTrue();
    }

    @Test
    void failureKeepsTheOperationAndTheFollowingOnesPending() {
        when(repository.findTop100ByPublishedFalseOrderById()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka arrete")));

        publisher.publishPendingOperations();

        assertThat(first.isPublished()).isFalse();
        verify(kafkaTemplate, times(1)).send(any(), any(), any());
        verify(repository, never()).save(any());
    }
}
