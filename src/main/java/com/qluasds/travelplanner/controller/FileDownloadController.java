package com.qluasds.travelplanner.controller;

import com.qluasds.travelplanner.constant.FileConstant;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 提供 tmp/excel 下生成文件的 HTTP 下载，供前端页面拉取 xlsx。
 */
@RestController
@RequestMapping("/files")
@CrossOrigin(origins = "*")
public class FileDownloadController {

    @GetMapping("/excel/{filename:.+}")
    public ResponseEntity<Resource> downloadExcel(@PathVariable String filename) {
        if (!isSafeExcelFileName(filename)) {
            return ResponseEntity.badRequest().build();
        }
        Path path = Paths.get(FileConstant.FILE_SAVE_DIR, "excel", filename);
        if (!Files.isRegularFile(path)) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resource);
    }

    private static boolean isSafeExcelFileName(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        if (!name.toLowerCase().endsWith(".xlsx")) {
            return false;
        }
        return !name.contains("..") && !name.contains("/") && !name.contains("\\");
    }
}
