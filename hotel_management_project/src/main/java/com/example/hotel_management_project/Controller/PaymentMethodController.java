package com.example.hotel_management_project.Controller;

import com.example.hotel_management_project.DTO.Request.PaymentMethodRequest;
import com.example.hotel_management_project.DTO.Response.ApiResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.PaymentMethodResponse;
import com.example.hotel_management_project.Services.PaymentMethodService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment-methods")
public class PaymentMethodController {

    private final PaymentMethodService paymentMethodService;

    public PaymentMethodController(PaymentMethodService paymentMethodService) {
        this.paymentMethodService = paymentMethodService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createPaymentMethod(@RequestBody @Valid PaymentMethodRequest request) {
        PaymentMethodResponse response = paymentMethodService.createPaymentMethod(request);
        ApiResponse apiResponse = new ApiResponse();
        Map<String, Object> result = new HashMap<>();
        result.put("paymentMethod", response);

        apiResponse.setMessage("Thêm phương thức thanh toán thành công");
        apiResponse.setResult(result);
        return ResponseEntity.ok(apiResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updatePaymentMethod(@PathVariable Long id, @RequestBody @Valid PaymentMethodRequest request) {
        PaymentMethodResponse response = paymentMethodService.updatePaymentMethod(id, request);
        ApiResponse apiResponse = new ApiResponse();
        Map<String, Object> result = new HashMap<>();
        result.put("paymentMethod", response);

        apiResponse.setMessage("Cập nhật phương thức thanh toán thành công");
        apiResponse.setResult(result);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/search")
    public PageResponse<PaymentMethodResponse> searchPaymentMethods(
            @RequestParam(required = false, defaultValue = "1") int pageNo,
            @RequestParam(required = false, defaultValue = "10") int pageSize,
            @RequestParam(required = false, defaultValue = "id") String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean active) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);
        return paymentMethodService.searchPaymentMethods(keyword, active, pageable);
    }

    @GetMapping
    public PageResponse<PaymentMethodResponse> getAllPaymentMethods(
            @RequestParam(required = false, defaultValue = "1") int pageNo,
            @RequestParam(required = false, defaultValue = "10") int pageSize,
            @RequestParam(required = false, defaultValue = "id") String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean active) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);
        if ((keyword != null && !keyword.isBlank()) || active != null) {
            return paymentMethodService.searchPaymentMethods(keyword, active, pageable);
        }
        return paymentMethodService.getAllPaymentMethods(pageable);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deletePaymentMethod(@PathVariable Long id) {
        paymentMethodService.deletePaymentMethod(id);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Xóa phương thức thanh toán thành công");
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/upload-qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadQrImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = paymentMethodService.uploadQrImage(file);
        ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Tải lên ảnh QR thành công");
        Map<String, String> result = new HashMap<>();
        result.put("imageUrl", imageUrl);
        apiResponse.setResult(result);
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/{id}/qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PaymentMethodResponse>> uploadPaymentMethodQr(@PathVariable Long id,
                                                                                   @RequestParam("file") MultipartFile file) {
        PaymentMethodResponse response = paymentMethodService.uploadQrImage(id, file);
        ApiResponse<PaymentMethodResponse> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Cập nhật ảnh QR phương thức thanh toán thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/images/{fileName:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String fileName) {
        try {
            Path filePath = Paths.get("uploads", "payment_methods").resolve(fileName).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                Path altPath = Paths.get("hotel_management_project", "uploads", "payment_methods").resolve(fileName).normalize();
                Resource altResource = new UrlResource(altPath.toUri());
                if (altResource.exists() && altResource.isReadable()) {
                    resource = altResource;
                    filePath = altPath;
                } else {
                    return ResponseEntity.notFound().build();
                }
            }

            String contentType = Files.probeContentType(filePath);
            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
