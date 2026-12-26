package com.krikbuzz.service;

import com.krikbuzz.dto.SignupRequest;
import com.krikbuzz.entity.AppUser;
import com.krikbuzz.enums.UserRole;
import com.krikbuzz.repository.UserRepository;
import jakarta.validation.Validator;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAccountBootstrap {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    public AdminAccountBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Validator validator) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
    }

    @Transactional
    public void provision(String name, String email, String password) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        SignupRequest credentials = new SignupRequest(name, normalizedEmail, password);
        if (!validator.validate(credentials).isEmpty()) {
            throw new IllegalStateException(
                    "Invalid admin bootstrap configuration; check ADMIN_NAME, ADMIN_EMAIL, and ADMIN_PASSWORD.");
        }

        userRepository.findByEmail(normalizedEmail).ifPresentOrElse(
                user -> {
                    if (user.getRole() != UserRole.ADMIN) {
                        user.promoteToAdmin();
                        userRepository.save(user);
                    }
                },
                () -> userRepository.save(new AppUser(
                        name.trim(),
                        normalizedEmail,
                        passwordEncoder.encode(password),
                        UserRole.ADMIN)));
    }
}
