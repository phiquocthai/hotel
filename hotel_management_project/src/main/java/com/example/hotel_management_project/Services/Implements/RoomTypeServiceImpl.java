package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.RoomTypeConverter;
import com.example.hotel_management_project.DTO.Request.RoomTypeRequest;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.RoomTypeResponse;
import com.example.hotel_management_project.Models.Entity.RoomType;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Repository.RoomTypeRepo;
import com.example.hotel_management_project.Services.RoomTypeService;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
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
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RoomTypeServiceImpl implements RoomTypeService {

    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final String IMAGE_URL_PREFIX = "/api/room-type/images/";
    private static final Set<String> ALLOWED_IMAGE_EXTS = Set.of(".png", ".jpg", ".jpeg", ".gif", ".webp", ".bmp");

    private final RoomTypeRepo roomTypeRepo;
    private final RoomTypeConverter roomTypeConverter;
    private final RoomRepo roomRepo;

    public RoomTypeServiceImpl(RoomTypeRepo roomTypeRepo, RoomTypeConverter roomTypeConverter, RoomRepo roomRepo) {
        this.roomTypeRepo = roomTypeRepo;
        this.roomTypeConverter = roomTypeConverter;
        this.roomRepo = roomRepo;
    }

    @Override
    public RoomTypeResponse createRoomType(RoomTypeRequest request) {
        String name = request.getName() != null ? request.getName().trim() : "";
        if (roomTypeRepo.existsByNameIgnoreCase(name)) {
            throw new CustomException(ErrorCode.ROOM_TYPE_EXISTED); 
        }

        RoomType roomType = roomTypeConverter.toRoomTypeEntity(request);
        if (roomType.getActive() == null) {
            roomType.setActive(true);
        }
        roomType = roomTypeRepo.save(roomType);
        return roomTypeConverter.toRoomTypeResponse(roomType);
    }

    @Override
    public RoomTypeResponse updateRoomType(Long id, RoomTypeRequest request) {
        RoomType existingRoomType = roomTypeRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));

        String name = request.getName() != null ? request.getName().trim() : "";
        if (roomTypeRepo.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new CustomException(ErrorCode.ROOM_TYPE_EXISTED);
        }

        String oldImagePath = existingRoomType.getImagePath();
        roomTypeConverter.updateEntity(request, existingRoomType);
        existingRoomType = roomTypeRepo.save(existingRoomType);
        if (oldImagePath != null && !Objects.equals(oldImagePath, existingRoomType.getImagePath())) {
            deleteLocalImageIfExists(oldImagePath);
        }
        return roomTypeConverter.toRoomTypeResponse(existingRoomType);
    }

    @Override
    public RoomTypeResponse getRoomTypeById(Long id) {
        RoomType roomType = roomTypeRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));
        return roomTypeConverter.toRoomTypeResponse(roomType);
    }

    @Override
    public List<RoomTypeResponse> getAllRoomTypes() {
        return roomTypeRepo.findByActiveTrue().stream()
                .map(roomTypeConverter::toRoomTypeResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PageResponse<RoomTypeResponse> getAllRoomTypes(Pageable pageable) {
        Page<RoomType> page = roomTypeRepo.findByActiveTrue(pageable);
        List<RoomTypeResponse> content = page.getContent().stream()
                .map(roomTypeConverter::toRoomTypeResponse)
                .collect(Collectors.toList());

        return PageResponse.<RoomTypeResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<RoomTypeResponse> searchRoomTypes(String keyword, Integer maxGuests, java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice, Pageable pageable) {
        String kw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        Page<RoomType> page = roomTypeRepo.searchRoomTypes(kw, maxGuests, minPrice, maxPrice, pageable);
        List<RoomTypeResponse> content = page.getContent().stream()
                .map(roomTypeConverter::toRoomTypeResponse)
                .collect(Collectors.toList());

        return PageResponse.<RoomTypeResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public void deleteRoomType(Long id) {
        RoomType roomType = roomTypeRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));
        if (roomRepo.existsByRoomTypeIdAndActiveTrue(id)) {
            throw new CustomException(ErrorCode.ROOM_TYPE_IN_USE);
        }
        roomType.setActive(false);
        roomTypeRepo.save(roomType);
    }

    @Override
    public String uploadRoomTypeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh loại phòng không được để trống");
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
            Path uploadDir = Paths.get("uploads", "room_types");
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            String filename = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path destination = uploadDir.resolve(filename).normalize();
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return IMAGE_URL_PREFIX + filename;
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu file ảnh loại phòng: " + e.getMessage(), e);
        }
    }

    @Override
    public RoomTypeResponse uploadRoomTypeImage(Long id, MultipartFile file) {
        RoomType roomType = roomTypeRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));
        String oldImagePath = roomType.getImagePath();
        String imageUrl = uploadRoomTypeImage(file);
        roomType.setImagePath(imageUrl);
        roomType = roomTypeRepo.save(roomType);
        if (oldImagePath != null && !Objects.equals(oldImagePath, imageUrl)) {
            deleteLocalImageIfExists(oldImagePath);
        }
        return roomTypeConverter.toRoomTypeResponse(roomType);
    }

    private void deleteLocalImageIfExists(String imagePath) {
        if (imagePath == null || !imagePath.startsWith(IMAGE_URL_PREFIX)) {
            return;
        }
        String fileName = imagePath.substring(IMAGE_URL_PREFIX.length());
        if (fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return;
        }
        try {
            Path uploadDir = Paths.get("uploads", "room_types").toAbsolutePath().normalize();
            Path target = uploadDir.resolve(fileName).normalize();
            if (target.startsWith(uploadDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }
}
