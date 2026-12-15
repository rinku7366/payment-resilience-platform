package com.payment.recovery1.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/csrf").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/payments", "/api/payments/**")
                            .hasAnyRole("VIEWER", "OPERATOR")
                        .requestMatchers(HttpMethod.POST, "/api/payments", "/api/payments/*/recovery-explanation")
                            .hasRole("OPERATOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/payments/*/process", "/api/payments/*/retry")
                            .hasRole("OPERATOR")
                        .anyRequest().denyAll())
                .httpBasic(basic -> basic.securityContextRepository(new HttpSessionSecurityContextRepository()))
                .logout(logout -> logout.disable())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService paymentUsers(
            PasswordEncoder encoder,
            @Value("${PAYMENT_VIEWER_PASSWORD:}") String viewerPassword,
            @Value("${PAYMENT_OPERATOR_PASSWORD:}") String operatorPassword) {
        InMemoryUserDetailsManager users = new InMemoryUserDetailsManager();
        if (StringUtils.hasText(viewerPassword)) {
            users.createUser(User.withUsername("viewer").password(encoder.encode(viewerPassword))
                    .roles("VIEWER").build());
        }
        if (StringUtils.hasText(operatorPassword)) {
            users.createUser(User.withUsername("operator").password(encoder.encode(operatorPassword))
                    .roles("OPERATOR").build());
        }
        return users;
    }
}
