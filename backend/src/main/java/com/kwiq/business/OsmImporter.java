package com.kwiq.business;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

/** One-off, idempotent import of real shops from OpenStreetMap. Enabled with IMPORT_OSM=true. Re-runs skip shops already imported. */
@Component @Order(2)
public class OsmImporter implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(OsmImporter.class);
  private record Area(String name,double south,double west,double north,double east){}
  // Approximate bounding boxes (south, west, north, east). Adjust after checking the map.
  private static final List<Area> AREAS = List.of(new Area("Janakpuri",28.605,77.050,28.640,77.100), new Area("Dwarka",28.555,77.000,28.625,77.075));
  private static final Map<String,String> TAGS = new HashMap<>();
  static {
    map("Plumbing","craft=plumber","shop=plumber"); map("Electrician","craft=electrician","shop=electrical");
    map("Salon","shop=hairdresser","amenity=hairdresser"); map("Beauty Services","shop=beauty");
    map("Tailor","craft=tailor","shop=tailor"); map("Mobile Repair","shop=mobile_phone","craft=electronics_repair");
    map("Computer Repair","shop=computer"); map("Carpenter","craft=carpenter","shop=carpenter"); map("Painter","craft=painter");
    map("Appliance Repair","shop=appliance"); map("AC Repair","craft=hvac","shop=air_conditioning");
    map("Automobile Services","shop=car_repair","amenity=car_repair","amenity=car_wash","shop=tyres","craft=car_repair");
    map("Cleaning","shop=dry_cleaning","shop=laundry"); map("Home Maintenance","craft=handyman");
  }
  private static void map(String category,String... tags){ for(String t:tags) TAGS.put(t,category); }

  private final BusinessRepository repo; private final CategoryRepository categories; private final boolean enabled; private final RestClient http; private final String url;
  public OsmImporter(BusinessRepository repo,CategoryRepository categories,@Value("${kwiq.import-osm:false}") boolean enabled,
                     @Value("${kwiq.overpass-url:https://overpass-api.de/api/interpreter}") String url){
    this.repo=repo; this.categories=categories; this.enabled=enabled; this.url=url;
    var f=new SimpleClientHttpRequestFactory(); f.setConnectTimeout(5000); f.setReadTimeout(90000);
    http=RestClient.builder().requestFactory(f).defaultHeader("User-Agent","KWIQ/0.1 (local business discovery MVP)").build();
  }

  @Override public void run(String... args){
    if(!enabled) return;
    Map<String,Category> byName=categories.findAll().stream().collect(Collectors.toMap(Category::getName,c->c));
    if(byName.isEmpty()){ log.warn("OSM import skipped: no categories yet. Start once with SEED_DEV_DATA=true."); return; }
    for(Area a:AREAS){
      try{ log.info("Imported {} shops for {}",importArea(a,byName),a.name()); }
      catch(Exception e){ log.warn("OSM import failed for {}: {}",a.name(),e.toString()); }
    }
  }

    private static final List<String> ENDPOINTS = List.of(
    "https://overpass-api.de/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
    "https://z.overpass-api.de/api/interpreter",
    "https://overpass.private.coffee/api/interpreter");

  /** Tries each public Overpass server with backoff; the public ones are often at capacity. */
  private JsonNode fetch(String ql){
    var form=new LinkedMultiValueMap<String,String>(); form.add("data",ql);
    Exception last=null;
    for(int round=0; round<3; round++){
      for(String endpoint:endpoints()){
        try{
          JsonNode body=http.post().uri(endpoint).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(JsonNode.class);
          JsonNode els=body==null?null:body.get("elements");
          if(els!=null&&els.isArray()) return els;
        }catch(Exception e){ last=e; log.info("Overpass {} failed: {}",endpoint,e.getMessage()); }
      }
      java.util.concurrent.locks.LockSupport.parkNanos(java.util.concurrent.TimeUnit.SECONDS.toNanos(10L*(round+1)));
      if(Thread.currentThread().isInterrupted()) break;
    }
    throw new IllegalStateException("all Overpass endpoints failed",last);
  }

  private List<String> endpoints(){
    List<String> endpoints=new ArrayList<>();
    if(url!=null&&!url.isBlank()) endpoints.add(url);
    for(String endpoint:ENDPOINTS) if(!endpoints.contains(endpoint)) endpoints.add(endpoint);
    return endpoints;
  }

  private int importArea(Area a,Map<String,Category> cats){
    String box=String.format(Locale.ROOT,"(%f,%f,%f,%f)",a.south(),a.west(),a.north(),a.east());
    String ql="[out:json][timeout:60];(nwr[\"craft\"~\"^(plumber|electrician|tailor|carpenter|painter|hvac|handyman|electronics_repair|car_repair)$\"][\"name\"]"+box
      +";nwr[\"shop\"~\"^(hairdresser|beauty|tailor|mobile_phone|computer|carpenter|appliance|air_conditioning|car_repair|tyres|electrical|dry_cleaning|laundry|plumber)$\"][\"name\"]"+box
      +";nwr[\"amenity\"~\"^(car_repair|car_wash|hairdresser)$\"][\"name\"]"+box+";);out center tags;";
    JsonNode els=fetch(ql);

    List<Business> out=new ArrayList<>();
    for(JsonNode e:els){
      JsonNode t=e.path("tags"); String name=t.path("name").asText("").trim();
      if(name.isEmpty()) continue;
      String catName=null;
      for(String k:new String[]{"craft","shop","amenity"}){ String v=t.path(k).asText(""); if(!v.isEmpty()){ catName=TAGS.get(k+"="+v); if(catName!=null) break; } }
      Category cat=catName==null?null:cats.get(catName); if(cat==null) continue;
      double lat=e.has("lat")?e.get("lat").asDouble():e.path("center").path("lat").asDouble(Double.NaN);
      double lng=e.has("lon")?e.get("lon").asDouble():e.path("center").path("lon").asDouble(Double.NaN);
      if(Double.isNaN(lat)||Double.isNaN(lng)) continue;
      String ext=e.path("type").asText()+"/"+e.path("id").asText();
      if(repo.existsBySourceAndExternalId("OSM",ext)) continue;
      String phone=first(t.path("phone").asText(""),t.path("contact:phone").asText(""),t.path("contact:mobile").asText(""));
      if(phone!=null){ phone=phone.split(";")[0].trim(); if(!phone.matches("[+0-9()\\s-]{5,20}")) phone=null; }
      String email=first(t.path("email").asText(""),t.path("contact:email").asText(""));
      if(email!=null){ email=email.split(";")[0].trim().toLowerCase(); if(email.length()>120||!email.matches("[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]{2,}")) email=null; }
      String locality=first(t.path("addr:suburb").asText(""),a.name());
      out.add(Business.imported(name.length()>200?name.substring(0,200):name,cat,"Delhi",locality,phone,email,lat,lng,ext));
    }
    repo.saveAll(out);
    return out.size();
  }
  private static String first(String... v){ for(String s:v) if(s!=null&&!s.isBlank()) return s.trim(); return null; }
}