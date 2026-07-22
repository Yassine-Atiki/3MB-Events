package com.mbevents._mb_events.controller.registration;

import com.mbevents._mb_events.dto.request.registration.PublicCreateRegistrationRequest;
import com.mbevents._mb_events.dto.response.registration.PublicRegistrationInfoResponse;
import com.mbevents._mb_events.dto.response.registration.PublicRegistrationResultResponse;
import com.mbevents._mb_events.dto.response.registration.RegistrationResponse;
import com.mbevents._mb_events.service.registration.PublicRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/registrations")
@RequiredArgsConstructor
public class PublicRegistrationController {

    private final PublicRegistrationService publicRegistrationService;

    @GetMapping("/{token}")
    public PublicRegistrationInfoResponse getInfo(@PathVariable String token) {
        return publicRegistrationService.getByToken(token);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{token}")
    public PublicRegistrationResultResponse register(
            @PathVariable String token,
            @Valid @RequestBody PublicCreateRegistrationRequest request
    ) {
        return publicRegistrationService.register(token, request);
    }

    @GetMapping("/{token}/checkout/confirm")
    public RegistrationResponse confirmCheckout(
            @PathVariable String token,
            @RequestParam("session_id") String sessionId
    ) {
        return publicRegistrationService.confirmCheckout(token, sessionId);
    }
}
