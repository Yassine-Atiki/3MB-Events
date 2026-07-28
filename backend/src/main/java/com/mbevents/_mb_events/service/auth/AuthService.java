package com.mbevents._mb_events.service.auth;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.dto.request.auth.ChangePasswordRequest;
import com.mbevents._mb_events.dto.request.auth.GoogleAuthRequest;
import com.mbevents._mb_events.dto.request.auth.LoginRequest;
import com.mbevents._mb_events.dto.request.auth.RefreshTokenRequest;
import com.mbevents._mb_events.dto.request.auth.RegisterRequest;
import com.mbevents._mb_events.dto.response.auth.AuthFlowResponse;
import com.mbevents._mb_events.dto.response.auth.AuthResponse;
import com.mbevents._mb_events.dto.response.auth.TotpEnableResponse;
import com.mbevents._mb_events.dto.response.auth.TotpSetupResponse;
import com.mbevents._mb_events.dto.response.auth.TotpStatusResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.entity.PasswordResetToken;
import com.mbevents._mb_events.entity.RefreshToken;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import com.mbevents._mb_events.exception.ConflictException;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.RateLimitException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.UnauthorizedException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.UserMapper;
import com.mbevents._mb_events.repository.PasswordResetTokenRepository;
import com.mbevents._mb_events.repository.RefreshTokenRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.security.JwtService;
import com.mbevents._mb_events.security.UserPrincipal;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.service.auth.GoogleIdTokenService.GoogleProfile;
import com.mbevents._mb_events.service.organization.OrganizationService;
import com.mbevents._mb_events.util.TokenHashing;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final EmailSender emailSender;
    private final AppProperties appProperties;
    private final GoogleIdTokenService googleIdTokenService;
    private final TotpService totpService;
    private final OrganizationService organizationService;
    private final AdminService adminService;

    private final Map<UUID, AtomicInteger> verifyAttempts = new ConcurrentHashMap<>();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new ConflictException("Email is already registered", "EMAIL_TAKEN");
        }

        UserRole role = request.getRole() == null ? UserRole.ORGANIZER : request.getRole();
        if (role == UserRole.ADMIN) {
            throw new ValidationException("Cannot self-register as ADMIN", "INVALID_ROLE");
        }
        if (role == UserRole.HOST) {
            throw new ValidationException("Host accounts are created by invitation only", "INVALID_ROLE");
        }
        if (!StringUtils.hasText(request.getOrganization())) {
            throw new ValidationException("Organization is required for organizers", "ORGANIZATION_REQUIRED");
        }

        var organization = organizationService.create(request.getOrganization().trim());

        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(role)
                .status(UserStatus.ACTIVE)
                .organization(organization.getName())
                .organizationEntity(organization)
                .phone(request.getPhone())
                .build();
        user = userRepository.save(user);
        adminService.log(user, "USER_REGISTERED", "User", user.getId().toString(),
                Map.of(
                        "email", user.getEmail(),
                        "role", user.getRole().name(),
                        "organization", user.getOrganization(),
                        "provider", "password"
                ));

        return issueTokens(user);
    }

    @Transactional
    public AuthFlowResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (user.getStatus() == UserStatus.SUSPENDED || user.getStatus() == UserStatus.INACTIVE) {
            throw new ForbiddenException("This account has been disabled", "ACCOUNT_DISABLED");
        }
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            if (user.getRole() == UserRole.HOST) {
                throw new ForbiddenException(
                        "Activez votre compte via le lien reçu par e-mail",
                        "HOST_ACTIVATION_REQUIRED");
            }
            throw new ForbiddenException("Account pending verification", "ACCOUNT_PENDING");
        }

        if (!StringUtils.hasText(user.getPasswordHash())) {
            throw new UnauthorizedException("Utilisez Continuer avec Google", "USE_GOOGLE_SIGN_IN");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        return completePrimaryAuth(user);
    }

    @Transactional
    public AuthFlowResponse loginWithGoogle(GoogleAuthRequest request) {
        GoogleProfile profile = googleIdTokenService.verify(request.getIdToken());

        boolean created = false;
        User user = userRepository.findByGoogleSubject(profile.subject())
                .orElse(null);

        if (user == null) {
            user = userRepository.findByEmailIgnoreCase(profile.email()).orElse(null);
            if (user != null) {
                user.setGoogleSubject(profile.subject());
                softFillProfile(user, profile);
            } else {
                user = createGoogleUser(profile, request);
                created = true;
            }
        } else {
            softFillProfile(user, profile);
        }

        if (user.getStatus() == UserStatus.SUSPENDED || user.getStatus() == UserStatus.INACTIVE) {
            throw new ForbiddenException("This account has been disabled", "ACCOUNT_DISABLED");
        }
        if (user.getRole() == UserRole.HOST) {
            throw new ForbiddenException("Les comptes hôte utilisent l'activation par e-mail", "USE_PASSWORD_SIGN_IN");
        }
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            throw new ForbiddenException("Account pending verification", "ACCOUNT_PENDING");
        }

        user = userRepository.save(user);
        if (created) {
            adminService.log(user, "USER_REGISTERED", "User", user.getId().toString(),
                    Map.of(
                            "email", user.getEmail(),
                            "role", user.getRole().name(),
                            "organization", user.getOrganization() == null ? "" : user.getOrganization(),
                            "provider", "google"
                    ));
        }
        return completePrimaryAuth(user);
    }

    private AuthFlowResponse completePrimaryAuth(User user) {
        // Reload so we always read the committed totp_enabled flag from the DB.
        User fresh = userRepository.findById(user.getId()).orElse(user);
        if (fresh.isTotpEnabled()) {
            return AuthFlowResponse.challenge(jwtService.createPreAuthToken(fresh.getId()));
        }
        fresh.setLastLoginAt(Instant.now());
        fresh = userRepository.save(fresh);
        return AuthFlowResponse.session(issueTokens(fresh));
    }

    @Transactional
    public AuthResponse verifyTotpLogin(String preAuthToken, String code) {
        UUID userId;
        try {
            userId = jwtService.parsePreAuthUserId(preAuthToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("Session 2FA expirée ou invalide", "INVALID_PRE_AUTH_TOKEN");
        }

        ensureVerifyAttempts(userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Session 2FA invalide", "INVALID_PRE_AUTH_TOKEN"));

        if (!user.isTotpEnabled()) {
            throw new ValidationException("La 2FA n'est pas activée sur ce compte", "TOTP_NOT_ENABLED");
        }

        if (!totpService.verifyTotpOrRecovery(user, code)) {
            registerFailedVerify(userId);
            throw new UnauthorizedException("Code 2FA invalide", "INVALID_TOTP_CODE");
        }

        verifyAttempts.remove(userId);
        user.setLastLoginAt(Instant.now());
        user = userRepository.save(user);
        return issueTokens(user);
    }

    private void ensureVerifyAttempts(UUID userId) {
        AtomicInteger attempts = verifyAttempts.computeIfAbsent(userId, id -> new AtomicInteger(0));
        if (attempts.get() >= appProperties.getTotp().getMaxVerifyAttempts()) {
            throw new RateLimitException(
                    "Trop de tentatives. Réessayez plus tard ou reconnectez-vous.",
                    "TOO_MANY_2FA_ATTEMPTS"
            );
        }
    }

    private void registerFailedVerify(UUID userId) {
        verifyAttempts.computeIfAbsent(userId, id -> new AtomicInteger(0)).incrementAndGet();
    }

    @Transactional
    public TotpSetupResponse setupTotp(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.isTotpEnabled()) {
            throw new ConflictException("La 2FA est déjà activée", "TOTP_ALREADY_ENABLED");
        }

        String secret = totpService.generateSecret();
        user.setTotpSecretEnc(totpService.encryptSecret(secret));
        user.setTotpEnabled(false);
        user.setTotpEnabledAt(null);
        userRepository.save(user);

        String otpauthUrl = totpService.buildOtpAuthUrl(user.getEmail(), secret);
        return new TotpSetupResponse(secret, otpauthUrl, totpService.toQrDataUrl(otpauthUrl));
    }

    @Transactional
    public TotpEnableResponse enableTotp(UUID userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.isTotpEnabled()) {
            throw new ConflictException("La 2FA est déjà activée", "TOTP_ALREADY_ENABLED");
        }
        if (!StringUtils.hasText(user.getTotpSecretEnc())) {
            throw new ValidationException("Lancez d'abord la configuration 2FA", "TOTP_SETUP_REQUIRED");
        }

        String secret = totpService.decryptSecret(user.getTotpSecretEnc());
        if (!totpService.verifyTotpCode(secret, code)) {
            throw new ValidationException("Code 2FA invalide", "INVALID_TOTP_CODE");
        }

        user.setTotpEnabled(true);
        user.setTotpEnabledAt(Instant.now());
        userRepository.saveAndFlush(user);

        List<String> recoveryCodes = totpService.replaceRecoveryCodes(user);
        return new TotpEnableResponse(recoveryCodes);
    }

    @Transactional
    public void disableTotp(UUID userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.isTotpEnabled()) {
            throw new ValidationException("La 2FA n'est pas activée", "TOTP_NOT_ENABLED");
        }

        if (!totpService.verifyTotpOrRecovery(user, code)) {
            throw new ValidationException("Code 2FA invalide", "INVALID_TOTP_CODE");
        }

        user.setTotpEnabled(false);
        user.setTotpSecretEnc(null);
        user.setTotpEnabledAt(null);
        userRepository.save(user);
        totpService.clearRecoveryCodes(user);
    }

    public TotpStatusResponse totpStatus(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new TotpStatusResponse(user.isTotpEnabled());
    }

    private User createGoogleUser(GoogleProfile profile, GoogleAuthRequest request) {
        UserRole role = request.getRole() == null ? UserRole.ORGANIZER : request.getRole();
        if (role == UserRole.ADMIN) {
            throw new ValidationException("Cannot self-register as ADMIN", "INVALID_ROLE");
        }

        String firstName = StringUtils.hasText(profile.givenName())
                ? profile.givenName().trim()
                : defaultFirstName(profile.email());
        String lastName = StringUtils.hasText(profile.familyName())
                ? profile.familyName().trim()
                : ".";

        var organization = StringUtils.hasText(request.getOrganization())
                ? organizationService.create(request.getOrganization().trim())
                : null;

        return User.builder()
                .email(profile.email())
                .passwordHash(null)
                .googleSubject(profile.subject())
                .firstName(firstName)
                .lastName(lastName)
                .role(role)
                .status(UserStatus.ACTIVE)
                .organization(organization == null ? null : organization.getName())
                .organizationEntity(organization)
                .avatarUrl(StringUtils.hasText(profile.pictureUrl()) ? profile.pictureUrl() : null)
                .build();
    }

    private void softFillProfile(User user, GoogleProfile profile) {
        if (!StringUtils.hasText(user.getFirstName()) && StringUtils.hasText(profile.givenName())) {
            user.setFirstName(profile.givenName().trim());
        }
        if ((!StringUtils.hasText(user.getLastName()) || ".".equals(user.getLastName()))
                && StringUtils.hasText(profile.familyName())) {
            user.setLastName(profile.familyName().trim());
        }
        if (!StringUtils.hasText(user.getAvatarUrl()) && StringUtils.hasText(profile.pictureUrl())) {
            user.setAvatarUrl(profile.pictureUrl());
        }
    }

    private static String defaultFirstName(String email) {
        int at = email.indexOf('@');
        String local = at > 0 ? email.substring(0, at) : email;
        return StringUtils.hasText(local) ? local : "Utilisateur";
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String plaintext = request.getRefreshToken();
        String hash = TokenHashing.sha256Hex(plaintext);

        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token", "INVALID_REFRESH_TOKEN"));

        if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Invalid refresh token", "INVALID_REFRESH_TOKEN");
        }

        User user = refreshToken.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Invalid refresh token", "INVALID_REFRESH_TOKEN");
        }

        String accessToken = jwtService.createAccessToken(UserPrincipal.from(user));

        return AuthResponse.builder()
                .user(userMapper.toResponse(user))
                .accessToken(accessToken)
                .refreshToken(plaintext)
                .build();
    }

    @Transactional
    public void logout(String refreshToken, UUID currentUserId) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            String hash = TokenHashing.sha256Hex(refreshToken);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        } else if (currentUserId != null) {
            refreshTokenRepository.revokeAllByUserId(currentUserId);
        }
    }

    public UserResponse me(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }

    @Transactional
    public void forgotPassword(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            String plaintext = generateOpaqueToken();
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .user(user)
                    .tokenHash(TokenHashing.sha256Hex(plaintext))
                    .expiresAt(Instant.now().plus(Duration.ofHours(1)))
                    .used(false)
                    .build();
            passwordResetTokenRepository.save(resetToken);

            String resetLink = appProperties.getFrontendUrl() + "/auth/reinitialiser/" + plaintext;
            emailSender.send(
                    user.getEmail(),
                    "Reset your 3MB Events password",
                    "Click the link below to reset your password (valid for 1 hour):\n" + resetLink
            );
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        String hash = TokenHashing.sha256Hex(token);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ValidationException("Invalid or expired reset token", "INVALID_RESET_TOKEN"));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ValidationException("Invalid or expired reset token", "INVALID_RESET_TOKEN");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!StringUtils.hasText(user.getPasswordHash())) {
            throw new ValidationException(
                    "Ce compte utilise Google. Définissez un mot de passe via « Mot de passe oublié ».",
                    "OAUTH_ONLY_ACCOUNT"
            );
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect", "INVALID_PASSWORD");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = UserPrincipal.from(user);
        String accessToken = jwtService.createAccessToken(principal);
        String plaintextRefresh = generateOpaqueToken();

        Duration refreshTtl = JwtService.parseDuration(appProperties.getRefresh().getTtl());
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(TokenHashing.sha256Hex(plaintextRefresh))
                .expiresAt(Instant.now().plus(refreshTtl))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .user(userMapper.toResponse(user))
                .accessToken(accessToken)
                .refreshToken(plaintextRefresh)
                .build();
    }

    private String generateOpaqueToken() {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String randomPart = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        return UUID.randomUUID() + "." + randomPart;
    }
}
