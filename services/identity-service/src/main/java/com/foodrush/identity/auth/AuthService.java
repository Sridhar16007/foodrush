package com.foodrush.identity.auth;

import com.foodrush.identity.user.User;
import com.foodrush.identity.user.UserRepository;
import com.foodrush.identity.user.UserStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        // Used to spend the same time on unknown emails as on known ones.
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    // Deliberately not @Transactional: the DB connection is released after the
    // lookup, before the slow password check.
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Optional<User> found = userRepository.findByEmail(email);

        String hashToCheck = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hashToCheck);

        if (found.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }

        User user = found.get();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountDisabledException();
        }
        return tokenService.issueAccessToken(user.getId(), user.getRole());
    }
}
