import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public final class Healthcheck {
    public static void main(String[] args) {
        try {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/v1/auth/me"))
                .timeout(Duration.ofSeconds(3)).GET().build();
            var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
            // Anonymous auth/me must reject without creating a session; no periodic CSRF sessions.
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            System.exit(status == 401 ? 0 : 1);
        } catch (Exception ignored) {
            System.exit(1);
        }
    }
}
