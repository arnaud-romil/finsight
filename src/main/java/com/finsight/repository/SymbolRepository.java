package com.finsight.repository;

import com.finsight.model.Symbol;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class SymbolRepository {

    private final JdbcTemplate jdbcTemplate;

    public SymbolRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Symbol> findAll() {
        String sql = "SELECT id, code, name, country, exchange, currency, type, isin FROM symbol ORDER BY code ASC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> new Symbol(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("country"),
                rs.getString("exchange"),
                rs.getString("currency"),
                rs.getString("type"),
                rs.getString("isin")));
    }

    public List<Symbol> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        String placeholders = String.join(", ", Collections.nCopies(ids.size(), "?"));
        String sql = "SELECT id, code, name, country, exchange, currency, type, isin "
                + "FROM symbol WHERE id IN (" + placeholders + ") ORDER BY code ASC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> new Symbol(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("country"),
                rs.getString("exchange"),
                rs.getString("currency"),
                rs.getString("type"),
                rs.getString("isin")), ids.toArray());
    }

    public Optional<Symbol> findByCode(String code) {
        String sql = "SELECT id, code, name, country, exchange, currency, type, isin FROM symbol WHERE code = ?";
        List<Symbol> matches = jdbcTemplate.query(sql, (rs, rowNum) -> mapSymbol(rs), code);
        return matches.stream().findFirst();
    }

    public Optional<Symbol> findByIsin(String isin) {
        String sql = "SELECT id, code, name, country, exchange, currency, type, isin FROM symbol WHERE isin = ?";
        List<Symbol> matches = jdbcTemplate.query(sql, (rs, rowNum) -> mapSymbol(rs), isin);
        return matches.stream().findFirst();
    }

    public Symbol save(Symbol symbol) {
        String sql = "INSERT INTO symbol (code, name, country, exchange, currency, type, isin) VALUES (?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, symbol.code());
            statement.setString(2, symbol.name());
            statement.setString(3, symbol.country());
            statement.setString(4, symbol.exchange());
            statement.setString(5, symbol.currency());
            statement.setString(6, symbol.type());
            statement.setString(7, symbol.isin());
            return statement;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("Could not obtain generated symbol id.");
        }

        return new Symbol(
                generatedId.longValue(),
                symbol.code(),
                symbol.name(),
                symbol.country(),
                symbol.exchange(),
                symbol.currency(),
                symbol.type(),
                symbol.isin());
    }

    private Symbol mapSymbol(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Symbol(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("country"),
                rs.getString("exchange"),
                rs.getString("currency"),
                rs.getString("type"),
                rs.getString("isin"));
    }
}
