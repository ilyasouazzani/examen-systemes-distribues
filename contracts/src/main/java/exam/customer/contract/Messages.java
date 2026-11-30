package exam.customer.contract;

import org.axonframework.modelling.command.TargetAggregateIdentifier;
import static exam.common.Checks.text;

public final class Messages {
    private Messages() {}

    public record CustomerDetails(String nom, String adresse, String email, String telephone) {
        public CustomerDetails {
            nom = text(nom, "Nom");
            adresse = text(adresse, "Adresse");
            email = text(email, "Email");
            telephone = text(telephone, "Téléphone");
            if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("Email invalide");
            }
        }
    }

    public record Customer(String id, String nom, String adresse, String email, String telephone) {}
    public record Create(@TargetAggregateIdentifier String id, CustomerDetails details) {}
    public record Update(@TargetAggregateIdentifier String id, CustomerDetails details) {}
    public record CustomerSaved(Customer value) {}
}
