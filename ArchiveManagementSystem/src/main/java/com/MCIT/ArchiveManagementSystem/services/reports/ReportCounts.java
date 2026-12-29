package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Small counts that the report charts are drawn from. */
final class ReportCounts {

    private ReportCounts() {
    }

    /** Number of records per day: "2026-12-29" -> 4. Records without a date are left out. */
    static Map<String, Long> byDate(Stream<LocalDate> dates) {
        return dates.filter(Objects::nonNull)
                .collect(Collectors.groupingBy(LocalDate::toString, TreeMap::new, Collectors.counting()));
    }

    /** Number of records per name. Records without a name are counted under "". */
    static Map<String, Long> byName(Stream<String> names) {
        return names.map(name -> name == null ? "" : name.trim())
                .collect(Collectors.groupingBy(name -> name, TreeMap::new, Collectors.counting()));
    }
}
