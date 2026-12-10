package com.industrialerp.masters.controller;

import com.industrialerp.masters.dto.ImportResult;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.service.MasterImportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Excel Import")
@RestController
@RequestMapping("/api/{master:items|customers|suppliers}/import")
public class MasterImportController {
    private final MasterImportService service;

    public MasterImportController(MasterImportService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult run(@PathVariable String master, @RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new BadRequestException("Choose an Excel (.xlsx) file to import.");
        }
        try (var in = file.getInputStream()) {
            return service.run(master, in);
        }
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template(@PathVariable String master) {
        String filename = master.substring(0, master.length() - 1) + "-import-template.xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(service.template(master));
    }
}
