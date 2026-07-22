package com.mbevents._mb_events.controller.auth;

import com.mbevents._mb_events.dto.request.auth.ChangePasswordRequest;
import com.mbevents._mb_events.dto.request.auth.ForgotPasswordRequest;
import com.mbevents._mb_events.dto.request.auth.GoogleAuthRequest;
import com.mbevents._mb_events.dto.request.auth.LoginRequest;
import com.mbevents._mb_events.dto.request.auth.LogoutRequest;
import com.mbevents._mb_events.dto.request.auth.RefreshTokenRequest;
import com.mbevents._mb_events.dto.request.auth.RegisterRequest;
import com.mbevents._mb_events.dto.request.auth.ResetPasswordRequest;
import com.mbevents._mb_events.dto.request.auth.TotpCodeRequest;
import com.mbevents._mb_events.dto.request.auth.TotpVerifyRequest;
import com.mbevents._mb_events.dto.response.auth.AuthFlowResponse;
import com.mbevents._mb_events.dto.response.auth.AuthResponse;
import com.mbevents._mb_events.dto.response.auth.TotpEnableResponse;
import com.mbevents._mb_events.dto.response.auth.TotpSetupResponse;
import com.mbevents._mb_events.dto.response.auth.TotpStatusResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.security.UserPrincipal;
import com.mbevents._mb_events.service.auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final OwnershipGuard ownershipGuard;

    @PostMapping("/login")
    public AuthFlowResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/google")
    public AuthFlowResponse google(@Valid @RequestBody GoogleAuthRequest request) {
        return authService.loginWithGoogle(request);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/logout")
    public void logout(@RequestBody(required = false) LogoutRequest request) {
        String refreshToken = request == null ? null : request.getRefreshToken();
        authService.logout(refreshToken, currentUserIdOrNull());
    }

    @GetMapping("/me")
    public UserResponse me() {
        return authService.me(ownershipGuard.currentUserId());
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/forgot-password")
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
    }

    @PostMapping("/reset-password")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.getToken(), request.getNewPassword());
    }

    @PostMapping("/change-password")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(ownershipGuard.currentUserId(), request);
    }

    @PostMapping("/2fa/verify")
    public AuthResponse verify2fa(@Valid @RequestBody TotpVerifyRequest request) {
        return authService.verifyTotpLogin(request.getPreAuthToken(), request.getCode());
    }

    @PostMapping("/2fa/setup")
    public TotpSetupResponse setup2fa() {
        return authService.setupTotp(ownershipGuard.currentUserId());
    }

    @PostMapping("/2fa/enable")
    public TotpEnableResponse enable2fa(@Valid @RequestBody TotpCodeRequest request) {
        return authService.enableTotp(ownershipGuard.currentUserId(), request.getCode());
    }

    @PostMapping("/2fa/disable")
    public void disable2fa(@Valid @RequestBody TotpCodeRequest request) {
        authService.disableTotp(ownershipGuard.currentUserId(), request.getCode());
    }

    @GetMapping("/2fa/status")
    public TotpStatusResponse totpStatus() {
        return authService.totpStatus(ownershipGuard.currentUserId());
    }

    private UUID currentUserIdOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        return null;
    }
}
