package com.kwiq.business;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kwiq.common.ApiException;

@RestController @RequestMapping("/api")
public class BusinessController {
  public record CategoryDto(UUID id,String name,String slug){}
  public record BusinessDto(UUID id,String name,String description,String category,String city,String locality,String phone,String whatsapp,String email,
      int yearsInBusiness,Double rating,int reviewCount,Integer startingPrice,String priceType,boolean verified,String source,boolean claimed,String externalId,
      Double distanceKm,Double latitude,Double longitude){}
  public record PageDto<T>(List<T> items,int page,int size,long total){}
  private final BusinessRepository repo; private final CategoryRepository cats;
  public BusinessController(BusinessRepository r,CategoryRepository c){repo=r;cats=c;}

  @GetMapping("/categories") public List<CategoryDto> categories(){ return cats.findAll(Sort.by("name")).stream().map(c->new CategoryDto(c.getId(),c.getName(),c.getSlug())).toList(); }

  @GetMapping("/businesses/search")
  public PageDto<BusinessDto> search(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String city,@RequestParam(defaultValue="") String category,
      @RequestParam(defaultValue="false") boolean verified,@RequestParam(defaultValue="0") double minRating,@RequestParam(defaultValue="relevance") String sort,
      @RequestParam(required=false) Double lat,@RequestParam(required=false) Double lng,@RequestParam(defaultValue="25") double radiusKm,
      @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
    int sz=Math.min(Math.max(size,1),50), pg=Math.max(page,0);
    String qq=q.trim(), cc=city.trim(), cat=category.trim();
    if(lat==null||lng==null){
      Sort s=switch(sort){
        case "rating"->Sort.by(Sort.Order.desc("rating").nullsLast());
        case "price"->Sort.by(Sort.Order.asc("startingPrice").nullsLast());
        case "new"->Sort.by(Sort.Order.desc("createdAt"));
        default->Sort.by(Sort.Order.desc("verified"),Sort.Order.desc("rating").nullsLast()); };
      Page<Business> p=repo.search(qq,cc,cat,verified,minRating,false,0,0,0,0,PageRequest.of(pg,sz,s));
      return new PageDto<>(p.map(b->toDto(b,null,null)).getContent(),p.getNumber(),p.getSize(),p.getTotalElements());
    }
    // Location mode: bounding-box prefilter in SQL, exact haversine filter/sort in memory. Replace with PostGIS when result sets grow.
    double r=Math.min(Math.max(radiusKm,0.5),100);
    double dLat=r/111.0, dLng=r/(111.0*Math.max(Math.cos(Math.toRadians(lat)),0.01));
    List<BusinessDto> all=repo.search(qq,cc,cat,verified,minRating,true,lat-dLat,lat+dLat,lng-dLng,lng+dLng,Pageable.unpaged()).stream()
      .map(b->toDto(b,lat,lng)).filter(d->d.distanceKm()!=null&&d.distanceKm()<=r).sorted(comparator(sort)).toList();
    int from=Math.min(pg*sz,all.size()), to=Math.min(from+sz,all.size());
    return new PageDto<>(all.subList(from,to),pg,sz,all.size());
  }
  private Comparator<BusinessDto> comparator(String sort){
    return switch(sort){
      case "rating"->Comparator.comparing(BusinessDto::rating,Comparator.nullsLast(Comparator.<Double>reverseOrder()));
      case "price"->Comparator.comparing(BusinessDto::startingPrice,Comparator.nullsLast(Comparator.<Integer>naturalOrder()));
      default->Comparator.comparingDouble(BusinessDto::distanceKm);
    };
  }
  @GetMapping("/businesses/{id}") public BusinessDto get(@PathVariable UUID id){
    return repo.findById(id).map(b->toDto(b,null,null)).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Business not found")); }

  private BusinessDto toDto(Business b,Double lat,Double lng){
    Double d=null;
    if(lat!=null&&lng!=null&&b.getLatitude()!=null){
      double R=6371,dl=Math.toRadians(b.getLatitude()-lat),dn=Math.toRadians(b.getLongitude()-lng);
      double a=Math.pow(Math.sin(dl/2),2)+Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(b.getLatitude()))*Math.pow(Math.sin(dn/2),2);
      d=Math.round(R*2*Math.atan2(Math.sqrt(a),Math.sqrt(1-a))*10)/10.0; }
    return new BusinessDto(b.getId(),b.getName(),b.getDescription(),b.getCategory().getName(),b.getCity(),b.getLocality(),b.getPhone(),b.getWhatsapp(),b.getEmail(),
      b.getYearsInBusiness(),b.getRating(),b.getReviewCount(),b.getStartingPrice(),b.getStartingPrice()==null?null:"STARTING_PRICE",b.isVerified(),
      b.getSource(),b.isClaimed(),b.getExternalId(),d,b.getLatitude(),b.getLongitude());
  }
}