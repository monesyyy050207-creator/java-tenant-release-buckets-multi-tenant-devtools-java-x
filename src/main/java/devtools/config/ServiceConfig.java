package devtools.config;

public record ServiceConfig(String apiKey, String baseUrl, int port) {
    public static ServiceConfig fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        return new ServiceConfig(key, "https://api.infrai.cc", 8080);
    }
}
