package com.cabpool.account;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AccountService implements UserDetailsService {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    public AccountService(JdbcTemplate jdbc, PasswordEncoder passwords) { this.jdbc=jdbc; this.passwords=passwords; }

    public void register(String name, String email, String password) {
        name=validName(name); email=normalizeEmail(email);
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length()>254)
            throw new IllegalArgumentException("Enter a valid email address.");
        if (password==null || password.length()<10 || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Use a password of at least 10 characters, at most 72 UTF-8 bytes.");
        try { jdbc.update("insert into users(name,email,password_hash) values (?,?,?)",name,email,passwords.encode(password)); }
        catch (DuplicateKeyException error) { throw new IllegalArgumentException("An account with this email already exists."); }
    }
    @Override public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return jdbc.query("select email,password_hash,role from users where email=?", (rs,row)->
            User.withUsername(rs.getString("email")).password(rs.getString("password_hash")).roles(rs.getString("role")).build(),
            normalizeEmail(email)).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Invalid email or password"));
    }
    public Account current() {
        Authentication auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser"))
            throw new org.springframework.security.access.AccessDeniedException("Sign in to continue.");
        return findByEmail(auth.getName());
    }
    public Account findByEmail(String email) {
        return jdbc.query("select id,name,email from users where email=?", (rs,row)->
                new Account(rs.getLong("id"),rs.getString("name"),rs.getString("email")),normalizeEmail(email))
                .stream().findFirst().orElseThrow(()->new IllegalArgumentException("Account not found."));
    }
    public void updateName(String name) { jdbc.update("update users set name=? where id=?",validName(name),current().id()); }
    private String validName(String name) {
        if(name==null || name.isBlank() || name.trim().length()>80) throw new IllegalArgumentException("Enter your name (1–80 characters).");
        return name.trim();
    }
    public static String normalizeEmail(String email) { return email==null ? "" : email.trim().toLowerCase(Locale.ROOT); }
}
