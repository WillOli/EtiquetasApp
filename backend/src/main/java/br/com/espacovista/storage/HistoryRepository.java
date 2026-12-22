package br.com.espacovista.storage;

import br.com.espacovista.model.LabelModule;
import br.com.espacovista.model.PrintRecord;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.service.PrintHistory;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Histórico persistente dos pedidos de impressão. */
public final class HistoryRepository implements PrintHistory {
    private static final int LIMIT = 100;
    private final Database database;

    public HistoryRepository(Database database) { this.database = database; }

    /** @param printedAt data e hora local, AAAA-MM-DDTHH:mm:ss */
    public record Entry(long id, String printedAt, PrintRecord print) { }

    @Override public void add(PrintRecord record) {
        database.run(db -> {
            try (PreparedStatement sql = db.prepareStatement("""
                    INSERT INTO print_history (printed_at, module, product, search_key, label_type, quantity,
                        first_registration, last_registration, sent, request_json)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
                sql.setString(1, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
                        .format(java.time.format.DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")));
                sql.setString(2, record.module().name());
                sql.setString(3, record.product());
                sql.setString(4, Database.searchKey(record.product()));
                sql.setString(5, record.labelType().name());
                sql.setInt(6, record.quantity());
                sql.setObject(7, record.firstRegistration());
                sql.setObject(8, record.lastRegistration());
                sql.setBoolean(9, record.sent());
                sql.setString(10, record.requestJson());
                return sql.executeUpdate();
            }
        });
    }

    /** Pedidos mais recentes. O texto procura no produto; se for número, também no registro da etiqueta. */
    public List<Entry> search(String text) {
        String term = text == null ? "" : text.trim();
        long registration = term.matches("[0-9]{1,18}") ? Long.parseLong(term) : -1;
        return database.run(db -> {
            List<Entry> entries = new ArrayList<>();
            // instr em vez de LIKE: % e _ digitados pelo operador são texto comum.
            try (PreparedStatement sql = db.prepareStatement("""
                    SELECT id, printed_at, module, product, label_type, quantity,
                           first_registration, last_registration, sent, request_json
                    FROM print_history
                    WHERE instr(search_key, ?) > 0 OR ? BETWEEN first_registration AND last_registration
                    ORDER BY id DESC LIMIT\s""" + LIMIT)) {
                sql.setString(1, Database.searchKey(term));
                sql.setLong(2, registration);
                try (ResultSet row = sql.executeQuery()) {
                    while (row.next()) entries.add(new Entry(row.getLong(1), row.getString(2), new PrintRecord(
                            LabelModule.valueOf(row.getString(3)), row.getString(4),
                            PrintRequest.LabelType.valueOf(row.getString(5)), row.getInt(6),
                            nullableLong(row, 7), nullableLong(row, 8), row.getBoolean(9), row.getString(10))));
                }
            }
            return entries;
        });
    }

    private static Long nullableLong(ResultSet row, int column) throws SQLException {
        long value = row.getLong(column);
        return row.wasNull() ? null : value;
    }
}
