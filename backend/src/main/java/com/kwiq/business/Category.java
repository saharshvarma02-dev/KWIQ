package com.kwiq.business;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="categories")
public class Category {
  @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
  @Column(nullable=false, unique=true) private String name;
  @Column(nullable=false, unique=true) private String slug;
  protected Category(){}
  public Category(String n,String s){name=n;slug=s;}
  public UUID getId(){return id;} public String getName(){return name;} public String getSlug(){return slug;}
}
