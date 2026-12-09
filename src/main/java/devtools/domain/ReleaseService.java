package devtools.domain;

import devtools.infra.InfraiClient;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class ReleaseService {
    private final InfraiClient infrai;
    public ReleaseService(InfraiClient infrai) { this.infrai = infrai; }

    public String prepareRelease(BuildEvent event) throws IOException, InterruptedException {
        String bucket = "tenant-" + event.tenantId();
        infrai.createBucket(bucket);
        String key = "builds/" + event.buildId() + "/release.json";
        String identity = bucket.length() + ":" + bucket + key;
        String idempotencyKey = "release-" + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8));
        String signed = infrai.presign(bucket, key, "put", idempotencyKey);
        return "tenant=" + event.tenantId() + "; bucket=" + bucket + "; key=" + key + "; upload=" + signed;
    }
    public Diagnostic diagnose(String tenantId, String buildId) throws IOException, InterruptedException {
        String bucket = "tenant-" + tenantId;
        String key = "builds/" + buildId + "/release.json";
        String head = infrai.head(bucket, key);
        boolean found = head.contains("\"found\":true");
        return new Diagnostic(bucket, key, found ? "release manifest is ready" : "release manifest is pending");
    }
    public record Diagnostic(String bucket, String key, String message) {}
    public record BuildEvent(String tenantId, String buildId, String courseSlug) {}
}
