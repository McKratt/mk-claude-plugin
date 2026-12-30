package com.example.greetings.persist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity(name = "T_GREETINGS")
public class GreetingJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PK_T_GREETINGS")
    private long id;

    @Column(name = "S_IDENTIFIER", nullable = false, updatable = false)
    private String identifier;

    @Column(name = "S_NAME", nullable = false)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "FK_TYPE", nullable = false)
    private GreetingTypeJpaEntity type;

    @Column(name = "TS_CREATEDAT", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
