package com.course.shoppingai.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface AnalyticsMapper {
    Map<String, Object> overview();

    Map<String, Object> topCategory();

    Map<String, Object> topLocation();

    List<Map<String, Object>> categoryRevenue();

    List<Map<String, Object>> seasonRevenue();

    List<Map<String, Object>> paymentMethod();

    List<Map<String, Object>> genderRevenue();
}
