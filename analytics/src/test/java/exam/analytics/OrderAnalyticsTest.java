package exam.analytics;

import java.time.Instant;
import java.util.Properties;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderAnalyticsTest {
    @Test
    void countsUniqueOrdersAndSeparatesFiveSecondWindows() {
        var builder = new StreamsBuilder();
        new OrderAnalytics().totals(builder);
        var properties = new Properties();
        properties.put("application.id", "analytics-test");
        properties.put("bootstrap.servers", "unused:9092");
        try (var driver = new TopologyTestDriver(builder.build(), properties)) {
            var in = driver.createInputTopic("orders.created", new StringSerializer(), new StringSerializer());
            var out = driver.createOutputTopic("orders.metrics.5s", new StringDeserializer(), new StringDeserializer());
            in.pipeInput("a", "12.40", Instant.ofEpochMilli(1000));
            in.pipeInput("a", "12.40", Instant.ofEpochMilli(1010));
            in.pipeInput("b", "2.60", Instant.ofEpochMilli(4999));
            in.pipeInput("c", "1.00", Instant.ofEpochMilli(5000));
            assertEquals(java.util.Map.of("0", "2|15.00", "5000", "1|1.00"), out.readKeyValuesToMap());
        }
    }
}
