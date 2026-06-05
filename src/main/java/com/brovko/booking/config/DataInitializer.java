package com.brovko.booking.config;

import com.brovko.booking.model.User;
import com.brovko.booking.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        logger.info("Starting DataInitializer");

        if (userRepository.findByUsername("123").isEmpty()) {
            User user = new User();
            user.setUsername("123");
            user.setPassword(passwordEncoder.encode("password"));
            userRepository.save(user);
        }
        
        if (userRepository.findByUsername("456").isEmpty()) {
            User user = new User();
            user.setUsername("456");
            user.setPassword(passwordEncoder.encode("password"));
            userRepository.save(user);
        }
    }
}
