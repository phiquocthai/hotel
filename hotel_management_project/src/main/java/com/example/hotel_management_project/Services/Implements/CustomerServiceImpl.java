package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.CustomerConverter;
import com.example.hotel_management_project.DTO.Request.CustomerRequest;
import com.example.hotel_management_project.DTO.Response.CustomerResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.Models.Entity.Customer;
import com.example.hotel_management_project.Repository.CustomerRepo;
import com.example.hotel_management_project.Services.CustomerService;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Utils.ImageStorageUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final String IMAGE_FOLDER = "customers";
    private static final String IMAGE_URL_PREFIX = "/api/customer/images/";

    private final CustomerRepo customerRepo;
    private final CustomerConverter customerConverter;

    public CustomerServiceImpl(CustomerRepo customerRepo, CustomerConverter customerConverter) {
        this.customerRepo = customerRepo;
        this.customerConverter = customerConverter;
    }

    @Override
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = customerConverter.toCustomerEntity(request);

        if (customer.getEmail() == null) {
            customer.setEmail("guest." + System.currentTimeMillis() + "."
                    + UUID.randomUUID().toString().substring(0, 6) + "@noemail.lotusstay.local");
        } else if (customerRepo.existsByEmailIgnoreCase(customer.getEmail())) {
            throw new CustomException(ErrorCode.CUSTOMER_EXISTED, "Email khách hàng đã tồn tại");
        }

        if (customer.getCitizenId() != null && customerRepo.existsByCitizenId(customer.getCitizenId())) {
            throw new CustomException(ErrorCode.CUSTOMER_EXISTED, "Số CCCD đã tồn tại trong hệ thống");
        }

        if (customer.getActive() == null) {
            customer.setActive(true);
        }

        customer = customerRepo.save(customer);
        return customerConverter.toCustomerResponse(customer);
    }

    @Override
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer existingCustomer = customerRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.CUSTOMER_NOT_FOUND));

        String requestedEmail = (request.getEmail() != null && !request.getEmail().isBlank())
                ? request.getEmail().trim()
                : existingCustomer.getEmail();
        if (requestedEmail != null
                && !requestedEmail.equalsIgnoreCase(existingCustomer.getEmail())
                && customerRepo.existsByEmailIgnoreCaseAndIdNot(requestedEmail, id)) {
            throw new CustomException(ErrorCode.CUSTOMER_EXISTED, "Email khách hàng đã tồn tại");
        }

        String requestedCitizenId = (request.getCitizenId() != null && !request.getCitizenId().isBlank())
                ? request.getCitizenId().trim()
                : null;
        if (requestedCitizenId != null && customerRepo.existsByCitizenIdAndIdNot(requestedCitizenId, id)) {
            throw new CustomException(ErrorCode.CUSTOMER_EXISTED, "Số CCCD đã tồn tại trong hệ thống");
        }

        String oldImagePath = existingCustomer.getImagePath();
        customerConverter.updateEntity(request, existingCustomer);
        existingCustomer = customerRepo.save(existingCustomer);
        if (oldImagePath != null && !Objects.equals(oldImagePath, existingCustomer.getImagePath())) {
            ImageStorageUtil.deleteLocalImageIfExists(oldImagePath, IMAGE_FOLDER, IMAGE_URL_PREFIX);
        }
        return customerConverter.toCustomerResponse(existingCustomer);
    }

    @Override
    public PageResponse<CustomerResponse> getCustomer(Pageable pageable, CustomerRequest customerRequest, String keyword) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        String fullName = (customerRequest != null && customerRequest.getFullName() != null && !customerRequest.getFullName().trim().isEmpty())
                ? customerRequest.getFullName().trim() : null;
        String citizenId = (customerRequest != null && customerRequest.getCitizenId() != null && !customerRequest.getCitizenId().trim().isEmpty())
                ? customerRequest.getCitizenId().trim() : null;
        String email = (customerRequest != null && customerRequest.getEmail() != null && !customerRequest.getEmail().trim().isEmpty())
                ? customerRequest.getEmail().trim() : null;
        String phoneNumber = (customerRequest != null && customerRequest.getPhoneNumber() != null && !customerRequest.getPhoneNumber().trim().isEmpty())
                ? customerRequest.getPhoneNumber().trim() : null;

        Page<Customer> page = customerRepo.searchCustomers(trimmedKeyword, fullName, citizenId, email, phoneNumber, pageable);

        List<CustomerResponse> content = page.getContent().stream()
                .map(customerConverter::toCustomerResponse)
                .collect(Collectors.toList());

        return PageResponse.<CustomerResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<CustomerResponse> getAllCustomers(Pageable pageable) {
        Page<Customer> page = customerRepo.findByActiveTrue(pageable);
        List<CustomerResponse> content = page.getContent().stream()
                .map(customerConverter::toCustomerResponse)
                .collect(Collectors.toList());

        return PageResponse.<CustomerResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public void deleteCustomer(Long id) {
        Customer customer = customerRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.CUSTOMER_NOT_FOUND));
        customer.setActive(false);
        customerRepo.save(customer);
    }

    @Override
    public String uploadCustomerImage(MultipartFile file) {
        return ImageStorageUtil.saveImage(file, IMAGE_FOLDER, IMAGE_URL_PREFIX, "khách hàng");
    }

    @Override
    public CustomerResponse uploadCustomerImage(Long id, MultipartFile file) {
        Customer customer = customerRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.CUSTOMER_NOT_FOUND));
        String oldImagePath = customer.getImagePath();
        String imageUrl = uploadCustomerImage(file);
        customer.setImagePath(imageUrl);
        customer = customerRepo.save(customer);
        if (oldImagePath != null && !Objects.equals(oldImagePath, imageUrl)) {
            ImageStorageUtil.deleteLocalImageIfExists(oldImagePath, IMAGE_FOLDER, IMAGE_URL_PREFIX);
        }
        return customerConverter.toCustomerResponse(customer);
    }
}
