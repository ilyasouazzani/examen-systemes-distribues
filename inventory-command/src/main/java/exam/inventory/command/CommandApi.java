package exam.inventory.command;

import exam.inventory.contract.Messages.*;
import static exam.common.Checks.id;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class CommandApi {
    private final CommandGateway commands;
    private final RestClient catalog;

    CommandApi(CommandGateway commands, RestClient.Builder client,
               @Value("${INVENTORY_QUERY_URL:http://localhost:8082}") String catalogUrl) {
        this.commands = commands;
        this.catalog = client.baseUrl(catalogUrl).build();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> createCategory(@RequestBody CategoryDetails details) {
        String id = UUID.randomUUID().toString();
        return send(id, new CreateCategory(id, details));
    }

    @PatchMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> updateCategory(@PathVariable String id, @RequestBody CategoryDetails details) {
        return send(id, new UpdateCategory(id(id), details));
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> createProduct(@RequestBody ProductDetails details) {
        verifyCategory(details.categoryId());
        String id = UUID.randomUUID().toString();
        return send(id, new CreateProduct(id, details));
    }

    @PatchMapping("/products/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> updateProduct(@PathVariable String id, @RequestBody ProductDetails details) {
        verifyCategory(details.categoryId());
        return send(id, new UpdateProduct(id(id), details));
    }

    private void verifyCategory(String id) {
        try {
            catalog.get().uri("/api/categories/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound error) {
            throw new IllegalArgumentException("Catégorie inconnue ou en cours de projection");
        } catch (ResourceAccessException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalogue indisponible");
        }
    }

    private CompletableFuture<Receipt> send(String id, Object command) {
        return commands.send(command).thenApply(result -> new Receipt(id));
    }

    record Receipt(String id) {}
}
