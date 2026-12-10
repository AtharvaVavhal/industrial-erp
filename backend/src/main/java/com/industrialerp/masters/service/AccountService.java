package com.industrialerp.masters.service;

import com.industrialerp.masters.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads login accounts, and creates the first ones from the environment. */
@Service
public class AccountService implements UserDetailsService, ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final Environment environment;

    AccountService(AccountRepository accounts, PasswordEncoder encoder, Environment environment) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.environment = environment;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        var account = accounts.find(username)
                .orElseThrow(() -> new UsernameNotFoundException("No account " + username));
        return User.withUsername(account.username()).password(account.passwordHash()).roles(account.role()).build();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfMissing("ADMIN");
        createIfMissing("VIEWER");
    }

    /** An existing account is never overwritten, so a changed variable does not reset a password. */
    private void createIfMissing(String role) {
        String username = environment.getProperty(role + "_USERNAME", "").strip();
        String password = environment.getProperty(role + "_PASSWORD", "");
        if (username.isEmpty() || password.isEmpty()) {
            if (role.equals("ADMIN")) {
                log.warn("ADMIN_USERNAME / ADMIN_PASSWORD are not set; no administrator account will be created.");
            }
            return;
        }
        if (accounts.find(username).isPresent()) {
            return;
        }
        if (password.length() < 8) {
            throw new IllegalStateException(role + "_PASSWORD must be at least 8 characters.");
        }
        accounts.insert(username, encoder.encode(password), role);
        log.info("Created {} account '{}'.", role, username);
    }
}
