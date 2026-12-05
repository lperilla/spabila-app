package com.spabila.persistence.postgres;

import jakarta.persistence.*;

@Entity
@Table(name = "site")
class SiteEntity {

    /** Siempre 1: el sitio es único mientras la aplicación sea single-tenant. */
    static final short ID = 1;

    @Id
    Short id = ID;

    @Column(length = 100)
    String name;
}
