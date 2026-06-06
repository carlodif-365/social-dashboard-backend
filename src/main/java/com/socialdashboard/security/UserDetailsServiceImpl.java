package com.socialdashboard.security;

import com.socialdashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SERVICE: UserDetailsServiceImpl
 *
 * Implementazione di UserDetailsService richiesta da Spring Security.
 * Questo metodo viene chiamato da Spring Security durante l'autenticazione
 * per caricare i dettagli dell'utente dal database.
 *
 * Il "username" in Spring Security è il nostro "email".
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Carica l'utente per email.
     * Se non trovato, lancia UsernameNotFoundException.
     *
     * @Transactional(readOnly = true): ottimizza la transazione per sola lettura.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException(
                "Utente non trovato con email: " + email
            ));
    }
}
