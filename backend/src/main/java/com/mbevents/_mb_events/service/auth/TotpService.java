package com.mbevents._mb_events.service.auth;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.entity.TotpRecoveryCode;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.repository.TotpRecoveryCodeRepository;
import com.mbevents._mb_events.util.TokenHashing;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TotpService {

    private static final int RECOVERY_CODE_COUNT = 10;
    private static final int QR_SIZE = 240;

    private final AppProperties appProperties;
    private final TotpCryptoService totpCryptoService;
    private final TotpRecoveryCodeRepository recoveryCodeRepository;
    private final GoogleAuthenticator googleAuthenticator = new GoogleAuthenticator();
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSecret() {
        GoogleAuthenticatorKey key = googleAuthenticator.createCredentials();
        return key.getKey();
    }

    public String buildOtpAuthUrl(String email, String secret) {
        String issuer = appProperties.getTotp().getIssuer();
        return GoogleAuthenticatorQRGenerator.getOtpAuthTotpURL(issuer, email, new GoogleAuthenticatorKey.Builder(secret).build());
    }

    public String toQrDataUrl(String otpauthUrl) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(otpauthUrl, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception ex) {
            throw new ValidationException("Failed to generate QR code", "TOTP_QR_ERROR");
        }
    }

    public String encryptSecret(String secret) {
        return totpCryptoService.encrypt(secret);
    }

    public String decryptSecret(String encrypted) {
        return totpCryptoService.decrypt(encrypted);
    }

    public boolean verifyTotpCode(String secret, String code) {
        if (!StringUtils.hasText(secret) || !StringUtils.hasText(code)) {
            return false;
        }
        String digits = code.replaceAll("\\s+", "");
        if (!digits.matches("\\d{6}")) {
            return false;
        }
        return googleAuthenticator.authorize(secret, Integer.parseInt(digits));
    }

    @Transactional
    public List<String> replaceRecoveryCodes(User user) {
        recoveryCodeRepository.deleteAllByUserId(user.getId());
        List<String> plaintexts = new ArrayList<>(RECOVERY_CODE_COUNT);
        List<TotpRecoveryCode> entities = new ArrayList<>(RECOVERY_CODE_COUNT);
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String code = generateRecoveryCode();
            plaintexts.add(code);
            entities.add(TotpRecoveryCode.builder()
                    .user(user)
                    .codeHash(TokenHashing.sha256Hex(normalizeRecoveryCode(code)))
                    .build());
        }
        recoveryCodeRepository.saveAll(entities);
        return plaintexts;
    }

    @Transactional
    public boolean consumeRecoveryCode(User user, String rawCode) {
        String normalized = normalizeRecoveryCode(rawCode);
        if (!StringUtils.hasText(normalized)) {
            return false;
        }
        String hash = TokenHashing.sha256Hex(normalized);
        List<TotpRecoveryCode> unused = recoveryCodeRepository.findByUserIdAndUsedAtIsNull(user.getId());
        for (TotpRecoveryCode entry : unused) {
            if (entry.getCodeHash().equals(hash)) {
                entry.setUsedAt(Instant.now());
                recoveryCodeRepository.save(entry);
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void clearRecoveryCodes(User user) {
        recoveryCodeRepository.deleteAllByUserId(user.getId());
    }

    public boolean verifyTotpOrRecovery(User user, String code) {
        if (!StringUtils.hasText(user.getTotpSecretEnc()) || !StringUtils.hasText(code)) {
            return false;
        }
        String trimmed = code.trim();
        String secret = decryptSecret(user.getTotpSecretEnc());
        if (verifyTotpCode(secret, trimmed)) {
            return true;
        }
        return consumeRecoveryCode(user, trimmed);
    }

    private String generateRecoveryCode() {
        // Format: XXXX-XXXX (hex) — easy to type, not a 6-digit TOTP lookalike
        byte[] bytes = new byte[4];
        secureRandom.nextBytes(bytes);
        String hex = bytesToHex(bytes).toUpperCase(Locale.ROOT);
        return hex.substring(0, 4) + "-" + hex.substring(4, 8);
    }

    private static String normalizeRecoveryCode(String code) {
        if (code == null) {
            return "";
        }
        return code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
