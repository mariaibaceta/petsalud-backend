package com.petsalud.backendpetsalud.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Cadena de seguridad exclusiva de la documentación (Swagger UI y /v3/api-docs), evaluada antes que la principal.
 * Permite solo GET sin token y usa una CSP que deja cargar los recursos del mismo origen. La cadena de
 * {@link SecurityConfig} (JWT, reglas por rol y CSP {@code default-src 'none'}) no cambia.
 */
@Configuration
public class DocumentacionSecurityConfig {

    private static final String CSP = "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
            + "img-src 'self' data:; font-src 'self' data:; connect-src 'self'; base-uri 'none'; form-action 'none'; "
            + "frame-ancestors 'none'";

    /**
     * Cadena de Swagger UI y {@code /v3/api-docs}. Se evalúa primero ({@code @Order(1)}) para que no le aplique la
     * CSP de la API, que impediría cargar Swagger UI.
     *
     * @param http configurador de seguridad
     * @param entryPoint respuesta 401 en JSON
     * @param accessDeniedHandler respuesta 403 en JSON
     * @return cadena de filtros de la documentación
     * @throws Exception si la configuración falla
     */
    @Bean
    @Order(1)
    public SecurityFilterChain documentacionFilterChain(HttpSecurity http, JwtAuthenticationEntryPoint entryPoint,
                                                        JwtAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**")
                .csrf(AbstractHttpConfigurer::disable) // solo se permite GET
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDeniedHandler))
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CSP))
                        .frameOptions(f -> f.deny())
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().denyAll());
        return http.build();
    }
}
