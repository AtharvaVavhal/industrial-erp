package com.industrialerp.masters.repository;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    public record Account(String username, String passwordHash, String role) {
    }

    private final JdbcClient jdbc;

    AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Account> find(String username) {
        return jdbc.sql("select username, password_hash, role from user_account where username = ?")
                .param(username)
                .query((row, n) -> new Account(row.getString(1), row.getString(2), row.getString(3)))
                .optional();
    }

    public void insert(String username, String passwordHash, String role) {
        jdbc.sql("insert into user_account (username, password_hash, role) values (?, ?, ?)")
                .params(username, passwordHash, role)
                .update();
    }
}
