package devtools;

import com.sun.net.httpserver.HttpServer;
import devtools.config.ServiceConfig;
import devtools.domain.ReleaseService;
import devtools.domain.ReleaseService.BuildEvent;
import devtools.infra.InfraiClient;
import java.net.InetSocketAddress;

public final class DevtoolsService {
    public static void main(String[] args) throws Exception {
        ServiceConfig config = ServiceConfig.fromEnvironment();
        InfraiClient infrai = new InfraiClient(config);
        ReleaseService releases = new ReleaseService(infrai);
        String tenant = System.getenv().getOrDefault("DEMO_TENANT_ID", "demo-course");
        HttpServer server = HttpServer.create(new InetSocketAddress(config.port()), 0);
        server.createContext("/release", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod()) && !"DELETE".equals(exchange.getRequestMethod())) { exchange.sendResponseHeaders(405, -1); return; }
            try {
                String result = "DELETE".equals(exchange.getRequestMethod())
                        ? infrai.deleteBucket("tenant-" + tenant)
                        : releases.prepareRelease(new BuildEvent(tenant, "build-001", "java-basics"));
                byte[] bytes = result.getBytes(); exchange.sendResponseHeaders(200, bytes.length); exchange.getResponseBody().write(bytes);
            } catch (Exception error) {
                byte[] bytes = ("release preparation unavailable: " + error.getMessage()).getBytes();
                exchange.sendResponseHeaders(503, bytes.length); exchange.getResponseBody().write(bytes);
            } finally { exchange.close(); }
        });
        server.start();
        System.out.println("Devtools service listening on http://localhost:" + config.port());
    }
}
