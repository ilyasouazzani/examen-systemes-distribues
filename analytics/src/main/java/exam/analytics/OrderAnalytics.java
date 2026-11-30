package exam.analytics;

import java.math.BigDecimal;
import java.time.Duration;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.Processor;
import org.apache.kafka.streams.processor.api.ProcessorContext;
import org.apache.kafka.streams.processor.api.Record;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.Stores;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OrderAnalytics {
    static final String SEEN = "order-ids";
    static final String STORE = "orders-five-seconds";
    static final Duration WINDOW = Duration.ofSeconds(5);

    @Bean
    KTable<Windowed<String>, String> totals(StreamsBuilder builder) {
        builder.addStateStore(Stores.keyValueStoreBuilder(
                Stores.persistentKeyValueStore(SEEN), Serdes.String(), Serdes.Long()));

        var totals = builder.stream("orders.created", Consumed.with(Serdes.String(), Serdes.String()))
                .filter((id, total) -> id != null && total != null)
                .process(UniqueOrder::new, SEEN)
                .groupBy((id, total) -> "orders", Grouped.with(Serdes.String(), Serdes.String()))
                .windowedBy(TimeWindows.ofSizeAndGrace(WINDOW, Duration.ofSeconds(10)))
                .aggregate(() -> "0|0", (key, value, previous) -> {
                    String[] fields = previous.split("\\|");
                    long count = Long.parseLong(fields[0]) + 1;
                    BigDecimal total = new BigDecimal(fields[1]).add(new BigDecimal(value));
                    return count + "|" + total.toPlainString();
                }, Materialized.<String, String>as(
                        Stores.persistentWindowStore(STORE, Duration.ofDays(1), WINDOW, false))
                        .withKeySerde(Serdes.String()).withValueSerde(Serdes.String())
                        .withCachingDisabled());
        totals.toStream().map((window, value) -> org.apache.kafka.streams.KeyValue.pair(
                        Long.toString(window.window().start()), value))
                .to("orders.metrics.5s", Produced.with(Serdes.String(), Serdes.String()));
        return totals;
    }

    private static class UniqueOrder implements Processor<String, String, String, String> {
        private ProcessorContext<String, String> context;
        private KeyValueStore<String, Long> seen;

        @Override
        public void init(ProcessorContext<String, String> context) {
            this.context = context;
            seen = context.getStateStore(SEEN);
        }

        @Override
        public void process(Record<String, String> order) {
            if (seen.get(order.key()) == null) {
                seen.put(order.key(), order.timestamp());
                context.forward(order);
            }
        }
    }
}
