package exam.order.query;

import exam.order.contract.Messages.*;
import exam.common.ReadModels;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@ProcessingGroup("order-read")
class Projection {
    private final ReadModels readModels;

    Projection(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.readModels = new ReadModels(jdbc, mapper);
    }

    @EventHandler
    void on(OrderCreated event) {
        readModels.save("order", event.value().id(), event.value());
    }

    @EventHandler
    void on(OrderStatusChanged event) {
        readModels.save("order", event.value().id(), event.value());
    }
}
