package com.MCIT.ArchiveManagementSystem.dtos.reports;

import java.time.LocalDate;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class HifziyaReportDataDTO {
    private String managementName;
    private LocalDate dateFrom;
    private LocalDate dateTo;
    private String generatedOn;

    private long totalSawanih;
    private long totalHazari;
    private long totalIndraj;
    private long totalWaradaSaderaIncoming;
    private long totalWaradaSaderaOutgoing;
    private long totalMinotMakatib;
    private long totalMosawaba;
    private long totalYadasht;
    private long grandTotal;

    private Map<String, Long> sawanihByOrg;
    private Map<String, Long> hazariByOrg;
    private Map<String, Long> indrajByOrg;
    private Map<String, Long> waradaSaderaByOrg;
    private Map<String, Long> minotMakatibByOrg;
    private Map<String, Long> shuraByOrg;
    private Map<String, Long> byDate; // day -> number of documents
    private Map<String, Long> byOrg; // all categories together, not only the top 5
}