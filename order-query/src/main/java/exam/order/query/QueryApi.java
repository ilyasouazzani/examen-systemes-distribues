package exam.order.query;

import exam.order.contract.Messages.*;
import exam.common.ReadModels;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

@RestController
@RequestMapping("/api")
class QueryApi {
    private final ReadModels readModels;

    QueryApi(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.readModels = new ReadModels(jdbc, mapper);
    }

    @GetMapping("/orders")
    List<Order> listOrder() {
        return readModels.list("order", Order.class);
    }

    @GetMapping("/orders/{id}")
    Order getOrder(@PathVariable String id) {
        return readModels.get("order", id, Order.class);
    }
}
