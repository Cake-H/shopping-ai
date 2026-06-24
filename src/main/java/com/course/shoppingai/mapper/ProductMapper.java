package com.course.shoppingai.mapper;

import com.course.shoppingai.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {
    long countProducts(@Param("keyword") String keyword, @Param("category") String category);

    List<Product> listWithStatsPage(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("sort") String sort,
            @Param("offset") int offset,
            @Param("limit") int limit);

    List<String> listCategories();

    Product findById(@Param("productId") int productId);

    int insert(Product product);

    int update(Product product);

    int deleteById(@Param("productId") int productId);

    int countPurchasesByProduct(@Param("productId") int productId);

    Integer findProductId(@Param("itemName") String itemName,
                          @Param("category") String category,
                          @Param("color") String color,
                          @Param("size") String size);

    int decreaseStock(@Param("productId") int productId, @Param("quantity") int quantity);

    Double avgPurchasePrice(@Param("productId") int productId);
}
