package com.MCIT.ArchiveManagementSystem.dtos;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardStatsDTO {
    private List<String> months;                 // x-axis labels, empty for admin (admin's chart comes from /hijri-monthly)
    private List<DashboardCardDTO> cards;
    private List<DashboardSeriesDTO> chartSeries; // empty for admin
    private List<DashboardPieSegmentDTO> pieSegments;
}