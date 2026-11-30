package exam.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

public record ReadModels(JdbcTemplate jdbc, ObjectMapper mapper) {
    public void save(String kind, String id, Object value) {
        try {
            String json = mapper.writeValueAsString(value);
            jdbc.update("""
                INSERT INTO read_model(kind, id, payload) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE payload = ?
                """, kind, id, json, json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Projection impossible à sérialiser", e);
        }
    }

    public <T> List<T> list(String kind, Class<T> type) {
        return jdbc.query("SELECT payload FROM read_model WHERE kind = ? ORDER BY id",
                (row, index) -> decode(row.getString(1), type), kind);
    }

    public <T> T get(String kind, String id, Class<T> type) {
        return jdbc.query("SELECT payload FROM read_model WHERE kind = ? AND id = ?",
                (row, index) -> decode(row.getString(1), type), kind, id)
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private <T> T decode(String value, Class<T> type) {
        try {
            return mapper.readValue(value, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Projection illisible", e);
        }
    }
}
