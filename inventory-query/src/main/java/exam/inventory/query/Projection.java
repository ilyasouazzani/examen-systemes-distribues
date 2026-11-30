package exam.inventory.query;

import exam.inventory.contract.Messages.*;
import exam.common.ReadModels;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@ProcessingGroup("inventory-read")
class Projection {
    private final ReadModels readModels;

    Projection(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.readModels = new ReadModels(jdbc, mapper);
    }

    @EventHandler
    void on(CategorySaved event) {
        readModels.save("category", event.value().id(), event.value());
    }

    @EventHandler
    void on(ProductSaved event) {
        readModels.save("product", event.value().id(), event.value());
    }
}
