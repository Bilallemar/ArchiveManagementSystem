package com.MCIT.ArchiveManagementSystem.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.MCIT.ArchiveManagementSystem.dtos.reports.HifziyaReportDataDTO;
import com.MCIT.ArchiveManagementSystem.services.reports.HifziyaReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports/hifziya")
@RequiredArgsConstructor
public class HifziyaReportController {

  private final HifziyaReportService reportService;

  @GetMapping("/preview")
  public ResponseEntity<HifziyaReportDataDTO> preview(
      @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo) {

    return ResponseEntity.ok(reportService.buildReportData(dateFrom, dateTo));
  }

  @GetMapping
  public ResponseEntity<byte[]> download(
      @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
      @RequestParam(required = false, defaultValue = "ps") String lang) {

    byte[] excel = reportService.generateExcel(dateFrom, dateTo, lang);

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=hifziya-report.xlsx")
        .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .body(excel);
  }
}