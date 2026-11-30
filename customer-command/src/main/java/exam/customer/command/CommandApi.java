package exam.customer.command;

import exam.customer.contract.Messages.*;
import static exam.common.Checks.id;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/customers")
class CommandApi {
    private final CommandGateway commands;

    CommandApi(CommandGateway commands) {
        this.commands = commands;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> create(@RequestBody CustomerDetails details) {
        String id = UUID.randomUUID().toString();
        return commands.send(new Create(id, details)).thenApply(result -> new Receipt(id));
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CompletableFuture<Receipt> update(@PathVariable String id, @RequestBody CustomerDetails details) {
        return commands.send(new Update(id(id), details)).thenApply(result -> new Receipt(id));
    }

    record Receipt(String id) {}
}
