package com.MCIT.ArchiveManagementSystem.dtos.reports;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class MakhzanReportDataDTO {
    private String managementName;
    private LocalDate dateFrom;
    private LocalDate dateTo;
    private String generatedOn;

    private long totalReceipts;
    private long totalAnnualReports;
    private long totalSubmissionReports;
    private long totalWarada;
    private long totalSadera;
    private long grandTotal;

    private List<MakzanReceiptRowDTO> receiptRows;
    private List<MakzanAnnualReportRowDTO> annualReportRows;
    private List<MakzanSubmissionReportRowDTO> submissionReportRows;
    private List<MakhzanWaradaSaderaRowDTO> waradaSaderaRows;
    private Map<String, Long> byDate; // day -> number of documents
}