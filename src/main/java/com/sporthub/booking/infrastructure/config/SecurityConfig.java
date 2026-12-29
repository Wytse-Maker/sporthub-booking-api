package com.sporthub.booking.infrastructure.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Profile("!cloud")
    public SecurityFilterChain localSecurityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().permitAll());

        return http.build();
    }

    @Bean
    @Profile("cloud")
    public SecurityFilterChain cloudSecurityFilterChain(
            HttpSecurity http,
            @Value("${sporthub.demo.access-token}") String accessToken
    ) throws Exception {

        if (!accessToken.matches("[0-9a-f]{64}")) {
            throw new IllegalStateException(
                    "A valid demonstration access token is required"
            );
        }

        byte[] expectedToken =
                accessToken.getBytes(StandardCharsets.UTF_8);

        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .opaqueToken(opaque -> opaque
                                .introspector(token -> {

                                    byte[] providedToken =
                                            token.getBytes(StandardCharsets.UTF_8);

                                    if (!MessageDigest.isEqual(
                                            expectedToken,
                                            providedToken
                                    )) {
                                        throw new BadOpaqueTokenException(
                                                "Invalid access token"
                                        );
                                    }

                                    return new DefaultOAuth2AuthenticatedPrincipal(
                                            "demo-user",
                                            Map.of("sub", "demo-user"),
                                            List.of(
                                                    new SimpleGrantedAuthority(
                                                            "ROLE_DEMO"
                                                    )
                                            )
                                    );
                                })));

        return http.build();
    }
}