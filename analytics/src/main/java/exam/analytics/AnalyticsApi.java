package exam.analytics;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class AnalyticsApi {
    private final StreamsBuilderFactoryBean streams;

    AnalyticsApi(StreamsBuilderFactoryBean streams) {
        this.streams = streams;
    }

    @GetMapping("/api/analytics/orders")
    List<Metric> latest() {
        var runtime = streams.getKafkaStreams();
        if (runtime == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        try {
            var store = runtime.store(StoreQueryParameters.fromNameAndType(
                    OrderAnalytics.STORE, QueryableStoreTypes.<String, String>windowStore()));
            var results = new ArrayList<Metric>();
            try (var windows = store.backwardFetch("orders", Instant.EPOCH, Instant.now())) {
                while (windows.hasNext() && results.size() < 12) {
                    var window = windows.next();
                    var value = window.value.split("\\|");
                    Instant start = Instant.ofEpochMilli(window.key);
                    results.add(new Metric(start, start.plus(OrderAnalytics.WINDOW),
                            Long.parseLong(value[0]), new BigDecimal(value[1])));
                }
            }
            Collections.reverse(results);
            return results;
        } catch (InvalidStateStoreException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Calcul en cours d’initialisation");
        }
    }

    record Metric(Instant start, Instant end, long count, BigDecimal total) {}
}
