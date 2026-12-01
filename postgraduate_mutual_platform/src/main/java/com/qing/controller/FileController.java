package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.IgnoreAuth;
import com.qing.common.R;
import com.qing.config.UploadStorage;
import com.qing.entity.ConfigEntity;
import com.qing.entity.EIException;
import com.qing.service.ConfigService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import com.qing.config.UploadPolicy;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import org.springframework.http.CacheControl;

/**
 * 上传文件映射表
 */
@RestController
@RequestMapping("file")
@SuppressWarnings({"unchecked", "rawtypes"})
public class FileController {

    @Autowired
    private ConfigService configService;

    @Autowired
    private UploadStorage uploadStorage;

    @Autowired
    private UploadPolicy uploadPolicy;

    @Autowired
    private javax.servlet.http.HttpServletRequest servletRequest;

    /**
     * 上传文件
     */
    @PostMapping("/upload")
    public R upload(@RequestParam("file") MultipartFile file, String type) throws Exception {
        UploadPolicy.StoredFile storedFile = uploadPolicy.validate(file);
        Path upload = uploadStorage.getUploadDirectory();
        file.transferTo(upload.resolve(storedFile.getFileName()).toFile());

        if (StringUtils.isNotBlank(type) && "1".equals(type)) {
            if (!CurrentUser.isAdmin(servletRequest)) {
                throw new ApiException(403, "仅管理员可修改全局封面配置");
            }
            ConfigEntity configEntity = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", "faceFile"));
            if (configEntity == null) {
                configEntity = new ConfigEntity();
                configEntity.setName("faceFile");
            }
            configEntity.setValue(storedFile.getFileName());
            configService.insertOrUpdate(configEntity);
        }

        return R.ok().put("file", storedFile.getFileName());
    }

    /**
     * 下载文件
     */
    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam String fileName) {
        try {
            if (!fileName.matches("[a-f0-9]{32}\\.(jpg|jpeg|png|gif|pdf|zip)")) {
                return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
            }
            Path upload = uploadStorage.getUploadDirectory();
            Path file = upload.resolve(fileName).normalize();
            if (file.startsWith(upload) && Files.isRegularFile(file)) {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                headers.setContentDispositionFormData("attachment", fileName);
                headers.setCacheControl(CacheControl.noStore());
                return new ResponseEntity<>(FileUtils.readFileToByteArray(file.toFile()), headers, HttpStatus.OK);
            }
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        } catch (IOException e) {
            throw new ApiException(500, "文件读取失败");
        }
    }

}
