package com.eventpro.entity;

import com.eventpro.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.*;

@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter @Setter @NoArgsConstructor
public abstract class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String motDePasse;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;
    private boolean actif = true;

    private LocalDate dateInscription = LocalDate.now();
}
