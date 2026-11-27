package com.kwiq.business;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface BusinessRepository extends JpaRepository<Business, UUID> {
  @Query("""
    select b from Business b join b.category c where b.suspended = false
      and (lower(b.name) like lower(concat('%',:q,'%')) or lower(c.name) like lower(concat('%',:q,'%')) or lower(coalesce(b.description,'')) like lower(concat('%',:q,'%')))
      and (:city = '' or lower(b.city) = lower(:city))
      and (:category = '' or c.slug = :category)
      and (:verifiedOnly = false or b.verified = true)
      and (:minRating <= 0 or b.rating >= :minRating)
      and (:useBox = false or (b.latitude between :minLat and :maxLat and b.longitude between :minLng and :maxLng))
    """)
  Page<Business> search(@Param("q") String q,@Param("city") String city,@Param("category") String category,@Param("verifiedOnly") boolean verifiedOnly,
      @Param("minRating") double minRating,@Param("useBox") boolean useBox,@Param("minLat") double minLat,@Param("maxLat") double maxLat,
      @Param("minLng") double minLng,@Param("maxLng") double maxLng,Pageable p);

  boolean existsBySourceAndExternalId(String source, String externalId);
}