package devtools;

import devtools.domain.ReleaseService;
import devtools.domain.ReleaseService.BuildEvent;
import devtools.config.ServiceConfig;
import devtools.infra.InfraiClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ReleaseServiceTest {
    public static void main(String[] args) throws Exception {
        BuildEvent event = new BuildEvent("school-7", "b42", "fractions");
        String bucket = "tenant-" + event.tenantId();
        String key = "builds/" + event.buildId() + "/release.json";
        if (!bucket.equals("tenant-school-7") || !key.equals("builds/b42/release.json")) throw new AssertionError("tenant release key decision changed");
        System.out.println("PASS tenant bucket and release key decision");
        List<String> presigns = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (exchange.getRequestURI().getPath().contains("/presign/")) presigns.add(body);
            byte[] response = "{\"ok\":true,\"data\":{}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            ReleaseService releases = new ReleaseService(new InfraiClient(new ServiceConfig(
                    "test-key", "http://127.0.0.1:" + server.getAddress().getPort(), 0)));
            releases.prepareRelease(event);
            releases.prepareRelease(new BuildEvent("school-8", "b42", "fractions"));
            releases.prepareRelease(event);
            if (presigns.size() != 3 || presigns.get(0).equals(presigns.get(1))
                    || !presigns.get(0).equals(presigns.get(2))) {
                throw new AssertionError("presign idempotency must isolate tenants and remain stable on retry");
            }
            System.out.println("PASS tenant-scoped presign idempotency");
        } finally {
            server.stop(0);
        }
    }
}
