package com.kwiq.business;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity @Table(name="businesses", indexes={@Index(columnList="city"),@Index(columnList="rating")})
public class Business {
  @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
  @Column(nullable=false) private String name;
  @Column(length=2000) private String description;
  @ManyToOne(optional=false, fetch=FetchType.EAGER) private Category category;
  private String city, locality, phone, whatsapp, email;
  private Double latitude, longitude;
  private int yearsInBusiness, reviewCount;
  private Integer startingPrice;   // INR, indicative only; null = not provided
  private Double rating;           // null = no ratings yet
  private boolean verified, suspended, claimed;
  private String source = "DEMO";  // DEMO or OSM
  private String externalId;       // e.g. "node/12345" for OSM imports
  private UUID ownerId;
  private final Instant createdAt = Instant.now();

  public Business(){}
  /** Fictional demo listing. */
  public Business(String name,String desc,Category cat,String city,String loc,String phone,int years,int reviews,double rating,int price,boolean verified,double lat,double lng){
    this.name=name;description=desc;category=cat;this.city=city;locality=loc;this.phone=phone;whatsapp=phone;yearsInBusiness=years;reviewCount=reviews;this.rating=rating;startingPrice=price;this.verified=verified;latitude=lat;longitude=lng; }
  /** Real listing imported from OpenStreetMap: no rating, price or whatsapp is invented. */
  public static Business imported(String name,Category cat,String city,String locality,String phone,String email,double lat,double lng,String externalId){
    Business b=new Business(); b.name=name; b.category=cat; b.city=city; b.locality=locality; b.phone=phone; b.email=email;
    b.latitude=lat; b.longitude=lng; b.source="OSM"; b.externalId=externalId; return b; }
    /** Listing created when a business owner registers. Hidden (suspended) until an admin approves it. */
  public static Business ownerListing(String name,Category cat,String city,String locality,String phone,String email,UUID ownerId){
    Business b=new Business(); b.name=name; b.category=cat; b.city=city; b.locality=locality; b.phone=phone; b.email=email;
    b.ownerId=ownerId; b.source="OWNER"; b.claimed=true; b.suspended=true; return b; }

  public UUID getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public Category getCategory(){return category;}
  public String getCity(){return city;} public String getLocality(){return locality;} public String getPhone(){return phone;} public String getWhatsapp(){return whatsapp;} public String getEmail(){return email;}
  public Double getLatitude(){return latitude;} public Double getLongitude(){return longitude;} public int getYearsInBusiness(){return yearsInBusiness;}
  public int getReviewCount(){return reviewCount;} public Integer getStartingPrice(){return startingPrice;} public Double getRating(){return rating;}
  public boolean isVerified(){return verified;} public boolean isSuspended(){return suspended;} public boolean isClaimed(){return claimed;}
  public String getSource(){return source;} public String getExternalId(){return externalId;}
  public UUID getOwnerId(){return ownerId;} public Instant getCreatedAt(){return createdAt;}
}