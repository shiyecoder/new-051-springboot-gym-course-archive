package com.gym.fit.service;

import com.gym.fit.common.BizException;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.SysFile;
import com.gym.fit.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文件上传：落到项目根 uploads/upload/yyyyMM/，记录 sys_file（需求文档硬性要求 1/5）。
 * 校验扩展名与大小，禁止可执行文件；返回相对路径供前端预览与入库。
 */
@Service
public class FileService {

    private static final Set<String> ALLOWED = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "webp", "gif", "pdf", "docx", "xlsx"));

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    private final SysFileMapper fileMapper;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) throw new BizException(400, "请选择文件");
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED.contains(ext)) throw new BizException(400, "不支持的文件类型：" + ext);
        if (file.getSize() > 8 * 1024 * 1024) throw new BizException(400, "单张图片不能超过 8MB");

        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(uploadDir, "upload/" + month);
        if (!dir.exists() && !dir.mkdirs()) throw new BizException(500, "上传目录创建失败");
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File dest = new File(dir, name);
        try {
            file.transferTo(dest);
        } catch (Exception e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }
        String url = "/uploads/upload/" + month + "/" + name;

        SysFile sf = new SysFile();
        sf.setBizType(bizType == null || bizType.isEmpty() ? "common" : bizType);
        sf.setOriginName(origin);
        sf.setStoragePath(url);
        sf.setFileSize(file.getSize());
        sf.setMimeType(file.getContentType());
        sf.setUploaderId(UserContext.id());
        sf.setCreateTime(LocalDateTime.now());
        fileMapper.insert(sf);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fileId", sf.getId());
        r.put("url", url);
        r.put("name", origin);
        r.put("size", file.getSize());
        return r;
    }
}
