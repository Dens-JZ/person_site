package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.UploadFile;
import cn.djzhwq.site.mapper.UploadFileMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

/**
 * 管理端：图片上传
 */
@RestController
@RequestMapping("/api/admin/upload")
public class UploadController {

    private static final Set<String> ALLOWED_EXT =
            Set.of("jpg", "jpeg", "png", "gif", "webp", "svg", "ico", "bmp");

    private final String uploadDir;
    private final UploadFileMapper uploadFileMapper;

    public UploadController(@Value("${site.upload-dir}") String uploadDir, UploadFileMapper uploadFileMapper) {
        // 相对路径需转为绝对路径：MultipartFile.transferTo 会把相对路径解析到 Tomcat 临时目录，导致写入失败
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize().toString();
        this.uploadFileMapper = uploadFileMapper;
    }

    @PostMapping
    public R<UploadVo> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) throws IOException {
        if (file.isEmpty()) {
            throw new BizException("文件为空");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("不支持的文件类型：" + ext);
        }
        LocalDate today = LocalDate.now();
        String subDir = "%d/%02d".formatted(today.getYear(), today.getMonthValue());
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        File dir = new File(uploadDir, subDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("创建上传目录失败");
        }
        File target = new File(dir, filename);
        file.transferTo(target);

        String url = "/upload/" + subDir + "/" + filename;

        // 记录文件
        UploadFile record = new UploadFile();
        record.setFilename(filename);
        record.setOriginalName(original);
        record.setPath(url);
        record.setSize(file.getSize());
        record.setMime(file.getContentType());
        uploadFileMapper.insert(record);

        UploadVo vo = new UploadVo();
        vo.setUrl(url);
        vo.setFilename(original);
        vo.setSize(file.getSize());
        return R.ok(vo);
    }

    @Data
    public static class UploadVo {
        private String url;
        private String filename;
        private Long size;
    }
}
