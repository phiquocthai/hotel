package com.example.hotel_management_project.Controller;

import com.example.hotel_management_project.DTO.Request.RoomTypeRequest;
import com.example.hotel_management_project.DTO.Response.ApiResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.RoomTypeResponse;
import com.example.hotel_management_project.Services.RoomTypeService;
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
@RequestMapping("/api/room-type")
public class RoomTypeController {

    private final RoomTypeService roomTypeService;

    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createRoomType(@RequestBody @Valid RoomTypeRequest request) {
        RoomTypeResponse response = roomTypeService.createRoomType(request);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Thêm loại phòng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateRoomType(@PathVariable Long id, @RequestBody @Valid RoomTypeRequest request) {
        RoomTypeResponse response = roomTypeService.updateRoomType(id, request);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Cập nhật loại phòng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getRoomTypeById(@PathVariable Long id) {
        RoomTypeResponse response = roomTypeService.getRoomTypeById(id);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/search")
    public PageResponse<RoomTypeResponse> searchRoomTypes(
            @RequestParam(required = false, defaultValue = "1") int pageNo,
            @RequestParam(required = false, defaultValue = "10") int pageSize,
            @RequestParam(required = false, defaultValue = "id") String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer maxGuests,
            @RequestParam(required = false) java.math.BigDecimal minPrice,
            @RequestParam(required = false) java.math.BigDecimal maxPrice) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);
        return roomTypeService.searchRoomTypes(keyword, maxGuests, minPrice, maxPrice, pageable);
    }

    @GetMapping
    public PageResponse<RoomTypeResponse> getAllRoomTypes(
            @RequestParam(required = false, defaultValue = "1") int pageNo,
            @RequestParam(required = false, defaultValue = "10") int pageSize,
            @RequestParam(required = false, defaultValue = "id") String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer maxGuests,
            @RequestParam(required = false) java.math.BigDecimal minPrice,
            @RequestParam(required = false) java.math.BigDecimal maxPrice) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);
        if ((keyword != null && !keyword.isBlank()) || maxGuests != null || minPrice != null || maxPrice != null) {
            return roomTypeService.searchRoomTypes(keyword, maxGuests, minPrice, maxPrice, pageable);
        }
        return roomTypeService.getAllRoomTypes(pageable);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteRoomType(@PathVariable Long id) {
        roomTypeService.deleteRoomType(id);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Xóa loại phòng thành công");
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadRoomTypeImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = roomTypeService.uploadRoomTypeImage(file);
        ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Tải lên ảnh loại phòng thành công");
        Map<String, String> result = new HashMap<>();
        result.put("imageUrl", imageUrl);
        apiResponse.setResult(result);
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RoomTypeResponse>> uploadRoomTypeImage(@PathVariable Long id,
                                                                             @RequestParam("file") MultipartFile file) {
        RoomTypeResponse response = roomTypeService.uploadRoomTypeImage(id, file);
        ApiResponse<RoomTypeResponse> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Cập nhật ảnh loại phòng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/images/{fileName:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String fileName) {
        try {
            Path primaryDir = Paths.get("uploads", "room_types").toAbsolutePath().normalize();
            Path filePath = primaryDir.resolve(fileName).normalize();
            if (!filePath.startsWith(primaryDir)) {
                return ResponseEntity.badRequest().build();
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                Path altDir = Paths.get("hotel_management_project", "uploads", "room_types").toAbsolutePath().normalize();
                Path altPath = altDir.resolve(fileName).normalize();
                if (!altPath.startsWith(altDir)) {
                    return ResponseEntity.badRequest().build();
                }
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
