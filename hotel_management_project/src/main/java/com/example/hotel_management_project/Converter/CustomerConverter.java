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
        customerEntity.setImagePath(ImageStorageUtil.normalizeImagePath(customerRequest.getImagePath()));
        return customerEntity;
    }

    public CustomerResponse toCustomerResponse(Customer customerEntity) {
        return modelMapper.map(customerEntity, CustomerResponse.class);
    }

    public void updateEntity(CustomerRequest request, Customer entity) {
        entity.setFullName(request.getFullName());
        entity.setCitizenId(request.getCitizenId());
        entity.setEmail(request.getEmail());
        entity.setPhoneNumber(request.getPhoneNumber());
        entity.setImagePath(ImageStorageUtil.normalizeImagePath(request.getImagePath()));
    }
}
