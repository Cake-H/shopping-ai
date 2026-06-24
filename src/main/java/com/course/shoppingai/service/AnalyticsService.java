package com.course.shoppingai.service;

import com.course.shoppingai.common.BusinessException;
import com.course.shoppingai.common.PageResult;
import com.course.shoppingai.dto.ProductPageQuery;
import com.course.shoppingai.dto.ProductRequest;
import com.course.shoppingai.entity.Product;
import com.course.shoppingai.mapper.AnalyticsMapper;
import com.course.shoppingai.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {
    private final AnalyticsMapper analyticsMapper;
    private final ProductMapper productMapper;

    public AnalyticsService(AnalyticsMapper analyticsMapper, ProductMapper productMapper) {
        this.analyticsMapper = analyticsMapper;
        this.productMapper = productMapper;
    }

    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>(analyticsMapper.overview());
        result.put("topCategory", analyticsMapper.topCategory());
        result.put("topLocation", analyticsMapper.topLocation());
        return result;
    }

    public List<Map<String, Object>> categoryRevenue() {
        return analyticsMapper.categoryRevenue();
    }

    public List<Map<String, Object>> seasonRevenue() {
        return analyticsMapper.seasonRevenue();
    }

    public List<Map<String, Object>> paymentMethod() {
        return analyticsMapper.paymentMethod();
    }

    public List<Map<String, Object>> genderRevenue() {
        return analyticsMapper.genderRevenue();
    }

    public PageResult<Product> productPage(ProductPageQuery query) {
        int page = PageResult.normalizePage(query.page());
        int size = PageResult.normalizeSize(query.size(), 12, 100);
        String keyword = query.keyword() == null ? "" : query.keyword().trim();
        String category = query.category() == null ? "" : query.category().trim();
        String sort = ProductPageQuery.SORT_REVENUE.equals(query.sort())
                ? ProductPageQuery.SORT_REVENUE : ProductPageQuery.SORT_NEWEST;
        long total = productMapper.countProducts(keyword, category);
        List<Product> records = productMapper.listWithStatsPage(
                keyword, category, sort, PageResult.offset(page, size), size);
        return new PageResult<>(records, total, page, size);
    }

    public List<String> productCategories() {
        return productMapper.listCategories();
    }

    public Product productDetail(int id) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        return product;
    }

    public Product addProduct(ProductRequest request) {
        Product product = toEntity(request);
        try {
            productMapper.insert(product);
        } catch (Exception ex) {
            if (ex.getMessage() != null && ex.getMessage().contains("uk_product")) {
                throw new BusinessException("商品已存在（名称+品类+尺码+颜色 组合重复）");
            }
            throw new BusinessException("新增商品失败：" + ex.getMessage());
        }
        return productMapper.findById(product.getProductId());
    }

    public Product updateProduct(int id, ProductRequest request) {
        Product existing = productMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("商品不存在");
        }
        Product product = toEntity(request);
        product.setProductId(id);
        productMapper.update(product);
        return productMapper.findById(id);
    }

    public void deleteProduct(int id) {
        if (productMapper.countPurchasesByProduct(id) > 0) {
            throw new BusinessException("该商品已有历史购买记录，不允许删除");
        }
        if (productMapper.deleteById(id) == 0) {
            throw new BusinessException("商品不存在");
        }
    }

    private Product toEntity(ProductRequest request) {
        Product product = new Product();
        product.setItemName(request.itemName().trim());
        product.setCategory(request.category().trim());
        product.setSize(request.size().trim());
        product.setColor(request.color().trim());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setDescription(request.description() == null ? "" : request.description().trim());
        return product;
    }
}
