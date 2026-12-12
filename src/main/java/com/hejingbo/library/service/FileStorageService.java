package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 图片上传与删除。文件保存到 app.upload-dir，数据库只保存访问 URL。
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final long MAX_SIZE = 15L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录: " + root, e);
        }
    }

    public StoredFile storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BusinessException.badRequest("单张图片不能超过 15MB");
        }

        String originalName = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        originalName = Paths.get(originalName).getFileName().toString();
        String extension = extensionOf(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw BusinessException.badRequest("仅支持 jpg、jpeg、png、webp、gif 格式的图片");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.startsWith("image/")) {
            throw BusinessException.badRequest("上传文件必须是图片");
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = root.resolve(fileName).normalize();
        if (!target.startsWith(root)) {
            throw BusinessException.badRequest("非法文件路径");
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(
                    fileName,
                    originalName,
                    contentType == null ? "image/" + extension : contentType,
                    file.getSize(),
                    "/uploads/" + fileName
            );
        } catch (IOException e) {
            log.error("保存上传图片失败", e);
            throw BusinessException.badRequest("图片保存失败，请稍后重试");
        }
    }

    public void deleteByUrl(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        String fileName = url.substring("/uploads/".length());
        if (fileName.contains("/") || fileName.contains("\\")) {
            return;
        }
        Path target = root.resolve(fileName).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("删除上传文件失败: {}", target, e);
        }
    }

    private String extensionOf(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredFile(String fileName, String originalName, String contentType, long size, String url) {
    }
}
