package com.interviewhub.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewhub.config.Judge0Properties;
import com.interviewhub.dto.execution.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.*;

@Component
@Slf4j
public class Judge0Client {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final Judge0Properties config;
    private final ObjectMapper json;

    public Judge0Client(Judge0Properties config, ObjectMapper json) {
        this.config = config;
        this.json = json;
    }

    public RunResponse execute(RunRequest request) {
        if (config.baseUrl().isBlank()) throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Judge0 is not configured");
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(config.timeoutMs());
        try {
            // Submit once. Retrying a POST on a slow network can execute the same code twice.
            String payload = json.writeValueAsString(Map.of("source_code", encode(request.code()),
                    "language_id", request.languageId(), "stdin", encode(request.stdin()),
                    "enable_network", false));
            String token = exchange("?base64_encoded=true&wait=false", payload, deadline).token();
            if (token == null || !token.matches("[a-zA-Z0-9_-]+")) throw new IOException("Missing submission ID");
            String path = "/" + token + "?base64_encoded=true&fields=stdout,stderr,compile_output,message,time,status";
            while (true) {
                Judge0Response row = exchange(path, null, deadline);
                if (row.status() == null || row.status().id() < 1) throw new IOException("Missing status");
                if (row.status().id() > 2) {
                    log.info("Judge0 completed language {} with status {}", request.languageId(), row.status().id());
                    String error = row.stderr() == null ? row.message() : row.stderr();
                    return new RunResponse(decode(row.stdout()), decode(error), decode(row.compileOutput()),
                            row.time(), row.status().description());
                }
                Thread.sleep(Math.min(350, config.timeoutMs()));
            }
        } catch (HttpTimeoutException e) {
            throw new ResponseStatusException(GATEWAY_TIMEOUT, "Judge0 timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Execution interrupted");
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Judge0 request failed ({})", e.getClass().getSimpleName());
            throw new ResponseStatusException(BAD_GATEWAY, "Judge0 unavailable or invalid response");
        }
    }

    private Judge0Response exchange(String suffix, String payload, long deadline) throws IOException, InterruptedException {
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) throw new HttpTimeoutException("Deadline exceeded");
        URI uri = URI.create(config.baseUrl().replaceFirst("/+$", "") + "/submissions" + suffix);
        var builder = HttpRequest.newBuilder(uri).timeout(Duration.ofNanos(remaining))
                .header("Content-Type", "application/json");
        if (!config.apiKey().isBlank()) builder.header("X-Auth-Token", config.apiKey());
        if (payload != null) builder.POST(HttpRequest.BodyPublishers.ofString(payload));
        var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 422) throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "Judge0 rejected submission");
        if (response.statusCode() / 100 != 2) throw new IOException("Judge0 HTTP " + response.statusCode());
        var row = json.readValue(response.body(), Judge0Response.class);
        if (row == null) throw new IOException("Empty result");
        return row;
    }

    private String encode(String input) {
        return input == null ? "" : Base64.getEncoder().encodeToString(input.getBytes(UTF_8));
    }

    private String decode(String encoded) {
        if (encoded == null) return null;
        String value = new String(Base64.getMimeDecoder().decode(encoded), UTF_8);
        return value.length() <= 12000 ? value : value.substring(0, 12000) + "\n[truncated]";
    }
}
