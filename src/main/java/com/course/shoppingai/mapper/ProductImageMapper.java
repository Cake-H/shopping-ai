package com.course.shoppingai.mapper;

import com.course.shoppingai.entity.ProductImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductImageMapper {
    ProductImage findCoverByProductId(@Param("productId") int productId);

    int deleteCoverByProductId(@Param("productId") int productId);

    int insert(ProductImage image);
}
