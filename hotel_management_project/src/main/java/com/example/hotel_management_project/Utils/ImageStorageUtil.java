package com.example.hotel_management_project.Utils;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Tiện ích dùng chung cho upload, xóa và trả ảnh cục bộ từ thư mục uploads/.
 */
public final class ImageStorageUtil {

    public static final long MAX_IMAGE_SIZE_BYTES = 10 * 1024 * 1024L;
    private static final Set<String> ALLOWED_IMAGE_EXTS = Set.of(
            ".png", ".jpg", ".jpeg", ".gif", ".webp", ".bmp");

    private ImageStorageUtil() {
    }

    public static String normalizeImagePath(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        return imagePath.trim();
    }

    public static String saveImage(MultipartFile file, String folderName, String urlPrefix, String entityLabel) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh " + entityLabel + " không được để trống");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Dung lượng ảnh không được vượt quá 10MB");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new IllegalArgumentException("Tên file không hợp lệ");
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        if (!ALLOWED_IMAGE_EXTS.contains(ext)) {
            throw new IllegalArgumentException("Chỉ chấp nhận file ảnh định dạng PNG, JPG, JPEG, GIF, WEBP, BMP");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !contentType.toLowerCase().startsWith("image/")
                && !"application/octet-stream".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("Định dạng nội dung file không phải hình ảnh hợp lệ");
        }

        try {
            Path uploadDir = Paths.get("uploads", folderName);
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            String filename = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path destination = uploadDir.resolve(filename).normalize();
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return urlPrefix + filename;
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu file ảnh " + entityLabel + ": " + e.getMessage(), e);
        }
    }

    public static void deleteLocalImageIfExists(String imagePath, String folderName, String urlPrefix) {
        if (imagePath == null || !imagePath.startsWith(urlPrefix)) {
            return;
        }
        String fileName = imagePath.substring(urlPrefix.length());
        if (!isSafeFileName(fileName)) {
            return;
        }
        try {
            Path uploadDir = Paths.get("uploads", folderName).toAbsolutePath().normalize();
            Path target = uploadDir.resolve(fileName).normalize();
            if (target.startsWith(uploadDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }

    public static ResponseEntity<Resource> serveImage(String fileName, String folderName) {
        if (!isSafeFileName(fileName)) {
            return ResponseEntity.badRequest().build();
        }
        try {
            Path target = resolveImageFile(fileName, folderName);
            if (target == null) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new UrlResource(target.toUri());
            MediaType mediaType = resolveMediaType(target, fileName);

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private static boolean isSafeFileName(String fileName) {
        return fileName != null && !fileName.isBlank()
                && !fileName.contains("..") && !fileName.contains("/") && !fileName.contains("\\");
    }

    private static Path resolveImageFile(String fileName, String folderName) {
        Path primaryDir = Paths.get("uploads", folderName).toAbsolutePath().normalize();
        Path primaryTarget = primaryDir.resolve(fileName).normalize();
        if (primaryTarget.startsWith(primaryDir)
                && Files.exists(primaryTarget) && Files.isRegularFile(primaryTarget)) {
            return primaryTarget;
        }

        Path fallbackDir = Paths.get("hotel_management_project", "uploads", folderName)
                .toAbsolutePath().normalize();
        Path fallbackTarget = fallbackDir.resolve(fileName).normalize();
        if (fallbackTarget.startsWith(fallbackDir)
                && Files.exists(fallbackTarget) && Files.isRegularFile(fallbackTarget)) {
            return fallbackTarget;
        }
        return null;
    }

    private static MediaType resolveMediaType(Path target, String fileName) {
        try {
            String probed = Files.probeContentType(target);
            if (probed != null && !probed.isBlank()) {
                return MediaType.parseMediaType(probed);
            }
        } catch (Exception ignored) {
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".gif")) return MediaType.IMAGE_GIF;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (lower.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        if (lower.endsWith(".bmp")) return MediaType.parseMediaType("image/bmp");
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}

