package com.firdauscollective.backend.models;
import jakarta.persistence.Entity;

import java.util.Date;

@Entity
public class Category {
    private int id;
    private String name;
    private Date created_at;
    private Date updated_at;
}
