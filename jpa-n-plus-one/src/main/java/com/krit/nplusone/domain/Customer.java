package com.krit.nplusone.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    private Long id;

    private String fullName;
    private String email;
    private String tier;

    protected Customer() { }   // JPA needs a no-arg constructor

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getTier() { return tier; }
}