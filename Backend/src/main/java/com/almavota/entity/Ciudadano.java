package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class  Ciudadano extends Usuario {
    @Column(unique = true)
    private String dni;
}
