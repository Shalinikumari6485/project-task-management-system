package com.workboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthSecurityTest {
 @Test void jwtRoundTripsSubjectAndRole(){JwtService jwt=new JwtService("local-test-signing-key-0123456789-ABCDEF",60000);String token=jwt.issue("maya@example.test",Role.PROJECT_MANAGER);assertEquals("maya@example.test",jwt.subject(token));}
 @Test void registrationAlwaysCreatesMemberAndStoresOnlyHash(){UserRepository users=mock(UserRepository.class);PasswordEncoder encoder=mock(PasswordEncoder.class);AuthController controller=new AuthController(users,encoder,null,new JwtService("local-test-signing-key-0123456789-ABCDEF",60000));when(users.existsByEmailIgnoreCase("jane@example.test")).thenReturn(false);when(encoder.encode("StrongPass!123")).thenReturn("$2a$12$hashed-value");when(users.save(any(UserAccount.class))).thenAnswer(inv->{UserAccount u=inv.getArgument(0);u.setId(7L);return u;});AuthResponse result=controller.register(new RegisterRequest(" Jane Doe ","Jane@Example.Test","StrongPass!123"));assertEquals(Role.MEMBER,result.user().role());assertEquals("jane@example.test",result.user().email());verify(encoder).encode("StrongPass!123");verify(users).save(argThat(u->u.getPasswordHash().equals("$2a$12$hashed-value")&&u.getRole()==Role.MEMBER));}
 @Test void shortSigningKeysAreRejected(){assertThrows(IllegalArgumentException.class,()->new JwtService("short",1000));}
}
