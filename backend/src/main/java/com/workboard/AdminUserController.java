package com.workboard;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Service;

record UserRoleRequest(@NotNull Role role) {}

@RestController @RequestMapping("/api/v1/users")
class AdminUserController {
 private final UserRepository users; private final AuditService audit;
 AdminUserController(UserRepository users,AuditService audit){this.users=users;this.audit=audit;}
 @PatchMapping("/{id}/role") @PreAuthorize("hasRole('ADMIN')")
 UserView changeRole(Authentication actor,@PathVariable Long id,@Valid @RequestBody UserRoleRequest body){UserAccount user=users.findById(id).orElseThrow(()->new EntityNotFoundException("User not found"));Role previous=user.getRole();user.setRole(body.role());users.save(user);audit.record(actor.getName(),"USER_ROLE_CHANGED","user",id,previous+" -> "+body.role());return new UserView(user.getId(),user.getName(),user.getEmail(),user.getRole(),user.getAvatarUrl());}
}
