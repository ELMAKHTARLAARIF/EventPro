package com.eventpro.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.*;

@Entity
@Table(name = "clients")
@Getter @Setter @NoArgsConstructor @SuperBuilder
public class Client extends User {
    private String telephone;

@OneToMany(mappedBy = "client")
private List<Reservation> reservations = new ArrayList<>();

}
