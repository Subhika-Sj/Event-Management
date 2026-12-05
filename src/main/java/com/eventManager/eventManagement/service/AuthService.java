package com.eventManager.eventManagement.service;

import com.eventManager.eventManagement.dto.auth.*;
import com.eventManager.eventManagement.entity.User;
import com.eventManager.eventManagement.repository.UserRepository;
import com.eventManager.eventManagement.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory
            .getLogger(AuthService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RedisTemplate<String, String> redisTemplate;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuthenticationManager authenticationManager, RedisTemplate<String, String> redisTemplate,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.redisTemplate = redisTemplate;
        this.emailService = emailService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .isVerified(false)
                .build();

        userRepository.save(user);
        logger.info("New user registered: {} with role: {}",
                user.getEmail(), user.getRole());
        String verificationToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                "email:verify:" + verificationToken,
                user.getEmail(),
                15,
                TimeUnit.MINUTES
        );
        // TODO: send verification email
        emailService.sendVerificationEmail(user.getEmail(), verificationToken);
        System.out.println("Verification token: " + verificationToken);

        return AuthResponse.builder()
                .email(user.getEmail())
                .role(user.getRole().name())
                .message("Registration successful. Please verify your email.")
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.getIsVerified()) {
            throw new RuntimeException("Please verify your email first");
        }

        String accessToken = jwtService.generateToken(user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(user.getEmail());
        redisTemplate.opsForValue().set(
                "refresh:" + user.getEmail(),
                refreshToken,
                7,
                TimeUnit.DAYS
        );
        logger.info("User logged in: {}", user.getEmail());
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .email(user.getEmail())
                .role(user.getRole().name())
                .message("Login successful")
                .build();
    }

    public AuthResponse verifyEmail(String token) {
        String email = redisTemplate.opsForValue()
                .get("email:verify:" + token);
        if (email == null) {
            throw new RuntimeException("Invalid or expired verification token");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsVerified(true);
        userRepository.save(user);
        redisTemplate.delete("email:verify:" + token);
        return AuthResponse.builder()
                .email(user.getEmail())
                .role(user.getRole().name())
                .message("Email verified successfully. You can now login.")
                .build();
    }

    public AuthResponse forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        String resetToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                "password:reset:" + resetToken,
                user.getEmail(),
                15,
                TimeUnit.MINUTES
        );
        emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
        return AuthResponse.builder()
                .message("Password reset link sent to your email.")
                .build();
    }

    public AuthResponse resetPassword(String token, String newPassword) {
        String email = redisTemplate.opsForValue()
                .get("password:reset:" + token);
        if (email == null) {
            throw new RuntimeException("Invalid or expired reset token");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        // Delete token after use — single use
        redisTemplate.delete("password:reset:" + token);
        return AuthResponse.builder()
                .email(user.getEmail())
                .message("Password reset successful. Please login.")
                .build();
    }

    public AuthResponse logout(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            String email = jwtService.extractUsername(token);
            // Blacklist access token in Redis until expiry
            redisTemplate.opsForValue().set(
                    "blacklist:" + token,
                    email,
                    86400,
                    TimeUnit.SECONDS
            );
            // Delete refresh token
            redisTemplate.delete("refresh:" + email);
            logger.info("User logged out: {}", email);
        }
        return AuthResponse.builder()
                .message("Logged out successfully.")
                .build();
    }

    public String deleteUser(String email){
        User user = userRepository.findByEmail(email).orElseThrow(()->new RuntimeException("User not found"));
        userRepository.delete(user);
        return "User is deleted";
    }
}