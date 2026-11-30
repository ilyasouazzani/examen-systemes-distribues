package exam.inventory.query;

import exam.inventory.contract.Messages.*;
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

    @GetMapping("/categories")
    List<Category> listCategory() {
        return readModels.list("category", Category.class);
    }

    @GetMapping("/categories/{id}")
    Category getCategory(@PathVariable String id) {
        return readModels.get("category", id, Category.class);
    }

    @GetMapping("/products")
    List<Product> listProduct() {
        return readModels.list("product", Product.class);
    }

    @GetMapping("/products/{id}")
    Product getProduct(@PathVariable String id) {
        return readModels.get("product", id, Product.class);
    }
}
