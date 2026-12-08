package com.hotel.chain.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthFirstLoginRegressionTest {

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("Lần login đầu không bị redirect sang /error?continue (status 999) dù browser gọi favicon hoặc .well-known")
    void firstLoginAfterFaviconAndChromeDevToolsShouldRedirectHome() throws Exception {
        HttpClient noRedirect = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
        String base = "http://localhost:" + port;

        HttpResponse<String> loginGet = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        String jsession = extractCookie(loginGet.headers().allValues("Set-Cookie"), "JSESSIONID");
        assertThat(jsession).isNotBlank();
        String csrf = extractCsrf(loginGet.body());

        // Browser/DevTools requests trước khi login không được lưu vào SavedRequest hoặc redirect /login
        HttpResponse<String> fav = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/favicon.ico"))
                .header("Cookie", "JSESSIONID=" + jsession)
                .header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(fav.statusCode()).isEqualTo(404);

        HttpResponse<String> devtools = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/.well-known/appspecific/com.chrome.devtools.json"))
                .header("Cookie", "JSESSIONID=" + jsession)
                .header("Accept", "*/*")
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(devtools.statusCode()).isEqualTo(404);

        // Submit login lần đầu
        String form = "username=admin&password=123456&_csrf=" + URLEncoder.encode(csrf, StandardCharsets.UTF_8);
        HttpResponse<String> loginPost = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Cookie", "JSESSIONID=" + jsession)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(loginPost.statusCode()).isEqualTo(302);
        assertThat(loginPost.headers().firstValue("Location")).contains(base + "/?loginSuccess=true");
    }

    @Test
    @DisplayName("Điều hướng trang HTML được bảo vệ vẫn quay lại đúng trang sau khi login")
    void protectedHtmlNavigationStillRedirectsBackAfterLogin() throws Exception {
        HttpClient noRedirect = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
        String base = "http://localhost:" + port;

        HttpResponse<String> adminRedirect = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/admin/dashboard"))
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(adminRedirect.statusCode()).isEqualTo(302);
        assertThat(adminRedirect.headers().firstValue("Location")).contains(base + "/login");
        String jsession = extractCookie(adminRedirect.headers().allValues("Set-Cookie"), "JSESSIONID");
        assertThat(jsession).isNotBlank();

        HttpResponse<String> loginPage = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Cookie", "JSESSIONID=" + jsession)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        String refreshedSession = extractCookie(loginPage.headers().allValues("Set-Cookie"), "JSESSIONID");
        if (refreshedSession != null) {
            jsession = refreshedSession;
        }
        String csrf = extractCsrf(loginPage.body());

        String form = "username=admin&password=123456&_csrf=" + URLEncoder.encode(csrf, StandardCharsets.UTF_8);
        HttpResponse<String> loginPost = noRedirect.send(
            HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Cookie", "JSESSIONID=" + jsession)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(loginPost.statusCode()).isEqualTo(302);
        String targetLocation = loginPost.headers().firstValue("Location").orElse("");
        assertThat(targetLocation).startsWith(base + "/admin/dashboard");
    }

    private String extractCsrf(String html) {
        Matcher m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private String extractCookie(List<String> setCookies, String name) {
        for (String h : setCookies) {
            if (h.startsWith(name + "=")) {
                return h.substring(name.length() + 1, h.indexOf(';'));
            }
        }
        return null;
    }
}
