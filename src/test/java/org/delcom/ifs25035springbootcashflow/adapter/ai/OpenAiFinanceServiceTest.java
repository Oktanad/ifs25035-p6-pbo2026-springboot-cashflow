package org.delcom.ifs25035springbootcashflow.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25035springbootcashflow.domain.exception.DomainException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiFinanceServiceTest {

    private HttpServer server;
    private int status;
    private String responseBody;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> authHeader = new AtomicReference<>();

    @BeforeEach
    void start() throws IOException {
        status = 200;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private String endpoint() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private OpenAiFinanceService service() {
        return new OpenAiFinanceService(endpoint() + "/", "kunci", "model-x");
    }

    private static String reply(String content) {
        return "{\"choices\":[{\"message\":{\"content\":" + MiniJson.quote(content) + "}}]}";
    }

    @Test
    void parsesTransactionsAndSendsAuthorizedRequest() throws DomainException {
        responseBody = reply("```json\n[{\"description\":\" Gaji \",\"amount\":5000000,\"type\":\"income\"},"
                + "{\"description\":\"Makan\",\"amount\":25000,\"type\":\"EXPENSE\"}]\n```");

        List<AiGeneratedTransaction> result = service().generateTransactions("gaji 5 juta");

        assertEquals(2, result.size());
        assertEquals("Gaji", result.get(0).description());
        assertEquals(5_000_000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
        assertEquals("Bearer kunci", authHeader.get());
        assertTrue(requestBody.get().contains("\"model\":\"model-x\""));
        assertTrue(requestBody.get().contains("gaji 5 juta"));
    }

    @Test
    void failsWhenConfigurationIsIncomplete() {
        assertThrows(DomainException.class,
                () -> new OpenAiFinanceService("", "k", "m").generateTransactions("x"));
        assertThrows(DomainException.class,
                () -> new OpenAiFinanceService("http://x", "", "m").generateTransactions("x"));
        assertThrows(DomainException.class,
                () -> new OpenAiFinanceService("http://x", "k", "").generateTransactions("x"));
    }

    @Test
    void failsOnNon2xxStatus() {
        status = 500;
        responseBody = "{}";
        DomainException ex = assertThrows(DomainException.class, () -> service().generateTransactions("x"));
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void failsWhenServerIsUnreachable() {
        OpenAiFinanceService offline = new OpenAiFinanceService("http://127.0.0.1:1", "k", "m");
        assertThrows(DomainException.class, () -> offline.generateTransactions("x"));
    }

    @Test
    void failsOnInvalidUri() {
        OpenAiFinanceService bad = new OpenAiFinanceService("http://bad host", "k", "m");
        assertThrows(DomainException.class, () -> bad.generateTransactions("x"));
    }

    @Test
    void failsWhenInterrupted() {
        responseBody = reply("[]");
        Thread.currentThread().interrupt();
        try {
            assertThrows(DomainException.class, () -> service().generateTransactions("x"));
        } finally {
            Thread.interrupted(); // bersihkan flag agar tes lain tidak terpengaruh
        }
    }

    @Test
    void failsOnMalformedResponses() {
        for (String body : List.of("bukan json", "{}", "{\"choices\":[]}",
                "{\"choices\":[{}]}", "{\"choices\":[{\"message\":{\"content\":5}}]}")) {
            responseBody = body;
            assertThrows(DomainException.class, () -> service().generateTransactions("x"), body);
        }
    }

    @Test
    void failsWhenContentHasNoArray() {
        responseBody = reply("maaf, tidak bisa");
        assertThrows(DomainException.class, () -> service().generateTransactions("x"));

        responseBody = reply("] terbalik [");
        assertThrows(DomainException.class, () -> service().generateTransactions("x"));
    }

    @Test
    void failsOnInvalidTransactionFields() {
        for (String content : List.of(
                "[\"bukan objek\"]",
                "[{\"amount\":1,\"type\":\"INCOME\"}]",
                "[{\"description\":\"a\",\"type\":\"INCOME\"}]",
                "[{\"description\":\"a\",\"amount\":1}]",
                "[{\"description\":\"a\",\"amount\":1,\"type\":\"LAIN\"}]",
                "[{\"description\":\"a\",\"amount\":1,}]")) {
            responseBody = reply(content);
            assertThrows(DomainException.class, () -> service().generateTransactions("x"), content);
        }
    }
}