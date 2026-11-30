package exam.common;

import java.math.BigDecimal;
import java.util.UUID;

public final class Checks {
    private Checks() {}

    public static String text(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " requis");
        return value.strip();
    }

    public static String id(String value) {
        return UUID.fromString(text(value, "Identifiant")).toString();
    }

    public static BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.scale() > 2 || value.precision() > 12) {
            throw new IllegalArgumentException("Prix invalide");
        }
        return value;
    }
}
