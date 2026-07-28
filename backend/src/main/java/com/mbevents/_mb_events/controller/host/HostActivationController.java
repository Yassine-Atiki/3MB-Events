package com.mbevents._mb_events.controller.host;

import com.mbevents._mb_events.dto.request.host.ActivateHostRequest;
import com.mbevents._mb_events.dto.response.host.HostActivationInfoResponse;
import com.mbevents._mb_events.service.host.HostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/host-activation")
@RequiredArgsConstructor
public class HostActivationController {

    private final HostService hostService;

    @GetMapping("/{token}")
    public HostActivationInfoResponse getInfo(@PathVariable String token) {
        return hostService.getActivationInfo(token);
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@Valid @RequestBody ActivateHostRequest request) {
        hostService.activateHost(request);
    }
}
