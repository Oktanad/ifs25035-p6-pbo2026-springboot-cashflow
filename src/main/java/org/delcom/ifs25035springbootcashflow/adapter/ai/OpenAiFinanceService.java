package org.delcom.ifs25035springbootcashflow.adapter.ai;

import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25035springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25035springbootcashflow.domain.repository.IFinanceAiService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Adapter HTTP ke API OpenAI-compatible (POST {endpoint}/chat/completions). */
public class OpenAiFinanceService implements IFinanceAiService {

    static final String SYSTEM_PROMPT =
            "Kamu adalah asisten pencatat keuangan. Ubah teks pengguna menjadi daftar transaksi. "
                    + "Balas HANYA dengan JSON array tanpa teks lain, dengan bentuk: "
                    + "[{\"description\":\"keterangan singkat\",\"amount\":15000,\"type\":\"INCOME atau EXPENSE\"}]. "
                    + "amount adalah bilangan bulat rupiah lebih dari 0. type hanya INCOME (pemasukan) atau EXPENSE (pengeluaran).";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient client;

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (endpoint.isBlank() || apiKey.isBlank() || model.isBlank()) {
            throw new DomainException("Konfigurasi OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL belum lengkap");
        }
        String body = "{\"model\":" + MiniJson.quote(model)
                + ",\"temperature\":0.2,\"messages\":["
                + "{\"role\":\"system\",\"content\":" + MiniJson.quote(SYSTEM_PROMPT) + "},"
                + "{\"role\":\"user\",\"content\":" + MiniJson.quote(prompt) + "}]}";
        String responseBody = send(body);
        return parseTransactions(extractContent(responseBody));
    }

    private String send(String body) throws DomainException {
        String base = endpoint;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String url = base + "/chat/completions";
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new DomainException("Gagal menghubungi layanan AI: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke layanan AI dibatalkan", e);
        }
        if (response.statusCode() / 100 != 2) {
            throw new DomainException("Layanan AI menolak permintaan (HTTP " + response.statusCode() + ")");
        }
        return response.body();
    }

    private String extractContent(String responseBody) throws DomainException {
        try {
            Map<?, ?> root = (Map<?, ?>) MiniJson.parse(responseBody);
            List<?> choices = (List<?>) root.get("choices");
            Map<?, ?> message = (Map<?, ?>) ((Map<?, ?>) choices.get(0)).get("message");
            return (String) message.get("content");
        } catch (ClassCastException | IndexOutOfBoundsException | NullPointerException
                 | IllegalArgumentException e) {
            throw new DomainException("Format respons AI tidak valid", e);
        }
    }

    private List<AiGeneratedTransaction> parseTransactions(String content) throws DomainException {
        // ambil bagian array saja (model kadang membungkus dengan ```json ... ```)
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new DomainException("AI tidak mengembalikan daftar transaksi");
        }
        List<AiGeneratedTransaction> result = new ArrayList<>();
        try {
            List<?> array = (List<?>) MiniJson.parse(content.substring(start, end + 1));
            for (Object element : array) {
                Map<?, ?> m = (Map<?, ?>) element;
                String description = ((String) m.get("description")).trim();
                long amount = ((Number) m.get("amount")).longValue();
                TransactionType type =
                        TransactionType.valueOf(((String) m.get("type")).trim().toUpperCase(Locale.ROOT));
                result.add(new AiGeneratedTransaction(description, amount, type));
            }
        } catch (ClassCastException | NullPointerException | IllegalArgumentException e) {
            throw new DomainException("Format hasil AI tidak valid", e);
        }
        return result;
    }
}