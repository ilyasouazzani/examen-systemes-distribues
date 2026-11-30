package exam.customer.command;

import exam.customer.contract.Messages.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
class CustomerAggregate {
    @AggregateIdentifier
    private String id;

    protected CustomerAggregate() {}

    @CommandHandler
    CustomerAggregate(Create command) {
        save(command.id(), command.details());
    }

    @CommandHandler
    void handle(Update command) {
        save(id, command.details());
    }

    private void save(String id, CustomerDetails d) {
        apply(new CustomerSaved(new Customer(id, d.nom(), d.adresse(), d.email(), d.telephone())));
    }

    @EventSourcingHandler
    void on(CustomerSaved event) {
        id = event.value().id();
    }
}
