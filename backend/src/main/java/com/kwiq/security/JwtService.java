package com.kwiq.security;
import com.kwiq.auth.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
@Service
public class JwtService {
  private final SecretKey key; private final long expiryMs;
  public JwtService(@Value("${kwiq.jwt.secret}") String secret, @Value("${kwiq.jwt.expiry-minutes}") long mins){
    key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); expiryMs=mins*60_000;
  }
  public String issue(User u){
    Date now=new Date();
    return Jwts.builder().subject(u.getEmail()).claim("role",u.getRole().name()).issuedAt(now).expiration(new Date(now.getTime()+expiryMs)).signWith(key).compact();
  }
  public Claims parse(String t){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(t).getPayload(); }
}
