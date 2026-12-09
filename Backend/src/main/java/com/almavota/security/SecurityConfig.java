package com.almavota.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @org.springframework.beans.factory.annotation.Value("${ALMAVOTA_CORS_ORIGINS:http://localhost:5173,http://127.0.0.1:5173,http://localhost:5174,http://127.0.0.1:5174,http://localhost:5175,http://127.0.0.1:5175,http://localhost:4173,http://127.0.0.1:4173}")
    private String origenesCORS;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, fallo) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                )
                .sessionManagement(session -> session.sessionCreationPolicy(
                        org.springframework.security.config.http.SessionCreationPolicy.STATELESS
                ))
                .authorizeHttpRequests(auth -> auth
                        // Los errores se re-despachan a /error sin JWT; si no es público, todo 4xx/5xx se convierte en 401.
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/notificaciones/dispositivos").authenticated()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/comentarios/contenido", "/imagenes/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/imagenes", "/imagenes/**").hasAnyRole("CIUDADANO", "ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, "/propuestas/traer/**", "/debates/traer/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/propuestas/*/historial", "/debates/*/historial").permitAll()
                        .requestMatchers("/resultados/auditor/**").hasRole("AUDITOR")
                        .requestMatchers(HttpMethod.GET, "/resultados/propuestas/**", "/resultados/debates/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/resultados/**").hasAnyRole(
                                "CIUDADANO", "ADMINISTRADOR", "AUDITOR"
                        )
                        .requestMatchers(HttpMethod.GET, "/ciudadanos/mia").hasRole("CIUDADANO")
                        .requestMatchers("/ciudadanos/verificaciones/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/administradores/**", "/auditores/**", "/ciudadanos/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/participaciones/**").hasRole("CIUDADANO")
                        .requestMatchers(HttpMethod.POST, "/propuestas/crear", "/debates/crear")
                        .hasAnyRole("CIUDADANO", "ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, "/propuestas/*/adjuntos", "/propuestas/*/adjuntos/*").permitAll()
                        .requestMatchers("/propuestas/**", "/debates/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.POST, "/votos/propuesta", "/votos/debate")
                        .hasRole("CIUDADANO")
                        .requestMatchers(HttpMethod.POST, "/comentarios/**")
                        .hasRole("CIUDADANO")
                        .requestMatchers(HttpMethod.GET, "/comentarios/**").hasAnyRole(
                                "CIUDADANO", "ADMINISTRADOR", "AUDITOR"
                        )
                        .requestMatchers("/votos/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/comentarios/**").hasAnyRole("CIUDADANO", "ADMINISTRADOR")
                        .anyRequest()
                        .authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(
            JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(origenesCORS.split(","))
                .map(String::trim)
                .filter(origen -> !origen.isEmpty())
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}