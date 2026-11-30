package exam.customer.query;

import exam.customer.contract.Messages.*;
import exam.common.ReadModels;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@ProcessingGroup("customer-read")
class Projection {
    private final ReadModels readModels;

    Projection(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.readModels = new ReadModels(jdbc, mapper);
    }

    @EventHandler
    void on(CustomerSaved event) {
        readModels.save("customer", event.value().id(), event.value());
    }
}
