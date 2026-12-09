package devtools.infra;

import devtools.config.ServiceConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.regex.*;

public final class InfraiClient {
    // Capability used by the release handoff: storage.object.presign.
    private final ServiceConfig config;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    public InfraiClient(ServiceConfig config) { this.config = config; }

    public String createBucket(String name) throws IOException, InterruptedException {
        return call("POST", "/v1/storage/bucket/create", "{\"name\":\"" + esc(name) + "\"}");
    }
    public String deleteBucket(String name) throws IOException, InterruptedException {
        return call("DELETE", "/v1/storage/bucket/delete/" + enc(name), null);
    }
    public String presign(String bucket, String key, String operation, String idempotencyKey)
            throws IOException, InterruptedException {
        String body = "{\"op\":\"" + operation + "\",\"expires_seconds\":600,\"content_type\":\"application/json\",\"response_disposition\":\"inline\",\"idempotency_key\":\"" + esc(idempotencyKey) + "\"}";
        return call("POST", "/v1/storage/object/presign/" + enc(bucket) + "/" + enc(key), body);
    }
    public String head(String bucket, String key) throws IOException, InterruptedException {
        return call("GET", "/v1/storage/object/head/" + enc(bucket) + "/" + enc(key), null);
    }
    private String call(String method, String path, String body) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(config.baseUrl() + path))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + config.apiKey())
                    .header("Content-Type", "application/json").method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> response = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (response.statusCode() == 429 && attempt < 3) { Thread.sleep((long) Math.pow(2, attempt) * 250); continue; }
            if (!envelope.contains("\"ok\":true")) throw new IOException("Infrai request rejected: " + error(envelope));
            return envelope;
        }
        throw new IOException("request retry budget exhausted");
    }
    private static String error(String json) { Matcher m = Pattern.compile("\\\"message\\\"\\s*:\\s*\\\"([^\\\"]+)").matcher(json); return m.find() ? m.group(1) : json; }
    private static String esc(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String enc(String s) { return s.replace("%", "%25").replace("/", "%2F").replace(" ", "%20"); }
}
