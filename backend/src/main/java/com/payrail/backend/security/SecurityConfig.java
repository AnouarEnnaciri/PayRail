package com.payrail.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            Environment environment
    ) throws Exception {

        boolean publicDemo = environment.acceptsProfiles(Profiles.of("public-demo"));

        http
                .csrf(csrf -> csrf.ignoringRequestMatchers(
                        "/api/settlement/callbacks"
                ))
                .authorizeHttpRequests(auth -> {

                    auth.requestMatchers(
                            "/actuator/health",
                            "/actuator/info"
                    ).permitAll();

                    // Callback authentication is handled separately by HMAC.
                    auth.requestMatchers(
                            "/api/settlement/callbacks"
                    ).permitAll();

                    // OPS functionality includes funding and reconciliation.
                    auth.requestMatchers("/api/ops/**").hasRole("OPS");

                    // Limit public-demo metrics to this single read-only metric.
                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/actuator/metrics/http.server.requests"
                    ).hasRole("OPS");

                    if (publicDemo) {
                        auth.requestMatchers("/actuator/**").denyAll();
                    } else {
                        auth.requestMatchers("/actuator/**").hasRole("OPS");
                    }

                    auth.requestMatchers("/api/client/**").hasRole("CLIENT");
                    auth.anyRequest().authenticated();
                })
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
