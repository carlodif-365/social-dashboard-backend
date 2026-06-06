package com.socialdashboard.config;

import com.socialdashboard.entity.Admin;
import com.socialdashboard.entity.Moderator;
import com.socialdashboard.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("admin@socialdashboard.com")) {
            Admin admin = new Admin();
            admin.setFirstName("Super");
            admin.setLastName("Admin");
            admin.setEmail("admin@socialdashboard.com");
            admin.setPassword(passwordEncoder.encode("Admin1234!"));
            admin.setBirthDate(LocalDate.of(1990, 1, 1));
            admin.setBio("Amministratore della piattaforma");
            admin.setDepartment("Engineering");
            admin.setAccessLevel(Admin.AccessLevel.SUPER);
            admin.setEnabled(true);
            admin.setAccountNonLocked(true);
            userRepository.save(admin);
            log.info("Admin creato: admin@socialdashboard.com / Admin1234!");
        }

        if (!userRepository.existsByEmail("mod@socialdashboard.com")) {
            Moderator mod = new Moderator();
            mod.setFirstName("Default");
            mod.setLastName("Moderator");
            mod.setEmail("mod@socialdashboard.com");
            mod.setPassword(passwordEncoder.encode("Mod1234!"));
            mod.setBirthDate(LocalDate.of(1992, 6, 15));
            mod.setBio("Moderatore della piattaforma");
            mod.setAssignedArea("GENERAL");
            mod.setModeratorSince(LocalDateTime.now());
            mod.setEnabled(true);
            mod.setAccountNonLocked(true);
            userRepository.save(mod);
            log.info("Moderatore creato: mod@socialdashboard.com / Mod1234!");
        }
    }
}
