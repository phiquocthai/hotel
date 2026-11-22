package com.example.hotel_management_project.Services;

public interface HotelContextService {
    /**
     * Thu thập dữ liệu thực tế từ cơ sở dữ liệu khách sạn (phòng, loại phòng, dịch vụ, khuyến mãi, phương thức TT)
     * và tạo prompt ngữ cảnh thời gian thực cho ChatClient.
     */
    String buildRealtimeHotelContext();

    /**
     * Tạo câu trả lời thông minh dựa trên dữ liệu thực tế (dùng khi ngoại tuyến hoặc không có OpenAI API key)
     */
    String generateDirectAnswer(String userMessage);
}

