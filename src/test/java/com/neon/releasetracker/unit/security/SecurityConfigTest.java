package com.neon.releasetracker.unit.security;

import com.neon.releasetracker.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {
    
    private SecurityConfig securityConfig;
    private UserDetailsService userDetailsService;
    private PasswordEncoder passwordEncoder;
    
    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig();
        // Set the properties directly
        ReflectionTestUtils.setField(securityConfig, "adminUsername", "admin");
        ReflectionTestUtils.setField(securityConfig, "adminPassword", "admin");
        ReflectionTestUtils.setField(securityConfig, "userUsername", "user");
        ReflectionTestUtils.setField(securityConfig, "userPassword", "user");
        
        passwordEncoder = securityConfig.passwordEncoder();
        userDetailsService = securityConfig.userDetailsService();
    }
    
    @Test
    void shouldLoadAdminUser() {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        
        assertThat(admin.getUsername()).isEqualTo("admin");
        assertThat(admin.getAuthorities()).hasSize(2);
        assertThat(admin.getAuthorities().toString()).contains("ROLE_ADMIN", "ROLE_USER");
        assertThat(passwordEncoder.matches("admin", admin.getPassword())).isTrue();
    }
    
    @Test
    void shouldLoadRegularUser() {
        UserDetails user = userDetailsService.loadUserByUsername("user");
        
        assertThat(user.getUsername()).isEqualTo("user");
        assertThat(user.getAuthorities()).hasSize(1);
        assertThat(user.getAuthorities().toString()).contains("ROLE_USER");
        assertThat(passwordEncoder.matches("user", user.getPassword())).isTrue();
    }
    
    @Test
    void passwordEncoderShouldHashPasswords() {
        String plainPassword = "testPassword";
        String encoded = passwordEncoder.encode(plainPassword);
        
        assertThat(encoded).isNotEqualTo(plainPassword);
        assertThat(passwordEncoder.matches(plainPassword, encoded)).isTrue();
        assertThat(passwordEncoder.matches("wrongPassword", encoded)).isFalse();
    }
}