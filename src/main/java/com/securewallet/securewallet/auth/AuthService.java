package com.securewallet.securewallet.auth;
import com.securewallet.securewallet.auth.dto.*;
import com.securewallet.securewallet.exception.DuplicateEmailException;
import com.securewallet.securewallet.user.*;
import com.securewallet.securewallet.wallet.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(request.getEmail());
        }

        // Create user
        User user = User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .role(User.Role.USER)
            .active(true)
            .build();
        user = userRepository.save(user);

        // Auto-create wallet for new user
        Wallet wallet = Wallet.builder()
            .user(user)
            .currency("INR")
            .build();
        walletRepository.save(wallet);

        log.info("New user registered: {} with wallet created", user.getEmail());

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getRole().name(),
                                "Registration successful");
    }

    public AuthResponse login(LoginRequest request) {
        // This throws BadCredentialsException if wrong
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail()).orElseThrow();
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());

        log.info("User logged in: {}", user.getEmail());
        return new AuthResponse(token, user.getEmail(), user.getRole().name(), "Login successful");
    }
}