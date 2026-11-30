package exam.order.command;

import exam.inventory.contract.Messages.Product;
import exam.inventory.contract.Messages.State;
import exam.order.contract.Messages.*;
import static exam.common.Checks.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/orders")
class CommandApi {
    private final CommandGateway commands;
    private final RestClient customers;
    private final RestClient inventory;

    CommandApi(CommandGateway commands, RestClient.Builder builder,
               @Value("${CUSTOMER_QUERY_URL:http://localhost:8081}") String customerUrl,
               @Value("${INVENTORY_QUERY_URL:http://localhost:8082}") String inventoryUrl) {
        this.commands = commands;
        customers = builder.clone().baseUrl(customerUrl).build();
        inventory = builder.clone().baseUrl(inventoryUrl).build();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> create(@RequestBody NewOrder body) {
        String customerId = id(body.customerId());
        String address = text(body.adresseLivraison(), "Adresse de livraison");
        if (body.lignes() == null || body.lignes().isEmpty() || body.dateLivraison() == null) {
            throw new IllegalArgumentException("Lignes et date de livraison requises");
        }
        lookup(customers, "/api/customers/{id}", customerId, exam.customer.contract.Messages.Customer.class);

        var seen = new HashSet<String>();
        var lines = new ArrayList<Line>();
        for (NewLine input : body.lignes()) {
            if (input == null) throw new IllegalArgumentException("Ligne invalide");
            String productId = id(input.productId());
            BigDecimal discount = input.remise() == null ? BigDecimal.ZERO : input.remise();
            if (!seen.add(productId) || input.quantite() < 1 || discount.scale() > 4 ||
                    discount.signum() < 0 || discount.compareTo(BigDecimal.ONE) > 0) {
                throw new IllegalArgumentException("Quantité, remise ou doublon de produit invalide");
            }
            Product product = lookup(inventory, "/api/products/{id}", productId, Product.class);
            if (product.etat() != State.DISPONIBLE || input.quantite() > product.stock()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuffisant");
            }
            lines.add(new Line(UUID.randomUUID().toString(), product.id(), input.quantite(), product.prix(), discount));
        }

        String id = UUID.randomUUID().toString();
        return commands.send(new Create(id, customerId, Instant.now(), body.dateLivraison(), address, lines))
                .thenApply(result -> new Receipt(id));
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> changeStatus(@PathVariable String id, @RequestBody StatusUpdate body) {
        if (body.status() == null) throw new IllegalArgumentException("Statut requis");
        return commands.send(new ChangeStatus(id(id), body.status())).thenApply(result -> new Receipt(id));
    }

    private <T> T lookup(RestClient client, String path, String id, Class<T> type) {
        try {
            T value = client.get().uri(path, id).retrieve().body(type);
            if (value == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            return value;
        } catch (HttpClientErrorException.NotFound error) {
            throw new IllegalArgumentException("Référence inconnue ou en cours de projection");
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service métier indisponible");
        }
    }

    record NewOrder(String customerId, LocalDate dateLivraison, String adresseLivraison, List<NewLine> lignes) {}
    record NewLine(String productId, int quantite, BigDecimal remise) {}
    record StatusUpdate(Status status) {}
    record Receipt(String id) {}
}
