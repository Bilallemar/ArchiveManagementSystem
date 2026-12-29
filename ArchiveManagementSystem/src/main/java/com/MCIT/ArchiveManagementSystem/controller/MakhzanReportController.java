package com.MCIT.ArchiveManagementSystem.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.MCIT.ArchiveManagementSystem.dtos.reports.MakhzanReportDataDTO;
import com.MCIT.ArchiveManagementSystem.services.reports.MakhzanReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports/makhzan")
@RequiredArgsConstructor
public class MakhzanReportController {

    private final MakhzanReportService reportService;

    @GetMapping("/preview")
    public ResponseEntity<MakhzanReportDataDTO> preview(
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            Authentication authentication) {

        return ResponseEntity.ok(reportService.buildReportData(authentication.getName(), dateFrom, dateTo));
    }

    @GetMapping
    public ResponseEntity<byte[]> download(
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false, defaultValue = "ps") String lang,
            Authentication authentication) {

        byte[] excel = reportService.generateExcel(authentication.getName(), dateFrom, dateTo, lang);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=makhzan-report.xlsx")
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }
}