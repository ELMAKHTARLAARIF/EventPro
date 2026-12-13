package com.eventpro.service;

import com.eventpro.dto.authentication.AuthResponse;
import com.eventpro.dto.authentication.LoginRequest;
import com.eventpro.dto.authentication.RefreshTokenRequest;
import com.eventpro.dto.authentication.RegisterRequest;
import com.eventpro.entity.Client;
import com.eventpro.entity.Organisateur;
import com.eventpro.entity.User;
import com.eventpro.enums.Role;
import com.eventpro.exception.EmailAlreadyUsedException;
import com.eventpro.exception.RoleNotAllowedException;
import com.eventpro.repository.UserRepository;
import com.eventpro.security.AppUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // The user chooses their account type; the server only accepts the public ones.
        Role role = request.role();

        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyUsedException();
        }

        User user = userBuilderFor(role)
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .prenom(request.firstName().trim())
                .nom(request.lastName().trim())
                .role(role)
                .enabled(true)
                .build();

        user = userRepository.save(user);

        String refreshToken = refreshTokenService.createRefreshToken(user);
        return buildResponse(AppUserPrincipal.from(user), refreshToken);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // Throws BadCredentialsException / DisabledException -> JSON 401
        Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));

        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        User userRef = userRepository.getReferenceById(principal.getId());
        String refreshToken = refreshTokenService.createRefreshToken(userRef);
        return buildResponse(principal, refreshToken);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshTokenService.RotationResult result = refreshTokenService.rotate(request.refreshToken());
        return buildResponse(AppUserPrincipal.from(result.user()), result.refreshToken());
    }

    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    private User.UserBuilder<?, ?> userBuilderFor(Role role) {
        if (role == null) {
            throw new RoleNotAllowedException("Le rôle est obligatoire (CLIENT ou ORGANIZER)");
        }
        return switch (role) {
            case Client -> Client.builder();
            case ORGANIZER -> Organisateur.builder();
            default -> throw new RoleNotAllowedException(
                    "Seuls les rôles CLIENT et ORGANIZER sont autorisés à l'inscription");
        };
    }

    private AuthResponse buildResponse(AppUserPrincipal principal, String refreshToken) {
        return new AuthResponse(
                jwtService.generateAccessToken(principal),
                refreshToken,
                "Bearer",
                jwtService.getAccessExpirationMs() / 1000,
                refreshTokenService.getRefreshExpirationMs() / 1000,
                new AuthResponse.UserInfo(principal.getId(), principal.getEmail(), principal.getRole()));
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}