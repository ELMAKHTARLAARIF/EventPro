package com.eventpro.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;


@Entity
@Table(name = "administrateurs")
@Getter @Setter @NoArgsConstructor @SuperBuilder
public class Administrateur extends User {

}
