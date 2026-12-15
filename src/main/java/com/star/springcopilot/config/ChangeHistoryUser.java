package com.star.springcopilot.config;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

/**
 * Tells PostgreSQL who is signed in at the start of every transaction that can change data, so change_history
 * records the person (app_user). The setting ends with the transaction, so it never leaks to the next request.
 */
@Component
@RequiredArgsConstructor
class ChangeHistoryUser implements TransactionExecutionListener {

    private final JdbcTemplate jdbc;

    @Override
    public void afterBegin(TransactionExecution transaction, Throwable beginFailure) {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        if (beginFailure == null && !transaction.isReadOnly() && user != null && !(user instanceof AnonymousAuthenticationToken)) {
            jdbc.queryForObject("SELECT set_config('app.user', ?, true)", String.class, user.getName());
        }
    }
}
