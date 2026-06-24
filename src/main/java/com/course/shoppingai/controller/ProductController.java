package com.course.shoppingai.controller;

import com.course.shoppingai.common.PageResult;
import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.common.Result;
import com.course.shoppingai.dto.ProductPageQuery;
import com.course.shoppingai.dto.ProductRequest;
import com.course.shoppingai.entity.Product;
import com.course.shoppingai.service.AnalyticsService;
import com.course.shoppingai.service.ImageService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final AnalyticsService analyticsService;
    private final ImageService imageService;

    public ProductController(AnalyticsService analyticsService, ImageService imageService) {
        this.analyticsService = analyticsService;
        this.imageService = imageService;
    }

    @GetMapping
    public Result<PageResult<Product>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false, defaultValue = "newest") String sort) {
        log.info("调用 AnalyticsService.productPage，分页查询商品，page={}, size={}, keyword={}, category={}, sort={}",
                page, size, keyword, category, sort);
        return Result.ok(analyticsService.productPage(
                new ProductPageQuery(page, size, keyword, category, sort)));
    }

    @GetMapping("/categories")
    public Result<List<String>> categories() {
        log.info("调用 AnalyticsService.productCategories，查询商品品类列表");
        return Result.ok(analyticsService.productCategories());
    }

    @GetMapping("/{id}")
    public Result<Product> detail(@PathVariable int id) {
        log.info("调用 AnalyticsService.productDetail，查询商品详情，productId={}", id);
        return Result.ok(analyticsService.productDetail(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<Product> add(@Valid @RequestBody ProductRequest request) {
        log.info("调用 AnalyticsService.addProduct，新增商品，itemName={}, category={}",
                request.itemName(), request.category());
        return Result.ok("商品已新增", analyticsService.addProduct(request));
    }

    @PostMapping("/{id}/cover")
    @RequireRole("ADMIN")
    public Result<Map<String, String>> uploadCover(@PathVariable int id,
                                                   @RequestParam("file") MultipartFile file) {
        log.info("调用 ImageService.uploadCover，上传商品封面，productId={}, fileName={}, size={}",
                id, file.getOriginalFilename(), file.getSize());
        String url = imageService.uploadCover(id, file);
        return Result.ok("封面已上传", Map.of("coverUrl", url));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Product> update(@PathVariable int id, @Valid @RequestBody ProductRequest request) {
        log.info("调用 AnalyticsService.updateProduct，更新商品，productId={}, itemName={}",
                id, request.itemName());
        return Result.ok("商品已更新", analyticsService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable int id) {
        log.info("调用 AnalyticsService.deleteProduct，删除商品，productId={}", id);
        analyticsService.deleteProduct(id);
        return Result.ok("商品已删除", null);
    }
}
