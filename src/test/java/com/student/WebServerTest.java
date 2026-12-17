package com.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WebServerTest {

    private static WebServer server;
    private static HttpClient client;
    private static String baseUrl;

    @BeforeAll
    static void startServer() throws IOException {
        server = new WebServer("127.0.0.1", 0); // port 0 = any free port
        server.start();
        client = HttpClient.newHttpClient();
        baseUrl = "http://127.0.0.1:" + server.getPort();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    private static HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(String path, String form) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Builds a form body: name, usn, then one subjectName/marks/credits group per row. */
    private static String form(String name, String usn, String[]... subjects) {
        StringBuilder body = new StringBuilder("name=" + encode(name) + "&usn=" + encode(usn));
        for (String[] subject : subjects) {
            body.append("&subjectName=").append(encode(subject[0]))
                .append("&marks=").append(encode(subject[1]))
                .append("&credits=").append(encode(subject[2]));
        }
        return body.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static final String[][] SAMPLE_SUBJECTS = {
        {"Mathematics", "92", "4"},
        {"DevOps", "85", "3"},
        {"Machine Learning", "78", "4"},
        {"Computer Networks", "68", "3"},
        {"Cloud Computing", "82", "3"},
    };

    @Test
    @DisplayName("Web: /health reports UP")
    void health() throws Exception {
        HttpResponse<String> response = get("/health");
        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\"}", response.body());
    }

    @Test
    @DisplayName("Web: home page shows the form pre-filled with the sample student")
    void homePage() throws Exception {
        HttpResponse<String> response = get("/");
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(response.body().contains("<form method=\"post\" action=\"/result\">"));
        assertTrue(response.body().contains("value=\"4VV24CI022\""));
        assertTrue(response.body().contains("value=\"Machine Learning\""));
    }

    @Test
    @DisplayName("Web: /?new shows an empty form")
    void blankForm() throws Exception {
        String body = get("/?new").body();
        assertFalse(body.contains("value=\"4VV24CI022\""));
        assertTrue(body.contains("name=\"subjectName\""));
    }

    @Test
    @DisplayName("Web: submitting the sample student shows 81.00%, SGPA 8.65 and PASS")
    void sampleResult() throws Exception {
        HttpResponse<String> response = post("/result", form("Aviksha", "4VV24CI022", SAMPLE_SUBJECTS));
        assertEquals(200, response.statusCode());
        String body = response.body();
        assertTrue(body.contains("405 / 500"));
        assertTrue(body.contains("81.00%"));
        assertTrue(body.contains("<strong>8.65</strong>"));
        assertTrue(body.contains("<div class=\"badge pass\">PASS</div>"));
        assertTrue(body.contains("<span class=\"grade\">A+</span>"));
    }

    @Test
    @DisplayName("Web: a subject below 40 gives FAIL and is highlighted")
    void failResult() throws Exception {
        String body = post("/result", form("Kiran M", "4VV24ME033",
                new String[] {"Thermodynamics", "36", "4"},
                new String[] {"Fluid Mechanics", "55", "3"})).body();
        assertTrue(body.contains("<div class=\"badge fail\">FAIL</div>"));
        assertTrue(body.contains("<tr class=\"failed\">"));
        assertTrue(body.contains("<strong>2.57</strong>")); // (0x4 + 6x3) / 7
    }

    @Test
    @DisplayName("Web: invalid input is rejected with messages and the typed values are kept")
    void invalidInput() throws Exception {
        HttpResponse<String> response = post("/result", form("", "BAD",
                new String[] {"DevOps", "105", "3"},
                new String[] {"Physics", "70", "9"}));
        assertEquals(400, response.statusCode());
        String body = response.body();
        assertTrue(body.contains("Student name is required."));
        assertTrue(body.contains("USN &quot;BAD&quot; is not valid"));
        assertTrue(body.contains("Subject 1 (DevOps): marks must be a whole number from 0 to 100."));
        assertTrue(body.contains("Subject 2 (Physics): credits must be a whole number from 1 to 5."));
        assertTrue(body.contains("value=\"105\""));
    }

    @Test
    @DisplayName("Web: a form with no subjects is rejected")
    void noSubjects() throws Exception {
        HttpResponse<String> response = post("/result", form("Aviksha", "4VV24CI022"));
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Add at least one subject."));
    }

    @Test
    @DisplayName("Web: text typed by the user is escaped, so HTML cannot be injected")
    void htmlIsEscaped() throws Exception {
        String body = post("/result", form("<script>alert(1)</script>", "4VV24CI022",
                new String[] {"<b>DevOps</b>", "85", "3"})).body();
        assertFalse(body.contains("<script>alert(1)</script>"));
        assertTrue(body.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(body.contains("&lt;b&gt;DevOps&lt;/b&gt;"));
    }

    @Test
    @DisplayName("Web: 'Edit marks' brings the submitted values back into the form")
    void editKeepsValues() throws Exception {
        String body = post("/edit", form("Priya", "4VV24CS045", new String[] {"Physics", "55", "3"})).body();
        assertTrue(body.contains("value=\"Priya\""));
        assertTrue(body.contains("value=\"Physics\""));
        assertTrue(body.contains("value=\"55\""));
    }

    @Test
    @DisplayName("Web: unknown pages return 404, GET /result redirects to the form")
    void notFoundAndRedirect() throws Exception {
        assertEquals(404, get("/nope").statusCode());
        HttpResponse<String> redirect = get("/result");
        assertEquals(303, redirect.statusCode());
        assertEquals("/", redirect.headers().firstValue("Location").orElse(""));
    }

    @Test
    @DisplayName("Web: form parsing keeps repeated fields in order and decodes text")
    void parseForm() {
        Map<String, List<String>> fields =
                WebServer.parseForm("name=Asha+K&subjectName=A&subjectName=B%26C&marks=");
        assertEquals(List.of("Asha K"), fields.get("name"));
        assertEquals(List.of("A", "B&C"), fields.get("subjectName"));
        assertEquals(List.of(""), fields.get("marks"));
    }
}
