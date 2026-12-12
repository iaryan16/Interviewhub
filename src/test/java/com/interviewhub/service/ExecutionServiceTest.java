package com.interviewhub.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewhub.client.Judge0Client;
import com.interviewhub.config.Judge0Properties;
import com.interviewhub.dto.execution.*;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.*;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.RoomService;
import com.interviewhub.websocket.RoomSessionRegistry;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExecutionServiceTest {
    private final AtomicInteger calls = new AtomicInteger();
    private HttpServer server;
    private String url;
    private volatile String body;
    private volatile String response;
    private final RunRequest request = new RunRequest("print(input())", 71, "Hi");

    @BeforeEach
    void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/submissions", exchange -> {
            String result;
            int n = calls.incrementAndGet();
            if (exchange.getRequestMethod().equals("POST")) {
                body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                result = "{\"token\":\"submission-id\"}";
            } else if (n == 2 || response == null) {
                result = "{\"status\":{\"id\":2}}";
            } else {
                result = response;
            }
            byte[] bytes = result.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() { server.stop(0); }

    private Judge0Client client(int ms) {
        return new Judge0Client(new Judge0Properties(url, "", ms), new ObjectMapper());
    }

    @Test
    void submitsOnceAndSharesAfterCheckingMembership() throws Exception {
        response = """
            {"stdout":"SGkK","time":"0.012","status":{"id":3,"description":"Accepted"}}
            """;
        var rooms = mock(RoomService.class);
        var sessions = mock(RoomSessionRegistry.class);
        var user = new UserPrincipal(1, "Tester", Role.CANDIDATE);
        when(rooms.get(5, user)).thenReturn(new RoomResponse(5, "CODE", 2, 1L, RoomStatus.ACTIVE, null, null));
        var result = new ExecutionService(client(4000), rooms, sessions).run(request, 5L, user);
        assertThat(result.stdout()).isEqualTo("Hi\n");
        assertThat(result.time()).isEqualTo("0.012");
        assertThat(calls.get()).isEqualTo(3);
        var submitted = new ObjectMapper().readTree(body);
        assertThat(submitted.get("stdin").asText()).isEqualTo("SGk=");
        assertThat(submitted.get("enable_network").asBoolean()).isFalse();
        verify(sessions).shareResult(5, 1, result);
    }

    @Test
    void decodesCompilerAndRuntimeDiagnostics() {
        response = """
            {"stderr":"ZXJy","compile_output":"YmFk","status":{"id":6,"description":"Compilation Error"}}
            """;
        RunResponse result = client(4000).execute(request);
        assertThat(result.stderr()).isEqualTo("err");
        assertThat(result.compileOutput()).isEqualTo("bad");
    }

    @Test
    void boundsPollingAndHandlesUnconfiguredService() {
        assertThatThrownBy(() -> client(120).execute(request)).hasMessageContaining("504");
        url = "";
        assertThatThrownBy(() -> client(120).execute(request)).hasMessageContaining("503");
    }
}
