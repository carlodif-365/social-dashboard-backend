package com.socialdashboard.config;

import com.socialdashboard.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * CONFIGURATION: SecurityConfig
 *
 * Configurazione centrale di Spring Security.
 *
 * Punti chiave:
 * 1. STATELESS: nessuna sessione HTTP, ogni richiesta deve portare il JWT
 * 2. CSRF disabilitato: non necessario con JWT (CSRF riguarda i cookie)
 * 3. Regole di autorizzazione per endpoint:
 *    - /auth/** → pubblici (login, registrazione)
 *    - GET /posts/** → pubblici (lettura post)
 *    - tutto il resto → richiede autenticazione
 * 4. @EnableMethodSecurity: abilita @PreAuthorize nei controller
 *    es. @PreAuthorize("hasRole('ADMIN')") sui metodi
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // Abilita @PreAuthorize, @PostAuthorize, @Secured
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    /**
     * Bean principale: definisce la catena dei filtri di sicurezza.
     * Viene eseguita per ogni richiesta HTTP.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disabilita CSRF: non necessario con JWT (CSRF protegge i form con sessioni)
            .csrf(AbstractHttpConfigurer::disable)

            // Configura CORS per consentire richieste dal frontend
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // Regole di autorizzazione per gli endpoint
            .authorizeHttpRequests(auth -> auth

                // Endpoint pubblici: non richiedono autenticazione
                .requestMatchers("/auth/**").permitAll()

                // Lettura dei post pubblica (GET), modifica richiede auth
                .requestMatchers(HttpMethod.GET, "/posts/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/users/*/profile").permitAll()
                .requestMatchers(HttpMethod.GET, "/users/search").permitAll()
                .requestMatchers(HttpMethod.GET, "/hashtags/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/news/**").permitAll()

                // Endpoint solo per ADMIN
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Endpoint per ADMIN e MODERATOR
                .requestMatchers("/moderation/**").hasAnyRole("ADMIN", "MODERATOR")

                // Tutto il resto richiede autenticazione
                .anyRequest().authenticated()
            )

            // Politica sessione STATELESS: Spring non crea né usa sessioni HTTP
            // Ogni richiesta è indipendente e deve portare il JWT
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // Provider di autenticazione (carica utenti dal DB)
            .authenticationProvider(authenticationProvider())

            // Aggiunge il nostro filtro JWT PRIMA del filtro standard di Spring
            // (UsernamePasswordAuthenticationFilter gestisce il form login tradizionale)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * AuthenticationProvider: dice a Spring come autenticare gli utenti.
     * DaoAuthenticationProvider usa il database (tramite UserDetailsService).
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * AuthenticationManager: usato nel AuthService per il login.
     * Viene iniettato dalla configurazione di Spring Security.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * BCrypt: algoritmo di hashing sicuro per le password.
     * Forza 10 = 2^10 iterazioni (buon bilanciamento sicurezza/velocità).
     * MAI salvare password in chiaro nel database!
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Configurazione CORS: consente richieste cross-origin dal frontend.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*")); // In produzione: specificare il dominio frontend
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
