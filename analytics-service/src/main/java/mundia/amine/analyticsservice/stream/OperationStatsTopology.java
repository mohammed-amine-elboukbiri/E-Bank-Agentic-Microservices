package mundia.amine.analyticsservice.stream;

import mundia.amine.analyticsservice.model.AccountStats;
import mundia.amine.analyticsservice.model.OperationEvent;
import mundia.amine.analyticsservice.model.Period;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.serializer.JacksonJsonSerde;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;

/** Compte les operations et cumule les debits et credits, par compte, par jour et par mois. */
@Configuration
public class OperationStatsTopology {

    public static final String STORE = "operation-stats";

    private final String topic;
    private final ZoneId zone;

    public OperationStatsTopology(@Value("${analytics.operations-topic}") String topic,
                                  @Value("${analytics.zone}") ZoneId zone) {
        this.topic = topic;
        this.zone = zone;
    }

    // Declare aussi ici : analytics-service peut demarrer avant ebank-service
    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Autowired
    public void build(StreamsBuilder builder) {
        Serde<OperationEvent> eventSerde = new JacksonJsonSerde<>(OperationEvent.class).ignoreTypeHeaders();
        Serde<AccountStats> statsSerde = new JacksonJsonSerde<>(AccountStats.class).ignoreTypeHeaders();

        builder.stream(topic, Consumed.with(Serdes.String(), eventSerde))
                .flatMap((accountId, event) -> {
                    LocalDate date = LocalDate.ofInstant(event.date(), zone);
                    return Arrays.stream(Period.values())
                            .map(period -> KeyValue.pair(period.key(date) + "|" + event.accountId(), event))
                            .toList();
                })
                .groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .aggregate(AccountStats::empty, (key, event, stats) -> stats.add(event),
                        Materialized.<String, AccountStats, KeyValueStore<Bytes, byte[]>>as(STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(statsSerde));
    }
}
