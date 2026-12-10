package com.example.hotel_management_project.Converter;

import com.example.hotel_management_project.DTO.Request.CustomerRequest;
import com.example.hotel_management_project.DTO.Response.CustomerResponse;
import com.example.hotel_management_project.Models.Entity.Customer;
import com.example.hotel_management_project.Utils.ImageStorageUtil;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class CustomerConverter {

    private final ModelMapper modelMapper;

    public CustomerConverter(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    public Customer toCustomerEntity(CustomerRequest customerRequest) {
        Customer customerEntity = modelMapper.map(customerRequest, Customer.class);
        customerEntity.setId(null);
        customerEntity.setFullName(trimOrNull(customerRequest.getFullName()));
        customerEntity.setCitizenId(trimOrNull(customerRequest.getCitizenId()));
        customerEntity.setEmail(trimOrNull(customerRequest.getEmail()));
        customerEntity.setPhoneNumber(trimOrNull(customerRequest.getPhoneNumber()));
        customerEntity.setImagePath(ImageStorageUtil.normalizeImagePath(customerRequest.getImagePath()));
        return customerEntity;
    }

    public CustomerResponse toCustomerResponse(Customer customerEntity) {
        return modelMapper.map(customerEntity, CustomerResponse.class);
    }

    public void updateEntity(CustomerRequest request, Customer entity) {
        entity.setFullName(trimOrNull(request.getFullName()));
        entity.setCitizenId(trimOrNull(request.getCitizenId()));
        String normalizedEmail = trimOrNull(request.getEmail());
        if (normalizedEmail != null) {
            entity.setEmail(normalizedEmail);
        }
        entity.setPhoneNumber(trimOrNull(request.getPhoneNumber()));
        entity.setImagePath(ImageStorageUtil.normalizeImagePath(request.getImagePath()));
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
