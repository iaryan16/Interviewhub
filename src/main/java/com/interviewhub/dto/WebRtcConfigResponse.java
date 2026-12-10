package com.interviewhub.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public record WebRtcConfigResponse(List<IceServer> iceServers) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record IceServer(String urls, String username, String credential) {}
}
