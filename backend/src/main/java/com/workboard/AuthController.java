package com.workboard;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@RestController @RequestMapping("/api/v1/auth")
class AuthController {
 private final UserRepository users; private final PasswordEncoder encoder; private final AuthenticationManager authManager; private final JwtService jwt;
 AuthController(UserRepository users,PasswordEncoder encoder,AuthenticationManager authManager,JwtService jwt){this.users=users;this.encoder=encoder;this.authManager=authManager;this.jwt=jwt;}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
 AuthResponse register(@Valid @RequestBody RegisterRequest body){
  String email=body.email().trim().toLowerCase(Locale.ROOT); if(users.existsByEmailIgnoreCase(email)) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,"Email is already registered");
  UserAccount user=new UserAccount(); user.setName(body.name().trim()); user.setEmail(email); user.setPasswordHash(encoder.encode(body.password())); user.setRole(Role.MEMBER); users.save(user); return response(user);
 }
 @PostMapping("/login") AuthResponse login(@Valid @RequestBody LoginRequest body){
  try { authManager.authenticate(new UsernamePasswordAuthenticationToken(body.email().trim().toLowerCase(Locale.ROOT),body.password())); }
  catch(BadCredentialsException e){ throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"); }
  UserAccount user=users.findByEmailIgnoreCase(body.email().trim()).filter(UserAccount::isActive).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password")); return response(user);
 }
 private AuthResponse response(UserAccount user){ return new AuthResponse(jwt.issue(user.getEmail(),user.getRole()),"Bearer",new UserView(user.getId(),user.getName(),user.getEmail(),user.getRole(),user.getAvatarUrl())); }
}

@RestController
class CurrentUserController {
 private final UserRepository users;
 CurrentUserController(UserRepository users){this.users=users;}
 @GetMapping("/api/v1/me") UserView me(org.springframework.security.core.Authentication auth){ UserAccount u=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(); return new UserView(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.getAvatarUrl()); }
 @GetMapping("/api/v1/users") @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN','PROJECT_MANAGER')") java.util.List<UserView> users(){return users.findByActiveTrueOrderByNameAsc().stream().map(u->new UserView(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.getAvatarUrl())).toList();}
 @GetMapping("/api/v1/health") java.util.Map<String,String> health(){return java.util.Map.of("status","ok","service","workboard-api");}
}
