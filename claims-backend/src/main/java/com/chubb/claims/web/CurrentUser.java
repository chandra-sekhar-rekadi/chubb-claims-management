package com.chubb.claims.web;

import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.repo.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Resolves the JWT username (request attribute) to the user row. */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) { this.users = users; }

    public UserAccount of(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }
}
