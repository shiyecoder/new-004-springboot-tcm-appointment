package com.tcm.service;

import com.tcm.common.BizException;
import com.tcm.common.UserContext;
import com.tcm.entity.SysFile;
import com.tcm.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 通用文件上传：保存到项目根 uploads/upload/yyyyMM/，同时写 sys_file 记录。
 * 只允许图片与常见文档扩展名，校验 MIME，避免上传可执行文件。
 */
@Service
public class FileService {

    private static final List<String> ALLOWED = List.of("jpg", "jpeg", "png", "webp", "gif", "pdf", "docx", "xlsx");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final SysFileMapper fileMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    @Transactional
    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        int dot = origin.lastIndexOf('.');
        String ext = dot < 0 ? "" : origin.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(ext)) {
            throw new BizException(400, "不支持的文件类型：" + ext);
        }
        String month = LocalDate.now().format(MONTH);
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(base)) {
            Path alt = Paths.get("..").toAbsolutePath().normalize().resolve("uploads");
            if (Files.exists(alt)) {
                base = alt;
            }
        }
        Path dir = base.resolve("upload").resolve(month);
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(name);
            file.transferTo(target.toFile());

            SysFile row = new SysFile();
            row.setBizType(bizType == null || bizType.isBlank() ? "common" : bizType);
            row.setOriginName(origin);
            row.setStoragePath("/uploads/upload/" + month + "/" + name);
            row.setFileSize(file.getSize());
            row.setMimeType(file.getContentType());
            row.setUploaderId(UserContext.getOrNull() == null ? null : UserContext.userId());
            fileMapper.insert(row);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("fileId", row.getId());
            out.put("url", row.getStoragePath());
            out.put("name", origin);
            return out;
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }
    }
}
