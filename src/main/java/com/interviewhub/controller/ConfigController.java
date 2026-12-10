package com.interviewhub.controller;

import com.interviewhub.config.WebRtcProperties;
import com.interviewhub.dto.WebRtcConfigResponse;
import com.interviewhub.dto.WebRtcConfigResponse.IceServer;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;

@RestController
@RequiredArgsConstructor
public class ConfigController {
    private final WebRtcProperties rtc;

    @GetMapping("/api/config")
    public WebRtcConfigResponse config() {
        var servers = new ArrayList<IceServer>();
        if (!rtc.stunUrl().isBlank()) servers.add(new IceServer(rtc.stunUrl(), null, null));
        if (!rtc.turnUrl().isBlank()) {
            servers.add(new IceServer(rtc.turnUrl(), rtc.turnUsername(), rtc.turnCredential()));
        }
        return new WebRtcConfigResponse(servers);
    }
}
