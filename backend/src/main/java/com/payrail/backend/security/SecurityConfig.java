
package com.payrail.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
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

        boolean publicDemo =
                environment.acceptsProfiles(Profiles.of("public-demo"));

        http
                .csrf(csrf -> csrf.ignoringRequestMatchers(
                        "/api/settlement/callbacks"
                ))
                .authorizeHttpRequests(auth -> {

                    // Public health endpoints.
                    auth.requestMatchers(
                            "/actuator/health",
                            "/actuator/info"
                    ).permitAll();

                    // Settlement callbacks use HMAC authentication.
                    auth.requestMatchers(
                            "/api/settlement/callbacks"
                    ).permitAll();

                    // OPS endpoints require the OPS role.
                    // Includes funding, reconciliation and monitoring.
                    auth.requestMatchers(
                            "/api/ops/**"
                    ).hasRole("OPS");

                    if (publicDemo) {
                        // Disable internal diagnostics in public demo.
                        auth.requestMatchers(
                                "/actuator/**"
                        ).denyAll();
                    } else {
                        // Diagnostics available to OPS outside public demo.
                        auth.requestMatchers(
                                "/actuator/**"
                        ).hasRole("OPS");
                    }

                    // Clients can access only client endpoints.
                    auth.requestMatchers(
                            "/api/client/**"
                    ).hasRole("CLIENT");

                    // All other endpoints require authentication.
                    auth.anyRequest().authenticated();
                })
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
