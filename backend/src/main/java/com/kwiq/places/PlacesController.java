package com.kwiq.places;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.databind.JsonNode;
import com.kwiq.common.ApiException;

/** Live "unclaimed" nearby places from OpenStreetMap (Overpass). Nothing is stored in our database. */
@RestController @RequestMapping("/api/places")
public class PlacesController {
  public record PlaceDto(String id,String name,String category,String phone,String openingHours,String address,double latitude,double longitude,Double distanceKm,String source){}
  private record Cached(long at,JsonNode elements){}
  private static final long TTL_MS=10*60*1000;
  private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(PlacesController.class);
  private final Map<String,Cached> cache=new ConcurrentHashMap<>();
  private final RestClient http; private final String url;

  public PlacesController(@Value("${kwiq.overpass-url:https://overpass-api.de/api/interpreter}") String url){
    this.url=url;
    var f=new SimpleClientHttpRequestFactory(); f.setConnectTimeout(5000); f.setReadTimeout(20000);
    http=RestClient.builder().requestFactory(f).defaultHeader("User-Agent","KWIQ/0.1 (local business discovery MVP)").build();
  }

  @GetMapping("/nearby")
  public List<PlaceDto> nearby(@RequestParam double lat,@RequestParam double lng,@RequestParam(defaultValue="5") double radiusKm,@RequestParam(defaultValue="") String q){
    if(lat<-90||lat>90||lng<-180||lng>180) throw new ApiException(HttpStatus.BAD_REQUEST,"Invalid coordinates");
    double r=Math.min(Math.max(radiusKm,0.5),10);
    String needle=q.trim().toLowerCase();
    List<PlaceDto> out=new ArrayList<>();
    for(JsonNode e:elements(lat,lng,r)){
      JsonNode t=e.path("tags"); String name=t.path("name").asText("").trim();
      if(name.isEmpty()) continue;
      double plat=e.has("lat")?e.get("lat").asDouble():e.path("center").path("lat").asDouble(Double.NaN);
      double plng=e.has("lon")?e.get("lon").asDouble():e.path("center").path("lon").asDouble(Double.NaN);
      if(Double.isNaN(plat)||Double.isNaN(plng)) continue;
      String cat=first(t.path("shop").asText(""),t.path("craft").asText(""),t.path("amenity").asText(""));
      cat=(cat==null||cat.equals("yes"))?"shop":cat.replace('_',' ');
      if(!needle.isEmpty()&&!name.toLowerCase().contains(needle)&&!cat.contains(needle)) continue;
      String phone=first(t.path("phone").asText(""),t.path("contact:phone").asText(""),t.path("contact:mobile").asText(""));
      if(phone!=null){ phone=phone.split(";")[0].trim(); if(!phone.matches("[+0-9()\\s-]{5,20}")) phone=null; }
      String addr=String.join(" ",Arrays.stream(new String[]{t.path("addr:housenumber").asText(""),t.path("addr:street").asText(""),t.path("addr:city").asText("")}).filter(s->!s.isBlank()).toList());
      out.add(new PlaceDto(e.path("type").asText()+"/"+e.path("id").asText(),name,cat,phone,first(t.path("opening_hours").asText("")),addr.isBlank()?null:addr,plat,plng,km(lat,lng,plat,plng),"OPENSTREETMAP"));
    }
    out.sort(Comparator.comparingDouble(PlaceDto::distanceKm));
    return out;
  }

  private JsonNode elements(double lat,double lng,double r){
    String key=String.format(Locale.ROOT,"%.3f:%.3f:%.1f",lat,lng,r);
    Cached c=cache.get(key);
    if(c!=null&&System.currentTimeMillis()-c.at()<TTL_MS) return c.elements();
    int m=(int)(r*1000);
    String around=String.format(Locale.ROOT,"(around:%d,%f,%f)",m,lat,lng);
    String ql="[out:json][timeout:15];(nwr[\"shop\"][\"name\"]"+around+";nwr[\"craft\"][\"name\"]"+around
      +";nwr[\"amenity\"~\"^(pharmacy|dentist|clinic|car_repair|car_wash|veterinary)$\"][\"name\"]"+around+";);out center tags 120;";
    try{
      var form=new LinkedMultiValueMap<String,String>(); form.add("data",ql);
      JsonNode body=http.post().uri(url).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(JsonNode.class);
      JsonNode els=body==null?null:body.get("elements");
      if(els==null||!els.isArray()) throw new IllegalStateException("bad response");
      if(cache.size()>200) cache.clear();
      cache.put(key,new Cached(System.currentTimeMillis(),els));
      return els;
        }catch(RestClientException | IllegalStateException ex){ log.warn("Overpass lookup failed: {}", ex.toString()); throw new ApiException(HttpStatus.BAD_GATEWAY,"Nearby places are temporarily unavailable"); }
  }
  private static String first(String... v){ for(String s:v) if(s!=null&&!s.isBlank()) return s.trim(); return null; }
  private static double km(double la1,double ln1,double la2,double ln2){
    double dl=Math.toRadians(la2-la1),dn=Math.toRadians(ln2-ln1);
    double a=Math.pow(Math.sin(dl/2),2)+Math.cos(Math.toRadians(la1))*Math.cos(Math.toRadians(la2))*Math.pow(Math.sin(dn/2),2);
    return Math.round(6371*2*Math.atan2(Math.sqrt(a),Math.sqrt(1-a))*10)/10.0;
  }
}
