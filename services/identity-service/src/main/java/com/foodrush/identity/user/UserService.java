package com.foodrush.identity.user;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private static final Set<Role> SELF_REGISTRATION_ROLES =
            EnumSet.of(Role.CUSTOMER, Role.RESTAURANT_OWNER, Role.DELIVERY_PARTNER);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        Role role = request.role() == null ? Role.CUSTOMER : request.role();
        if (!SELF_REGISTRATION_ROLES.contains(role)) {
            throw new RoleNotAllowedException(role);
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                role);

        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // Two requests with the same email passed the check above at the same
            // moment. The unique index in the database caught the loser.
            throw new EmailAlreadyExistsException();
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return userRepository.findById(id)
                .map(UserResponse::from)
                .orElseThrow(UserNotFoundException::new);
    }
}
