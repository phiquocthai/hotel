package com.lotusstay.javafx.net;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Lớp gọi REST API backend Spring Boot (xem dự án lotusstay-backend đã gửi).
 * Đổi BASE_URL nếu backend chạy ở địa chỉ khác localhost:8080.
 */
public class ApiClient {

    public static String BASE_URL = "http://localhost:8080";

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final ThreadLocal<String> LAST_MESSAGE = new ThreadLocal<>();

    public static String getLastMessage() {
        return LAST_MESSAGE.get();
    }

    public static void clearLastMessage() {
        LAST_MESSAGE.remove();
    }

    public static void setLastMessage(String msg) {
        LAST_MESSAGE.set(msg);
    }

    public static class ApiException extends RuntimeException {
        public ApiException(String message) { super(message); }
    }

    private static HttpRequest.Builder baseRequest(String path) {
        Duration reqTimeout = (path != null && (path.startsWith("/api/ai") || path.startsWith("/api/chat")))
                ? Duration.ofSeconds(45)
                : Duration.ofSeconds(10);
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .timeout(reqTimeout);
        if (Session.isLoggedIn()) {
            b.header("Authorization", "Bearer " + Session.getToken());
        }
        return b;
    }

    private static String readError(HttpResponse<String> resp) {
        try {
            Map<?, ?> m = MAPPER.readValue(resp.body(), Map.class);
            Object msg = m.get("message");
            if (msg != null && !msg.toString().isBlank()) return msg.toString();
        } catch (Exception ignored) { /* body không đúng định dạng lỗi chuẩn */ }
        return "Lỗi máy chủ (HTTP " + resp.statusCode() + ")";
    }

    private static String extractMessage(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            Map<?, ?> m = MAPPER.readValue(body, Map.class);
            Object msg = m.get("message");
            if (msg != null && !msg.toString().isBlank()) {
                return msg.toString();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static HttpResponse<String> send(HttpRequest request) {
        try {
            HttpResponse<String> resp = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 401) {
                String serverMsg = extractMessage(resp.body());
                throw new ApiException(serverMsg != null ? serverMsg
                        : "Phiên đăng nhập không hợp lệ hoặc đã hết hạn. Vui lòng đăng nhập lại.");
            }
            if (resp.statusCode() == 403) {
                String serverMsg = extractMessage(resp.body());
                throw new ApiException(serverMsg != null ? serverMsg
                        : "Bạn không có quyền thực hiện hành động này.");
            }
            if (resp.statusCode() >= 400) {
                throw new ApiException(readError(resp));
            }
            // Tự động đọc thông báo trả về từ backend đối với các thao tác thay đổi dữ liệu
            if (!"GET".equalsIgnoreCase(request.method())) {
                String msg = extractMessage(resp.body());
                if (msg != null && !msg.isBlank()) {
                    LAST_MESSAGE.set(msg);
                }
            }
            return resp;
        } catch (IOException | InterruptedException e) {
            throw new ApiException("Không kết nối được tới backend (" + BASE_URL + "). Backend đã chạy chưa?");
        }
    }

    public static <T> T get(String path, TypeReference<T> type) {
        HttpRequest req = baseRequest(path).GET().build();
        HttpResponse<String> resp = send(req);
        return parse(resp.body(), type);
    }

    public static <T> T post(String path, Object body, TypeReference<T> type) {
        HttpRequest req = baseRequest(path)
                .POST(HttpRequest.BodyPublishers.ofString(toJson(body)))
                .build();
        HttpResponse<String> resp = send(req);
        return parse(resp.body(), type);
    }

    public static <T> T put(String path, Object body, TypeReference<T> type) {
        HttpRequest req = baseRequest(path)
                .PUT(HttpRequest.BodyPublishers.ofString(toJson(body)))
                .build();
        HttpResponse<String> resp = send(req);
        return parse(resp.body(), type);
    }

    public static <T> T patch(String path, Object body, TypeReference<T> type) {
        HttpRequest req = baseRequest(path)
                .method("PATCH", HttpRequest.BodyPublishers.ofString(toJson(body)))
                .build();
        HttpResponse<String> resp = send(req);
        return parse(resp.body(), type);
    }

    public static <T> T uploadFile(String path, java.io.File file, String fieldName, TypeReference<T> type) {
        try {
            String boundary = "---Boundary" + System.currentTimeMillis();
            byte[] fileBytes = java.nio.file.Files.readAllBytes(file.toPath());
            String mimeType = java.nio.file.Files.probeContentType(file.toPath());
            if (mimeType == null) mimeType = "application/octet-stream";

            byte[] header = ("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + file.getName() + "\"\r\n"
                    + "Content-Type: " + mimeType + "\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            byte[] footer = ("\r\n--" + boundary + "--\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);

            byte[] body = new byte[header.length + fileBytes.length + footer.length];
            System.arraycopy(header, 0, body, 0, header.length);
            System.arraycopy(fileBytes, 0, body, header.length, fileBytes.length);
            System.arraycopy(footer, 0, body, header.length + fileBytes.length, footer.length);

            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + path))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .timeout(Duration.ofSeconds(30));
            if (Session.isLoggedIn()) {
                b.header("Authorization", "Bearer " + Session.getToken());
            }
            HttpRequest req = b.POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
            HttpResponse<String> resp = send(req);
            return parse(resp.body(), type);
        } catch (IOException e) {
            throw new ApiException("Lỗi đọc file upload: " + e.getMessage());
        }
    }

    public static void delete(String path) {
        HttpRequest req = baseRequest(path).DELETE().build();
        send(req);
    }

    private static String toJson(Object body) {
        try { return MAPPER.writeValueAsString(body); }
        catch (Exception e) { throw new ApiException("Lỗi tạo dữ liệu gửi đi: " + e.getMessage()); }
    }

    private static <T> T parse(String body, TypeReference<T> type) {
        try {
            if (body == null || body.isBlank()) return null;
            return MAPPER.readValue(body, type);
        } catch (Exception e) {
            throw new ApiException("Lỗi đọc dữ liệu trả về từ máy chủ: " + e.getMessage());
        }
    }
}
