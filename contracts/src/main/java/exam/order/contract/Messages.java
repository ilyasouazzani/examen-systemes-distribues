package exam.order.contract;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class Messages {
    private Messages() {}

    public enum Status { CREEE, ACTIVEE, ABANDONNEE, EN_PREPARATION, EXPEDIEE, LIVREE }

    public record Line(String id, String productId, int quantite, BigDecimal prixUnitaire, BigDecimal remise) {
        public BigDecimal amount() {
            return prixUnitaire.multiply(BigDecimal.valueOf(quantite))
                    .multiply(BigDecimal.ONE.subtract(remise)).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public record Order(String id, String customerId, Instant dateCommande, LocalDate dateLivraison,
                        String adresseLivraison, Status statut, List<Line> lignes, BigDecimal total) {}

    public record Create(@TargetAggregateIdentifier String id, String customerId, Instant dateCommande,
                         LocalDate dateLivraison, String adresseLivraison, List<Line> lignes) {}
    public record ChangeStatus(@TargetAggregateIdentifier String id, Status status) {}
    public record OrderCreated(Order value) {}
    public record OrderStatusChanged(Order value) {}
}
