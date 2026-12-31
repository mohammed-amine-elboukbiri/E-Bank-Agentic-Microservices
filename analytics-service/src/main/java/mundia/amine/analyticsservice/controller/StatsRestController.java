package mundia.amine.analyticsservice.controller;

import mundia.amine.analyticsservice.model.AccountStats;
import mundia.amine.analyticsservice.model.Period;
import mundia.amine.analyticsservice.stream.OperationStatsTopology;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.errors.StreamsNotStartedException;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
public class StatsRestController {

    private final StreamsBuilderFactoryBean factoryBean;

    public StatsRestController(StreamsBuilderFactoryBean factoryBean) {
        this.factoryBean = factoryBean;
    }

    /** Statistiques par compte pour le jour ou le mois qui contient la date donnee. */
    @GetMapping("/stats")
    public List<AccountStats> getStats(@RequestParam(defaultValue = "MONTH") Period period,
                                       @RequestParam LocalDate date) {
        KafkaStreams streams = factoryBean.getKafkaStreams();
        if (streams == null) throw new StreamsNotStartedException("Kafka Streams n'est pas demarre");
        ReadOnlyKeyValueStore<String, AccountStats> store = streams.store(StoreQueryParameters.fromNameAndType(
                OperationStatsTopology.STORE, QueryableStoreTypes.keyValueStore()));

        List<AccountStats> stats = new ArrayList<>();
        try (KeyValueIterator<String, AccountStats> rows =
                     store.prefixScan(period.key(date) + "|", new StringSerializer())) {
            rows.forEachRemaining(row -> stats.add(row.value));
        }
        stats.sort(Comparator.comparing(AccountStats::operationCount).reversed()
                .thenComparing(AccountStats::accountId));
        return stats;
    }

    @ExceptionHandler({InvalidStateStoreException.class, StreamsNotStartedException.class})
    public ProblemDetail handleNotReady() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Les statistiques ne sont pas encore disponibles (Kafka démarre ou est arrêté)");
    }
}
