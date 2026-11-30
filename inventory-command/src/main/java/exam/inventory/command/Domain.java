package exam.inventory.command;

import exam.inventory.contract.Messages.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
class CategoryAggregate {
    @AggregateIdentifier
    private String id;

    protected CategoryAggregate() {}

    @CommandHandler
    CategoryAggregate(CreateCategory command) {
        save(command.id(), command.details());
    }

    @CommandHandler
    void handle(UpdateCategory command) {
        save(id, command.details());
    }

    private void save(String id, CategoryDetails d) {
        apply(new CategorySaved(new Category(id, d.nom(), d.description())));
    }

    @EventSourcingHandler
    void on(CategorySaved event) {
        id = event.value().id();
    }
}

@Aggregate
class ProductAggregate {
    @AggregateIdentifier
    private String id;

    protected ProductAggregate() {}

    @CommandHandler
    ProductAggregate(CreateProduct command) {
        save(command.id(), command.details());
    }

    @CommandHandler
    void handle(UpdateProduct command) {
        save(id, command.details());
    }

    private void save(String id, ProductDetails d) {
        apply(new ProductSaved(new Product(id, d.categoryId(), d.nom(), d.prix(), d.stock(), d.etat())));
    }

    @EventSourcingHandler
    void on(ProductSaved event) {
        id = event.value().id();
    }
}
