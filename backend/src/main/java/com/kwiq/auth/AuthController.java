package com.kwiq.auth;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.kwiq.business.Business;
import com.kwiq.business.BusinessRepository;
import com.kwiq.business.Category;
import com.kwiq.business.CategoryRepository;
import com.kwiq.common.ApiException;
import com.kwiq.security.JwtService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController @RequestMapping("/api/auth")
public class AuthController {
  public record RegisterRequest(@NotBlank String name, @Email @NotBlank String email, @Size(min=8,max=72) String password, @NotNull Role role,
      @NotBlank @Pattern(regexp="[+0-9()\\s-]{7,20}", message="must be a valid phone number") String phone,
      @Size(max=200) String businessName, UUID categoryId, @Size(max=100) String city, @Size(max=100) String locality) {}
  public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
  public record GoogleRequest(@NotBlank String credential, Role role) {}
  public record AuthResponse(String token, String name, String email, Role role) {}

  private final UserRepository users; private final PasswordEncoder enc; private final JwtService jwt; private final GoogleTokenVerifier google;
  private final CategoryRepository categories; private final BusinessRepository businesses;
  public AuthController(UserRepository u, PasswordEncoder e, JwtService j, GoogleTokenVerifier g, CategoryRepository c, BusinessRepository b){
    users=u;enc=e;jwt=j;google=g;categories=c;businesses=b; }

  @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) @Transactional
  public AuthResponse register(@Valid @RequestBody RegisterRequest r){
    if (r.role()==Role.ADMIN) throw new ApiException(HttpStatus.FORBIDDEN,"Cannot self-register as admin");
    if (users.existsByEmailIgnoreCase(r.email())) throw new ApiException(HttpStatus.CONFLICT,"Email already registered");
    Category cat=null;
    if (r.role()==Role.BUSINESS_OWNER) {
      if (blank(r.businessName())||blank(r.city())||r.categoryId()==null) throw new ApiException(HttpStatus.BAD_REQUEST,"Business name, category and city are required");
      cat=categories.findById(r.categoryId()).orElseThrow(()->new ApiException(HttpStatus.BAD_REQUEST,"Unknown category"));
    }
    User u=new User(); u.setName(r.name().trim()); u.setEmail(r.email().toLowerCase()); u.setRole(r.role()); u.setPhone(r.phone().trim());
    u.setPasswordHash(enc.encode(r.password()));
    users.save(u);
    if (cat!=null) businesses.save(Business.ownerListing(r.businessName().trim(),cat,r.city().trim(),blank(r.locality())?null:r.locality().trim(),u.getPhone(),u.getEmail(),u.getId()));
    return response(u);
  }
  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest r){
    User u=users.findByEmailIgnoreCase(r.email()).filter(x->enc.matches(r.password(),x.getPasswordHash()))
      .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Invalid credentials"));
    if (u.isSuspended()) throw new ApiException(HttpStatus.FORBIDDEN,"Account suspended");
    return response(u);
  }
  /** Sign in (or sign up) with a Google ID token. Role only applies to brand-new accounts. */
  @PostMapping("/google")
  public AuthResponse google(@Valid @RequestBody GoogleRequest r){
    var g=google.verify(r.credential());
    User u=users.findByEmailIgnoreCase(g.email()).orElse(null);
    if (u==null) {
      Role role=r.role()==null?Role.CUSTOMER:r.role();
      if (role==Role.ADMIN) throw new ApiException(HttpStatus.FORBIDDEN,"Cannot self-register as admin");
      u=new User(); u.setEmail(g.email().toLowerCase());
      u.setName(g.name()==null||g.name().isBlank()?g.email().substring(0,g.email().indexOf('@')):g.name());
      u.setRole(role); u.setPasswordHash(enc.encode(UUID.randomUUID().toString()));   // unusable password
      users.save(u);
    }
    if (u.isSuspended()) throw new ApiException(HttpStatus.FORBIDDEN,"Account suspended");
    return response(u);
  }
  private AuthResponse response(User u){ return new AuthResponse(jwt.issue(u),u.getName(),u.getEmail(),u.getRole()); }
  private static boolean blank(String s){ return s==null||s.isBlank(); }
}