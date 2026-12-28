package com.MCIT.ArchiveManagementSystem.dtos;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardCardDTO {
    private String title;
    private long value;
    private long weeklyValue;   // "this month" (date-based) or "this year" (year-based) count
    private boolean showYear;   // true → trend badge says "دې کال", false → "دې میاشت"
    private String color;
    private List<Integer> sparkline; // last up-to-7 monthly points for the mini chart
}