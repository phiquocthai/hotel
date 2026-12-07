package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.PaymentMethodConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.PaymentMethodRequest;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.PaymentMethodResponse;
import com.example.hotel_management_project.Models.Entity.PaymentMethod;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Repository.PaymentMethodRepo;
import com.example.hotel_management_project.Services.PaymentMethodService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentMethodServiceImpl implements PaymentMethodService {

    private final PaymentMethodRepo paymentMethodRepo;
    private final PaymentMethodConverter paymentMethodConverter;

    public PaymentMethodServiceImpl(PaymentMethodRepo paymentMethodRepo, PaymentMethodConverter paymentMethodConverter) {
        this.paymentMethodRepo = paymentMethodRepo;
        this.paymentMethodConverter = paymentMethodConverter;
    }

    @Override
    public PaymentMethodResponse createPaymentMethod(PaymentMethodRequest request) {
        String name = request.getName() != null ? request.getName().trim() : "";
        if (paymentMethodRepo.existsByNameIgnoreCase(name)) {
            throw new CustomException(ErrorCode.PAYMENT_METHOD_EXISTED);
        }

        PaymentMethod entity = paymentMethodConverter.toPaymentMethodEntity(request);
        if (entity.getActive() == null) {
            entity.setActive(true);
        }
        entity = paymentMethodRepo.save(entity);
        return paymentMethodConverter.toPaymentMethodResponse(entity);
    }

    @Override
    public PaymentMethodResponse updatePaymentMethod(Long id, PaymentMethodRequest request) {
        PaymentMethod existing = paymentMethodRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.PAYMENT_METHOD_NOT_FOUND));

        String name = request.getName() != null ? request.getName().trim() : "";
        if (paymentMethodRepo.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new CustomException(ErrorCode.PAYMENT_METHOD_EXISTED);
        }

        paymentMethodConverter.updateEntity(request, existing);
        existing = paymentMethodRepo.save(existing);
        return paymentMethodConverter.toPaymentMethodResponse(existing);
    }

    @Override
    public PageResponse<PaymentMethodResponse> getAllPaymentMethods(Pageable pageable) {
        // Nếu entity có trường active thì lấy các bản ghi có active = true, ngược lại findAll
        Page<PaymentMethod> page = paymentMethodRepo.findByActiveTrue(pageable);
        List<PaymentMethodResponse> content = page.getContent().stream()
                .map(paymentMethodConverter::toPaymentMethodResponse)
                .collect(Collectors.toList());

        return PageResponse.<PaymentMethodResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<PaymentMethodResponse> searchPaymentMethods(String keyword, Boolean active, Pageable pageable) {
        Page<PaymentMethod> page;
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        if (!hasKeyword && active == null) {
            page = paymentMethodRepo.findAll(pageable);
        } else if (!hasKeyword) {
            page = paymentMethodRepo.findByActive(active, pageable);
        } else {
            page = paymentMethodRepo.searchPaymentMethods(keyword.trim(), active, pageable);
        }

        List<PaymentMethodResponse> content = page.getContent().stream()
                .map(paymentMethodConverter::toPaymentMethodResponse)
                .collect(Collectors.toList());

        return PageResponse.<PaymentMethodResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public List<PaymentMethodResponse> getAllPaymentMethods() {
        return paymentMethodRepo.findByActiveTrue().stream()
                .map(paymentMethodConverter::toPaymentMethodResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void deletePaymentMethod(Long id) {
        PaymentMethod paymentMethod = paymentMethodRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.PAYMENT_METHOD_NOT_FOUND));

        // Nếu có trường active thì set active = false (0), ngược lại xóa cứng
        if (paymentMethod.getActive() != null) {
            paymentMethod.setActive(false);
            paymentMethodRepo.save(paymentMethod);
        } else {
            paymentMethodRepo.delete(paymentMethod);
        }
    }

    @Override
    public String uploadQrImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh QR không được để trống");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new IllegalArgumentException("Tên file không hợp lệ");
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        Set<String> allowedExts = Set.of(".png", ".jpg", ".jpeg", ".gif", ".webp", ".bmp");
        if (!allowedExts.contains(ext)) {
            throw new IllegalArgumentException("Chỉ chấp nhận file ảnh định dạng PNG, JPG, JPEG, GIF, WEBP");
        }

        try {
            Path uploadDir = Paths.get("uploads", "payment_methods");
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            String filename = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path destination = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return "/api/payment-methods/images/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu file ảnh QR: " + e.getMessage(), e);
        }
    }

    @Override
    public PaymentMethodResponse uploadQrImage(Long paymentMethodId, MultipartFile file) {
        PaymentMethod paymentMethod = paymentMethodRepo.findById(paymentMethodId)
                .orElseThrow(() -> new CustomException(ErrorCode.PAYMENT_METHOD_NOT_FOUND));
        String imageUrl = uploadQrImage(file);
        paymentMethod.setQrImage(imageUrl);
        paymentMethod = paymentMethodRepo.save(paymentMethod);
        return paymentMethodConverter.toPaymentMethodResponse(paymentMethod);
    }
}
