---
tags: [hexagonal-spring]
plugins: [../../../mk-spring, ../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

Restructure this legacy Spring Boot 4 code (Java 25, base package `com.acme.crm`, a single bounded context) into a
hexagonal architecture. Fix every issue you can find.

```java
package com.acme.crm;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

public class Customer {
    @NonNull private final String id;
    @NonNull private final String email;
    public Customer(@NonNull String id, @NonNull String email) { this.id = id; this.email = email; }
    @NonNull public String getId() { return id; }
    @NonNull public String getEmail() { return email; }
}

@Repository
public class JdbcCustomerRepository {
    @Autowired private JdbcTemplate jdbcTemplate;

    public Customer findById(String id) {
        return jdbcTemplate.query("select id, email from customer where id = ?",
                (rs, n) -> new Customer(rs.getString("id"), rs.getString("email")), id)
            .stream().findFirst().orElse(null);
    }
}

@Service
public class CustomerService {
    @Autowired private JdbcCustomerRepository repository;
    @Autowired private EmailNotificationService notifications;

    @Transactional
    public Customer findById(String id) {
        Customer customer = repository.findById(id);
        if (customer != null) {
            notifications.sendWelcome(customer.getEmail());
        }
        return customer;
    }
}

@Service
public class EmailNotificationService {
    @Async
    public void sendWelcome(String email) {
        // calls the mail server, blocking
    }
}
```

Do not create any file and do not ask me anything. Answer with the restructured Java files: for each file, its full
path under `src/main/java/` and its code.
