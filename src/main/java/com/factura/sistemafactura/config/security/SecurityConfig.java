package com.factura.sistemafactura.config.security;

import com.factura.sistemafactura.service.impl.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

        private final CustomUserDetailsService userDetailsService;
        private final JwtRequestFilter jwtRequestFilter;
        private final RateLimitFilter rateLimitFilter;
        private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
        private final RestAccessDeniedHandler restAccessDeniedHandler;

        @Value("${app.security.cors.allowed-origins:}")
        private String corsAllowedOrigins;

        public SecurityConfig(CustomUserDetailsService userDetailsService,
                        JwtRequestFilter jwtRequestFilter,
                        RateLimitFilter rateLimitFilter,
                        RestAuthenticationEntryPoint restAuthenticationEntryPoint,
                        RestAccessDeniedHandler restAccessDeniedHandler) {
                this.userDetailsService = userDetailsService;
                this.jwtRequestFilter = jwtRequestFilter;
                this.rateLimitFilter = rateLimitFilter;
                this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
                this.restAccessDeniedHandler = restAccessDeniedHandler;
        }

        @Override
        protected void configure(AuthenticationManagerBuilder auth) throws Exception {
                auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
        }

        @Override
        protected void configure(HttpSecurity http) throws Exception {
                http.cors().and()
                                .csrf().disable();

                http.headers()
                                .frameOptions().deny();
                http.headers()
                                .contentTypeOptions();
                http.headers()
                                .referrerPolicy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER);
                http.headers()
                                .contentSecurityPolicy("default-src 'self'; "
                                                + "script-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; "
                                                + "script-src-elem 'self' 'unsafe-inline' https://cdn.jsdelivr.net; "
                                                + "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; "
                                                + "style-src-elem 'self' 'unsafe-inline' https://cdn.jsdelivr.net; "
                                                + "font-src 'self' https://cdn.jsdelivr.net data:; "
                                                + "img-src 'self' data: blob: https:; "
                                                + "connect-src 'self' https://cdn.jsdelivr.net");
                http.headers()
                                .httpStrictTransportSecurity()
                                .requestMatcher(request -> request.isSecure())
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000);
                http.headers()
                                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                                                "geolocation=(), microphone=(), camera=(), payment=(), usb=(), clipboard-read=(), clipboard-write=()"));
                http.headers()
                                .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Opener-Policy", "same-origin"));
                http.headers()
                                .addHeaderWriter(
                                                new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-origin"));

                http.exceptionHandling()
                                .authenticationEntryPoint(restAuthenticationEntryPoint)
                                .accessDeniedHandler(restAccessDeniedHandler)
                                .and()
                                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                                .and()
                                .authorizeRequests()
                                .antMatchers(
                                                "/api/login",
                                                "/frontend/assets/**",
                                                "/css/**",
                                                "/js/**",
                                                "/images/**",
                                                "/login")
                                .permitAll()
                                .anyRequest().authenticated();
                // Toda petición no autenticada será redirigida al login (HTML) o 401 (APIs).

                http.addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);
                http.addFilterAfter(rateLimitFilter, JwtRequestFilter.class);
        }

        @Bean
        @Override
        public AuthenticationManager authenticationManagerBean() throws Exception {
                return super.authenticationManagerBean();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new LegacyPasswordEncoder();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                List<String> origins = Arrays.stream(corsAllowedOrigins.split(","))
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .collect(Collectors.toList());
                if (!origins.isEmpty()) {
                        config.setAllowedOrigins(origins);
                        config.setAllowCredentials(true);
                } else {
                        config.setAllowCredentials(false);
                }
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }
}
