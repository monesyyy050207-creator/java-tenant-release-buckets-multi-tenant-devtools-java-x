# Tenant release buckets for course builds

The decision is simple: each course publisher gets a bucket named from its tenant id, and each build writes a predictable release manifest key. A small Spring-style Java service wires that storage handoff to a release operation and a diagnostic check, so a teacher-facing platform can explain what happened for one course without searching global storage.

Infrai is called through one `INFRAI_API_KEY` and plain REST. The client reads the `{ok, data, error, metadata}` envelope before interpreting the result, retries rate responses with backoff, and gives every write an idempotency key.

## Runnable path

Create the bucket during the release preparation step, then mint a presigned PUT URL for `builds/{buildId}/release.json`. The service uses `storage.bucket.create`, `storage.object.presign`, and `storage.object.head`; the URL is the handoff a separate publisher worker can use to upload the JSON manifest.

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
DEMO_TENANT_ID=demo-$(date +%s)-$RANDOM java -cp out devtools.DevtoolsService
# In another terminal:
curl -X POST http://localhost:8080/release
# After inspecting the result, delete the demo bucket:
curl -X DELETE http://localhost:8080/release
```

The demo tenant is configurable through `DEMO_TENANT_ID`; use a unique value as above. `DELETE /release` uses `storage.bucket.delete` to remove that tenant’s bucket. The presign step creates no object; if a worker uploads a manifest, delete that object before deleting the bucket.

The response names the tenant bucket, manifest key, and signed upload result. A follow-up diagnostic calls `head` and branches on its `found` value, which is useful when a course dashboard needs to distinguish a pending build from a published one.

## Focused check

The unit test exercises the business naming decision for tenant `school-7` and build `b42`; it expects `tenant-school-7` and `builds/b42/release.json`:

```bash
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out devtools.ReleaseServiceTest
```

The example intentionally leaves course authorization and the publisher worker outside this small service. Those boundaries can consume the same signed URL while the service remains easy to read in a lesson.

## Layout

`ServiceConfig` is the environment-backed configuration layer, `InfraiClient` is the narrow HTTP boundary, and `ReleaseService` holds the tenant/build decision. `DevtoolsService` exposes one runnable endpoint so the handoff can be observed locally.

## License

MIT

## Before this ships: Java Tenant Release Buckets Multi Tenant Devtools Java X

That's the minimal version. Before running this for real: The details below apply to Java Tenant Release Buckets Multi Tenant Devtools Java X.

**Account & key**

**Java Tenant Release Buckets Multi Tenant Devtools Java X:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Java Tenant Release Buckets Multi Tenant Devtools Java X: Storage**
- **Java Tenant Release Buckets Multi Tenant Devtools Java X:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Tenant Release Buckets Multi Tenant Devtools Java X:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
