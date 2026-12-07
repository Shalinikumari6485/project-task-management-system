package com.workboard;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;

@Configuration @EnableWebSecurity @EnableMethodSecurity
class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(12); }
 @Bean UserDetailsService userDetailsService(UserRepository users){ return email -> users.findByEmailIgnoreCase(email).filter(UserAccount::isActive).map(u -> User.withUsername(u.getEmail()).password(u.getPasswordHash()).roles(u.getRole().name()).build()).orElseThrow(() -> new UsernameNotFoundException("Account not found")); }
 @Bean JwtService jwtService(@Value("${app.jwt.secret}") String secret,@Value("${app.jwt.expiration-ms}") long expiration){ return new JwtService(secret,expiration); }
 @Bean JwtAuthFilter jwtAuthFilter(JwtService jwt,UserDetailsService users){ return new JwtAuthFilter(jwt,users); }
 @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception { return config.getAuthenticationManager(); }
 @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origins){ var config=new CorsConfiguration(); config.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList()); config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS")); config.setAllowedHeaders(List.of("Authorization","Content-Type","Accept")); config.setExposedHeaders(List.of("Content-Disposition")); config.setAllowCredentials(false); var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",config); return source; }
 @Bean SecurityFilterChain securityFilterChain(HttpSecurity http,JwtAuthFilter jwtFilter) throws Exception {
  return http.csrf(c->c.disable()).cors(c->{}).sessionManagement(s->s.sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a->a.requestMatchers("/api/v1/auth/**","/api/v1/health","/api-docs/**","/swagger-ui/**","/swagger-ui.html").permitAll().requestMatchers(HttpMethod.OPTIONS,"/**").permitAll().anyRequest().authenticated()).addFilterBefore(jwtFilter,UsernamePasswordAuthenticationFilter.class).build();
 }
}

class JwtService {
 private final SecretKey key; private final long expiration;
 JwtService(String secret,long expiration){ if(secret.getBytes(StandardCharsets.UTF_8).length<32) throw new IllegalArgumentException("JWT secret must contain at least 32 bytes"); this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.expiration=expiration; }
 String issue(String email,Role role){ var now=new Date(); return Jwts.builder().subject(email).claim("role",role.name()).issuedAt(now).expiration(new Date(now.getTime()+expiration)).signWith(key).compact(); }
 String subject(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject(); }
}

class JwtAuthFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserDetailsService users;
 JwtAuthFilter(JwtService jwt,UserDetailsService users){ this.jwt=jwt; this.users=users; }
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
  String header=request.getHeader("Authorization");
  if(header!=null&&header.startsWith("Bearer ")&&org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()==null){
   try { var user=users.loadUserByUsername(jwt.subject(header.substring(7))); var auth=new UsernamePasswordAuthenticationToken(user,null,user.getAuthorities()); org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth); }
   catch(RuntimeException ignored){ org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
  }
  chain.doFilter(request,response);
 }
}
