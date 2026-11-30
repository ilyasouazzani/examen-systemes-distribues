package exam.customer.query;

import exam.customer.contract.Messages.*;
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

    @GetMapping("/customers")
    List<Customer> listCustomer() {
        return readModels.list("customer", Customer.class);
    }

    @GetMapping("/customers/{id}")
    Customer getCustomer(@PathVariable String id) {
        return readModels.get("customer", id, Customer.class);
    }
}
