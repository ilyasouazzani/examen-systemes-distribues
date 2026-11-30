package exam.order.command;

import exam.order.contract.Messages.*;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.List;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
class OrderAggregate {
    @AggregateIdentifier
    private String id;
    private Order order;

    protected OrderAggregate() {}

    @CommandHandler
    OrderAggregate(Create command) {
        if (command.lignes().isEmpty() || command.dateLivraison() == null ||
                command.dateLivraison().isBefore(command.dateCommande().atZone(ZoneOffset.UTC).toLocalDate())) {
            throw new IllegalArgumentException("Lignes requises et date de livraison invalide");
        }
        BigDecimal total = command.lignes().stream().map(Line::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        apply(new OrderCreated(new Order(command.id(), command.customerId(), command.dateCommande(),
                command.dateLivraison(), command.adresseLivraison(), Status.CREEE, List.copyOf(command.lignes()),
                total)));
    }

    @CommandHandler
    void handle(ChangeStatus command) {
        Status next = command.status();
        boolean allowed = switch (order.statut()) {
            case CREEE -> next == Status.ACTIVEE || next == Status.ABANDONNEE;
            case ACTIVEE -> next == Status.EN_PREPARATION || next == Status.ABANDONNEE;
            case EN_PREPARATION -> next == Status.EXPEDIEE || next == Status.ABANDONNEE;
            case EXPEDIEE -> next == Status.LIVREE;
            case LIVREE, ABANDONNEE -> false;
        };
        if (!allowed) throw new IllegalStateException("Transition interdite");
        apply(new OrderStatusChanged(new Order(id, order.customerId(), order.dateCommande(), order.dateLivraison(),
                order.adresseLivraison(), next, order.lignes(), order.total())));
    }

    @EventSourcingHandler
    void on(OrderCreated event) {
        order = event.value();
        id = order.id();
    }

    @EventSourcingHandler
    void on(OrderStatusChanged event) {
        order = event.value();
    }
}
