package exam.inventory.contract;

import java.math.BigDecimal;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import static exam.common.Checks.*;

public final class Messages {
    private Messages() {}

    public enum State { DISPONIBLE, RUPTURE, PRODUCTION, ABANDON }

    public record CategoryDetails(String nom, String description) {
        public CategoryDetails {
            nom = text(nom, "Nom");
            description = text(description, "Description");
        }
    }
    public record ProductDetails(String categoryId, String nom, BigDecimal prix, int stock, State etat) {
        public ProductDetails {
            categoryId = id(categoryId);
            nom = text(nom, "Nom");
            prix = money(prix);
            if (stock < 0 || etat == null || (etat == State.DISPONIBLE && stock == 0)
                    || (etat == State.RUPTURE && stock != 0)) {
                throw new IllegalArgumentException("Stock ou état incohérent");
            }
        }
    }

    public record Category(String id, String nom, String description) {}
    public record Product(String id, String categoryId, String nom, BigDecimal prix, int stock, State etat) {}
    public record CreateCategory(@TargetAggregateIdentifier String id, CategoryDetails details) {}
    public record UpdateCategory(@TargetAggregateIdentifier String id, CategoryDetails details) {}
    public record CreateProduct(@TargetAggregateIdentifier String id, ProductDetails details) {}
    public record UpdateProduct(@TargetAggregateIdentifier String id, ProductDetails details) {}
    public record CategorySaved(Category value) {}
    public record ProductSaved(Product value) {}
}
