package br.com.espacovista.storage;

import br.com.espacovista.model.LabelModule;
import br.com.espacovista.model.Product;
import br.com.espacovista.validation.RequestValidationException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Cadastro de produtos por módulo. */
public final class ProductRepository {
    private final Database database;

    public ProductRepository(Database database) { this.database = database; }

    public List<Product> list() {
        return database.run(db -> {
            List<Product> products = new ArrayList<>();
            try (Statement sql = db.createStatement(); ResultSet row = sql.executeQuery(
                    "SELECT id, module, name, shelf_life_days FROM product ORDER BY module, search_key")) {
                while (row.next()) {
                    // wasNull vale para a última coluna lida: precisa vir logo depois do prazo.
                    int days = row.getInt(4);
                    Integer shelfLifeDays = row.wasNull() ? null : days;
                    products.add(new Product(row.getLong(1), LabelModule.valueOf(row.getString(2)),
                            row.getString(3), shelfLifeDays));
                }
            }
            return products;
        });
    }

    public Product create(LabelModule module, String name, Integer shelfLifeDays) {
        return database.run(db -> {
            rejectDuplicate(db, module, name, 0);
            try (PreparedStatement sql = db.prepareStatement(
                    "INSERT INTO product (module, name, search_key, shelf_life_days) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                fill(sql, module, name, shelfLifeDays);
                sql.executeUpdate();
                try (ResultSet key = sql.getGeneratedKeys()) {
                    key.next();
                    return new Product(key.getLong(1), module, name, shelfLifeDays);
                }
            }
        });
    }

    public Optional<Product> update(long id, LabelModule module, String name, Integer shelfLifeDays) {
        return database.run(db -> {
            rejectDuplicate(db, module, name, id);
            try (PreparedStatement sql = db.prepareStatement(
                    "UPDATE product SET module = ?, name = ?, search_key = ?, shelf_life_days = ? WHERE id = ?")) {
                fill(sql, module, name, shelfLifeDays);
                sql.setLong(5, id);
                return sql.executeUpdate() == 0 ? Optional.empty()
                        : Optional.of(new Product(id, module, name, shelfLifeDays));
            }
        });
    }

    public boolean delete(long id) {
        return database.run(db -> {
            try (PreparedStatement sql = db.prepareStatement("DELETE FROM product WHERE id = ?")) {
                sql.setLong(1, id);
                return sql.executeUpdate() > 0;
            }
        });
    }

    private static void fill(PreparedStatement sql, LabelModule module, String name, Integer days) throws SQLException {
        sql.setString(1, module.name());
        sql.setString(2, name);
        sql.setString(3, Database.searchKey(name));
        if (days == null) sql.setNull(4, Types.INTEGER); else sql.setInt(4, days);
    }

    private static void rejectDuplicate(Connection db, LabelModule module, String name, long ownId) throws SQLException {
        try (PreparedStatement sql = db.prepareStatement(
                "SELECT 1 FROM product WHERE module = ? AND search_key = ? AND id <> ?")) {
            sql.setString(1, module.name());
            sql.setString(2, Database.searchKey(name));
            sql.setLong(3, ownId);
            try (ResultSet row = sql.executeQuery()) {
                if (row.next()) throw new RequestValidationException("Já existe um produto com esse nome neste tipo de etiqueta.");
            }
        }
    }
}
