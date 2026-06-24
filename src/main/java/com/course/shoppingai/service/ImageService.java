package com.course.shoppingai.service;

import com.course.shoppingai.common.BusinessException;
import com.course.shoppingai.entity.ProductImage;
import com.course.shoppingai.mapper.ProductImageMapper;
import com.course.shoppingai.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageService {
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final ProductImageMapper productImageMapper;
    private final ProductMapper productMapper;
    private final Path storageDir;
    private final String urlPrefix;

    public ImageService(ProductImageMapper productImageMapper,
                        ProductMapper productMapper,
                        @Value("${app.image.storage-path:src/main/resources/image}") String storagePath,
                        @Value("${app.image.url-prefix:/images}") String urlPrefix) throws IOException {
        this.productImageMapper = productImageMapper;
        this.productMapper = productMapper;
        this.storageDir = Paths.get(storagePath).toAbsolutePath().normalize();
        this.urlPrefix = urlPrefix.startsWith("/") ? urlPrefix : "/" + urlPrefix;
        Files.createDirectories(this.storageDir);
    }

    public String uploadCover(int productId, MultipartFile file) {
        if (productMapper.findById(productId) == null) {
            throw new BusinessException("商品不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择图片文件");
        }
        String ext = extension(file.getOriginalFilename());
        if (!ALLOWED.contains(ext)) {
            throw new BusinessException("仅支持 jpg/png/webp/gif 格式图片");
        }
        String storedName = "p" + productId + "_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = storageDir.resolve(storedName);
        try {
            file.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException("图片保存失败：" + ex.getMessage());
        }
        String accessPath = urlPrefix + "/" + storedName;
        productImageMapper.deleteCoverByProductId(productId);
        ProductImage image = new ProductImage();
        image.setProductId(productId);
        image.setFileName(file.getOriginalFilename());
        image.setFilePath(accessPath);
        image.setIsCover(1);
        image.setSortOrder(0);
        productImageMapper.insert(image);
        return accessPath;
    }

    public Path storageDirectory() {
        return storageDir;
    }

    private String extension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
