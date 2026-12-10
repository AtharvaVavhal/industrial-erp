package com.industrialerp.masters.controller;

import com.industrialerp.masters.dto.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sign in and sign out are handled by Spring Security; see SecurityConfig. */
@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public CurrentUser me(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return new CurrentUser(authentication.getName(), admin ? "ADMIN" : "VIEWER");
    }
}
