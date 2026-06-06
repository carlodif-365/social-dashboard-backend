package com.socialdashboard.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * FILTER: JwtAuthenticationFilter
 *
 * Questo filtro viene eseguito UNA VOLTA per ogni richiesta HTTP
 * (estende OncePerRequestFilter).
 *
 * Flusso di esecuzione:
 * 1. Legge l'header "Authorization" dalla richiesta
 * 2. Estrae il token JWT (rimuove il prefisso "Bearer ")
 * 3. Estrae l'email dal token
 * 4. Carica l'utente dal database
 * 5. Valida il token
 * 6. Se valido, imposta l'autenticazione nel SecurityContext
 *
 * Se il token manca o è invalido, la richiesta prosegue senza autenticazione
 * (Spring Security la rifiuterà se l'endpoint richiede autenticazione).
 *
 * La catena dei filtri di Spring Security:
 * Request → [JwtAuthFilter] → [altri filtri] → Controller
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Leggi l'header Authorization
        final String authHeader = request.getHeader("Authorization");

        // 2. Se non c'è il token o non inizia con "Bearer ", passa al filtro successivo
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Estrai il token (rimuovi "Bearer " dal prefisso)
        final String jwt = authHeader.substring(7);

        try {
            // 4. Estrai l'email dal token
            final String userEmail = jwtUtil.extractUsername(jwt);

            // 5. Procedi solo se l'email è presente e l'utente NON è già autenticato
            //    (SecurityContextHolder.getContext().getAuthentication() == null
            //     significa che non è ancora stato autenticato in questa richiesta)
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // 6. Carica i dettagli dell'utente dal DB
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // 7. Valida il token
                if (jwtUtil.isTokenValid(jwt, userDetails)) {

                    // 8. Crea l'oggetto di autenticazione Spring Security
                    //    UsernamePasswordAuthenticationToken(principal, credentials, authorities)
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,                          // credentials null: non servono dopo l'autenticazione
                        userDetails.getAuthorities()   // ruoli dell'utente
                    );

                    // Aggiunge dettagli della richiesta (IP, ecc.)
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 9. Imposta l'autenticazione nel SecurityContext
                    //    Da questo momento Spring Security sa chi è l'utente corrente
                    SecurityContextHolder.getContext().setAuthentication(authToken);

                    log.debug("Authenticated user: {} for URI: {}", userEmail, request.getRequestURI());
                }
            }
        } catch (Exception e) {
            log.warn("JWT authentication failed for URI {}: {}", request.getRequestURI(), e.getMessage());
        }

        // 10. Passa al prossimo filtro nella catena
        filterChain.doFilter(request, response);
    }
}
