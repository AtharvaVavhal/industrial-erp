package com.industrialerp.masters.controller;

import com.industrialerp.masters.service.MasterExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Excel Export")
@RestController
@RequestMapping("/api")
public class MasterExportController {
    private final MasterExportService service;

    public MasterExportController(MasterExportService service) {
        this.service = service;
    }

    @GetMapping("/items/export")
    public ResponseEntity<byte[]> items(@RequestParam(required = false) String q) {
        return download("item-master.xlsx", service.items(q));
    }

    @GetMapping("/customers/export")
    public ResponseEntity<byte[]> customers(@RequestParam(required = false) String q) {
        return download("customer-master.xlsx", service.customers(q));
    }

    @GetMapping("/suppliers/export")
    public ResponseEntity<byte[]> suppliers(@RequestParam(required = false) String q) {
        return download("supplier-master.xlsx", service.suppliers(q));
    }

    private static ResponseEntity<byte[]> download(String filename, byte[] workbook) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(workbook);
    }
}
