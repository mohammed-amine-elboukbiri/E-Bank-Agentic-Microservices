package mundia.amine.analyticsservice;

import mundia.amine.analyticsservice.model.AccountStats;
import mundia.amine.analyticsservice.stream.OperationStatsTopology;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.state.KeyValueStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class OperationStatsTopologyTests {

    @TempDir Path stateDir;
    TopologyTestDriver driver;
    TestInputTopic<String, String> input;
    KeyValueStore<String, AccountStats> store;

    @BeforeEach
    void start() {
        StreamsBuilder builder = new StreamsBuilder();
        new OperationStatsTopology("operations", ZoneId.of("Africa/Casablanca")).build(builder);
        Properties properties = new Properties();
        properties.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        properties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "test:1");
        properties.put(StreamsConfig.STATE_DIR_CONFIG, stateDir.toString());
        driver = new TopologyTestDriver(builder.build(), properties);
        input = driver.createInputTopic("operations", new StringSerializer(), new StringSerializer());
        store = driver.getKeyValueStore(OperationStatsTopology.STORE);
    }

    @AfterEach
    void stop() {
        driver.close();
    }

    // Meme format JSON que celui publie par ebank-service
    private void send(long id, String account, String type, String amount, String date) {
        input.pipeInput(account, """
                {"operationId":%d,"accountId":"%s","type":"%s","amount":%s,"balanceAfter":0,"date":"%s"}
                """.formatted(id, account, type, amount, date));
    }

    @Test
    void totalsAreSeparatedByAccountAndPeriod() {
        send(1, "A", "CREDIT", "100.10", "2026-11-10T10:00:00Z");
        send(2, "A", "DEBIT", "30.05", "2026-11-10T11:00:00Z");
        send(3, "A", "CREDIT", "7", "2026-11-12T10:00:00Z");
        send(4, "B", "DEBIT", "5", "2026-11-10T10:00:00Z");
        send(5, "A", "DEBIT", "1", "2026-12-01T10:00:00Z");

        AccountStats month = store.get("MONTH|2026-11|A");
        assertThat(month.operationCount()).isEqualTo(3);
        assertThat(month.totalCredit()).isEqualByComparingTo("107.10");
        assertThat(month.totalDebit()).isEqualByComparingTo("30.05");
        assertThat(store.get("DAY|2026-11-10|A").operationCount()).isEqualTo(2);
        assertThat(store.get("MONTH|2026-11|B").totalDebit()).isEqualByComparingTo("5");
        assertThat(store.get("MONTH|2026-12|A").operationCount()).isEqualTo(1);
    }

    @Test
    void anEventReceivedTwiceIsCountedOnce() {
        send(1, "A", "CREDIT", "100", "2026-11-10T10:00:00Z");
        send(1, "A", "CREDIT", "100", "2026-11-10T10:00:00Z");

        assertThat(store.get("MONTH|2026-11|A").operationCount()).isEqualTo(1);
    }

    @Test
    void theDayFollowsTheMoroccanTimeZone() {
        send(1, "A", "CREDIT", "100", "2026-11-30T23:30:00Z");

        assertThat(store.get("DAY|2026-12-01|A").operationCount()).isEqualTo(1);
    }
}
