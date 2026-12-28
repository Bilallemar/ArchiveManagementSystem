package com.MCIT.ArchiveManagementSystem.dtos;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardSeriesDTO {
    private String label;
    private String color;
    private List<Integer> data; // one value per entry in DashboardStatsDTO.months
}