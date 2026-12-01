package com.qing.config;

import com.qing.security.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class UploadPolicy {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> TYPES = new HashMap<>();

    static {
        TYPES.put("jpg", "image/jpeg");
        TYPES.put("jpeg", "image/jpeg");
        TYPES.put("png", "image/png");
        TYPES.put("gif", "image/gif");
        TYPES.put("pdf", "application/pdf");
        TYPES.put("zip", "application/zip");
    }

    public StoredFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "上传文件不能为空");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "上传文件不能超过 5MB");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null) {
            throw new ApiException(400, "文件名不正确");
        }
        int dot = originalName.lastIndexOf('.');
        String extension = dot < 0 ? "" : originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!TYPES.containsKey(extension)) {
            throw new ApiException(400, "仅支持 JPG、PNG、GIF、PDF 或 ZIP 文件");
        }
        byte[] header = new byte[8];
        int length;
        try (InputStream inputStream = file.getInputStream()) {
            length = inputStream.read(header);
        } catch (IOException exception) {
            throw new ApiException(400, "无法读取上传文件");
        }
        if (!matches(extension, header, length)) {
            throw new ApiException(400, "文件内容与扩展名不匹配");
        }
        return new StoredFile(UUID.randomUUID().toString().replace("-", "") + "." + extension, TYPES.get(extension));
    }

    private boolean matches(String extension, byte[] header, int length) {
        if (length < 4) {
            return false;
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return unsigned(header[0]) == 0xff && unsigned(header[1]) == 0xd8 && unsigned(header[2]) == 0xff;
        }
        if ("png".equals(extension)) {
            return length >= 8 && unsigned(header[0]) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                    && header[4] == 0x0d && header[5] == 0x0a && header[6] == 0x1a && header[7] == 0x0a;
        }
        if ("gif".equals(extension)) {
            return header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
        }
        if ("pdf".equals(extension)) {
            return header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F' && header[4] == '-';
        }
        return unsigned(header[0]) == 0x50 && unsigned(header[1]) == 0x4b
                && (unsigned(header[2]) == 0x03 || unsigned(header[2]) == 0x05 || unsigned(header[2]) == 0x07);
    }

    private int unsigned(byte value) {
        return value & 0xff;
    }

    public static class StoredFile {
        private final String fileName;
        private final String contentType;

        private StoredFile(String fileName, String contentType) {
            this.fileName = fileName;
            this.contentType = contentType;
        }

        public String getFileName() {
            return fileName;
        }

        public String getContentType() {
            return contentType;
        }
    }
}
