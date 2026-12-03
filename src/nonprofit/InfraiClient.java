package nonprofit;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";
    // Authorization: Bearer " + apiKey
    private static final Pattern OK = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR_CODE = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final HttpClient http;
    private final String apiKey;

    public InfraiClient() {
        apiKey = System.getenv("INFRAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public String flagValue(String key, String userId) throws IOException, InterruptedException {
        String path = "/v1/flags/get_value/" + encode(key) + "?user_id=" + encode(userId);
        return call("GET", path);
    }

    public String user(String userId) throws IOException, InterruptedException {
        return call("GET", "/v1/auth/user/get/" + encode(userId));
    }

    private String call(String method, String path) throws IOException, InterruptedException {
        long delay = 250;
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + apiKey)
                    .method(method, HttpRequest.BodyPublishers.noBody()).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            Matcher ok = OK.matcher(body);
            if (!ok.find()) throw new IOException("Infrai response did not contain an envelope");
            if ("false".equals(ok.group(1))) {
                Matcher code = ERROR_CODE.matcher(body);
                throw new InfraiException(code.find() ? code.group(1) : "REQUEST_REJECTED", response.statusCode());
            }
            if (response.statusCode() >= 200 && response.statusCode() < 300) return body;
            if (response.statusCode() == 429 && attempt < 3) {
                Thread.sleep(retryDelay(response, delay));
                delay *= 2;
                continue;
            }
            throw new IOException("Infrai transport status " + response.statusCode());
        }
        throw new IOException("Infrai request exhausted retries");
    }

    private static long retryDelay(HttpResponse<String> response, long fallback) {
        return response.headers().firstValue("Retry-After").map(value -> {
            try { return Long.parseLong(value) * 1000; } catch (NumberFormatException ignored) { return fallback; }
        }).orElse(fallback);
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static final class InfraiException extends IOException {
        public final int status;
        InfraiException(String code, int status) { super(code); this.status = status; }
    }
}
