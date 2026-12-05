package com.example.hotel_management_project.Controller;

import com.example.hotel_management_project.DTO.Request.CustomerRequest;
import com.example.hotel_management_project.DTO.Response.ApiResponse;
import com.example.hotel_management_project.DTO.Response.CustomerResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.Services.CustomerService;
import com.example.hotel_management_project.Utils.ImageStorageUtil;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createCustomer(@RequestBody @Valid CustomerRequest request) {
        CustomerResponse response = customerService.createCustomer(request);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Thêm khách hàng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @PutMapping(value = {"/{id}", "/search/{id}"})
    public ResponseEntity<ApiResponse> updateCustomer(@PathVariable Long id, @RequestBody @Valid CustomerRequest request) {
        CustomerResponse response = customerService.updateCustomer(id, request);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Cập nhật khách hàng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }
    //@ModelAttribute: gom các tham số trên URL vào một object.
    @GetMapping("/search")
    public PageResponse<CustomerResponse> getCustomer(@RequestParam(required = false, defaultValue = "1") int pageNo,
                                                      @RequestParam(required = false, defaultValue = "10") int pageSize,
                                                      @RequestParam(required = false, defaultValue = "id") String sortBy,
                                                      @RequestParam(required = false, defaultValue = "asc") String sortDir,
                                                      @RequestParam(required = false) String keyword,
                                                      @ModelAttribute CustomerRequest request)
    {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);

        PageResponse<CustomerResponse> customerPage = customerService.getCustomer(pageable, request, keyword);
        return customerPage;

    }

    @GetMapping
    public PageResponse<CustomerResponse> getAllCustomers(@RequestParam(required = false, defaultValue = "1") int pageNo,
                                                          @RequestParam(required = false, defaultValue = "10") int pageSize,
                                                          @RequestParam(required = false, defaultValue = "id") String sortBy,
                                                          @RequestParam(required = false, defaultValue = "asc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, pageNo - 1), Math.max(1, pageSize), sort);
        return customerService.getAllCustomers(pageable);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Xóa khách hàng thành công");
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse> uploadCustomerImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = customerService.uploadCustomerImage(file);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Tải ảnh khách hàng thành công");
        apiResponse.setResult(Map.of("imageUrl", imageUrl));
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse> uploadCustomerImageForId(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        CustomerResponse response = customerService.uploadCustomerImage(id, file);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setMessage("Cập nhật ảnh khách hàng thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/images/{fileName:.+}")
    public ResponseEntity<Resource> serveCustomerImage(@PathVariable String fileName) {
        return ImageStorageUtil.serveImage(fileName, "customers");
    }
}
