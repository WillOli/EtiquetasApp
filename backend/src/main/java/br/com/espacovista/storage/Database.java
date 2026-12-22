package br.com.espacovista.storage;

import br.com.espacovista.model.LabelModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Banco SQLite local com o cadastro de produtos e o histórico. A sequência de registros continua
 * em arquivo próprio: perder este banco nunca faz um registro ser reutilizado.
 * Uma única conexão; os acessos são serializados por {@link #run}.
 */
public final class Database implements AutoCloseable {
    private static final int SCHEMA_VERSION = 1;

    /** Cardápio que antes ficava fixo no JavaScript. Os prazos são cadastrados pelo responsável. */
    private static final Map<LabelModule, List<String>> INITIAL_PRODUCTS = Map.of(
            LabelModule.VALIDITY, List.of("Isca de Filé", "Roast beef", "Parmê de Filé", "Filé surprise",
                    "Isca de Frango", "Frango grelhado", "Parmê de Frango", "Frango empanado", "Salmão posta",
                    "Hambúrguer salmão 100g", "Hambúrguer salmão 50g", "Hambúrguer 160g", "Hambúrguer 140g",
                    "Hambúrguer 100g", "Hambúrguer 50g", "Hambúrguer frango 100g", "Hambúrguer frango 50g"),
            LabelModule.SIMPLE, List.of("Brownie", "Bolo de coco", "Cheesecake", "Pão de mel", "Chargito",
                    "Surpresa Nutella", "Surpresa Cookie", "Pavê doce de leite", "Mousse Chocolate",
                    "Cookie Nutella", "Cookie Red", "Cookie Tradicional"),
            LabelModule.IMMEDIATE_CONSUMPTION, List.of("Alho poró", "Chips de batata doce",
                    "Crocante de batata doce", "Croutons", "Farofa de bacon", "Farofa crocante", "Molho de ervas",
                    "Molho especial", "Mostarda e mel", "Parmesão", "Suco de laranja"));

    private final Connection connection;

    private Database(String url) {
        Connection opened = null;
        try {
            opened = DriverManager.getConnection(url);
            migrate(opened);
        } catch (SQLException e) {
            if (opened != null) try { opened.close(); } catch (SQLException ignored) { /* A causa original importa mais. */ }
            throw new StorageException("Não foi possível abrir o banco de produtos e histórico (" + url + ").", e);
        }
        connection = opened;
    }

    public static Database open(Path file) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new StorageException("Não foi possível criar a pasta do banco: " + file, e);
        }
        return new Database("jdbc:sqlite:" + file.toAbsolutePath());
    }

    public static Database inMemory() { return new Database("jdbc:sqlite::memory:"); }

    interface Work<T> { T run(Connection connection) throws SQLException; }

    synchronized <T> T run(Work<T> work) {
        try {
            return work.run(connection);
        } catch (SQLException e) {
            throw new StorageException("Falha ao acessar o banco de produtos e histórico.", e);
        }
    }

    @Override public synchronized void close() {
        try { connection.close(); }
        catch (SQLException e) { throw new StorageException("Falha ao fechar o banco.", e); }
    }

    /** Chave de busca sem acentos nem diferença entre maiúsculas e minúsculas. */
    static String searchKey(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static void migrate(Connection db) throws SQLException {
        try (Statement sql = db.createStatement()) {
            int version;
            try (ResultSet row = sql.executeQuery("PRAGMA user_version")) { version = row.next() ? row.getInt(1) : 0; }
            if (version > SCHEMA_VERSION) throw new SQLException("Banco criado por uma versão mais nova do aplicativo.");
            if (version == SCHEMA_VERSION) return;
            db.setAutoCommit(false);
            sql.executeUpdate("""
                    CREATE TABLE product (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        module TEXT NOT NULL,
                        name TEXT NOT NULL,
                        search_key TEXT NOT NULL,
                        shelf_life_days INTEGER,
                        UNIQUE (module, search_key))""");
            sql.executeUpdate("""
                    CREATE TABLE print_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        printed_at TEXT NOT NULL,
                        module TEXT NOT NULL,
                        product TEXT NOT NULL,
                        search_key TEXT NOT NULL,
                        label_type TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        first_registration INTEGER,
                        last_registration INTEGER,
                        sent INTEGER NOT NULL,
                        request_json TEXT NOT NULL)""");
            try (PreparedStatement insert = db.prepareStatement(
                    "INSERT INTO product (module, name, search_key) VALUES (?, ?, ?)")) {
                for (var entry : INITIAL_PRODUCTS.entrySet()) for (String name : entry.getValue()) {
                    insert.setString(1, entry.getKey().name());
                    insert.setString(2, name);
                    insert.setString(3, searchKey(name));
                    insert.executeUpdate();
                }
            }
            sql.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            db.commit();
            db.setAutoCommit(true);
        }
    }
}
