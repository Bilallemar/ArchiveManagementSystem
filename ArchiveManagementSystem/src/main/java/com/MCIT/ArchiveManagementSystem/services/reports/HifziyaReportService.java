package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.MCIT.ArchiveManagementSystem.dtos.reports.HifziyaReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.Org;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.HifziyaHazari;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.HifziyaWaradaSadera;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.MinotMakatib;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.Sawanih;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.ShuraAaliResolution;
import com.MCIT.ArchiveManagementSystem.repositories.ManagementRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.HifziyaHazariRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.HifziyaWaradaSaderaRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.MinotMakatibRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.SawanihRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.ShuraAaliResolutionRepository;

import lombok.RequiredArgsConstructor;

/**
 * PERIOD SEMANTICS — read before modifying filters below.
 *
 * This report answers "how much work did Hifziya perform during the
 * selected 3-month period", not "which records are nominally about the
 * selected year". Two different date sources are used depending on
 * what each entity actually stores:
 *
 * CATEGORY A — entities with a real business date (Sawanih,
 * HifziyaWaradaSadera, ShuraAaliResolution.sendDate): filtered
 * directly against dateFrom/dateTo. This is the ground truth.
 *
 * CATEGORY B — entities that only store a bare `year` integer
 * (HifziyaHazari, MinotMakatib): `year` is NOT used for period
 * filtering, because a year alone can't tell you which quarter a
 * record belongs to, and using it would put every record for that
 * year into every quarter's report. Instead these are filtered by
 * `createdDate` (from Auditable), which reflects when the management
 * actually registered the record — i.e. the real work being measured.
 * `year` is still returned/displayed as a label on each row; it is
 * simply not a filter criterion.
 */
@Service
@RequiredArgsConstructor
public class HifziyaReportService {

    private static final String HIFZIYA_MANAGEMENT_NAME = "Hifziya";
    private static final int TOP_N = 5;

    private final SawanihRepository sawanihRepository;
    private final HifziyaHazariRepository hifziyaHazariRepository;
    private final HifziyaWaradaSaderaRepository hifziyaWaradaSaderaRepository;
    private final MinotMakatibRepository minotMakatibRepository;
    private final ShuraAaliResolutionRepository shuraAaliResolutionRepository;
    private final ManagementRepository managementRepository;
    private final HifziyaExcelReportGenerator excelReportGenerator;
    private final HifziyaNarrativeReportGenerator narrativeReportGenerator;

    public HifziyaReportDataDTO buildReportData(LocalDate dateFrom, LocalDate dateTo) {
        Management management = managementRepository.findByManagementName(HIFZIYA_MANAGEMENT_NAME)
                .orElseThrow(() -> new RuntimeException("Hifziya management not found"));

        // ---- Category A: real business dates ----

        List<Sawanih> sawanihList = sawanihRepository.findByManagement(management).stream()
                .filter(s -> matchesDate(sawanihDate(s), dateFrom, dateTo))
                .collect(Collectors.toList());

        List<HifziyaWaradaSadera> waradaSaderaList = hifziyaWaradaSaderaRepository.findByManagement(management).stream()
                .filter(w -> matchesDate(effectiveDate(w), dateFrom, dateTo))
                .collect(Collectors.toList());

        long totalIncoming = waradaSaderaList.stream()
                .filter(w -> w.getDirection() != null && w.getDirection().toString().toUpperCase().contains("INCOMING"))
                .count();
        long totalOutgoing = waradaSaderaList.stream()
                .filter(w -> w.getDirection() != null && w.getDirection().toString().toUpperCase().contains("OUTGOING"))
                .count();

        // ShuraAaliResolution HAS a real sendDate — use it directly, not
        // approvalYear (approvalYear is a manually-entered label, not a
        // reliable period-filtering field).
        List<ShuraAaliResolution> shuraList = shuraAaliResolutionRepository.findByManagement(management).stream()
                .filter(s -> matchesDate(s.getSendDate(), dateFrom, dateTo))
                .collect(Collectors.toList());

        long totalMosawaba = shuraList.stream()
                .filter(s -> s.getDirection() != null && s.getDirection().toString().equalsIgnoreCase("MOSAWABA"))
                .count();
        long totalYadasht = shuraList.stream()
                .filter(s -> s.getDirection() != null && s.getDirection().toString().equalsIgnoreCase("YADASHT"))
                .count();

        // ---- Category B: year-only entities, filtered by createdDate ----

        List<HifziyaHazari> allHazari = hifziyaHazariRepository.findByManagement(management).stream()
                .filter(h -> matchesCreatedDate(h.getCreatedDate(), dateFrom, dateTo))
                .collect(Collectors.toList());

        List<HifziyaHazari> hazariList = allHazari.stream()
                .filter(h -> h.getIsIndraj() == null || !h.getIsIndraj())
                .collect(Collectors.toList());

        List<HifziyaHazari> indrajList = allHazari.stream()
                .filter(h -> h.getIsIndraj() != null && h.getIsIndraj())
                .collect(Collectors.toList());

        List<MinotMakatib> minotList = minotMakatibRepository.findByManagement(management).stream()
                .filter(m -> matchesCreatedDate(m.getCreatedDate(), dateFrom, dateTo))
                .collect(Collectors.toList());

        long grandTotal = sawanihList.size() + hazariList.size() + indrajList.size()
                + waradaSaderaList.size() + minotList.size() + shuraList.size();

        Map<String, Long> sawanihByOrg = groupByOrgName(sawanihList,
                s -> s.getOrg() != null ? s.getOrg().getName() : null);
        Map<String, Long> hazariByOrg = groupByOrgName(hazariList,
                h -> h.getOrg() != null ? h.getOrg().getName() : null);
        Map<String, Long> indrajByOrg = groupByOrgName(indrajList,
                h -> h.getOrg() != null ? h.getOrg().getName() : null);
        Map<String, Long> waradaSaderaByOrg = groupByOrgName(waradaSaderaList,
                w -> w.getReceiverOrg() != null ? w.getReceiverOrg().getName() : null);
        Map<String, Long> minotMakatibByOrg = groupByOrgName(minotList,
                m -> m.getOrg() != null ? m.getOrg().getName() : null);
        Map<String, Long> shuraByOrg = groupByOrgName(shuraList,
                s -> s.getOrg() != null ? s.getOrg().getName() : null);

        return HifziyaReportDataDTO.builder()
                .managementName(management.getManagementName())
                .dateFrom(dateFrom)
                .dateTo(dateTo)
                .generatedOn(LocalDate.now().toString())
                .totalSawanih(sawanihList.size())
                .totalHazari(hazariList.size())
                .totalIndraj(indrajList.size())
                .totalWaradaSaderaIncoming(totalIncoming)
                .totalWaradaSaderaOutgoing(totalOutgoing)
                .totalMinotMakatib(minotList.size())
                .totalMosawaba(totalMosawaba)
                .totalYadasht(totalYadasht)
                .grandTotal(grandTotal)
                .sawanihByOrg(sawanihByOrg)
                .hazariByOrg(hazariByOrg)
                .indrajByOrg(indrajByOrg)
                .waradaSaderaByOrg(waradaSaderaByOrg)
                .minotMakatibByOrg(minotMakatibByOrg)
                .shuraByOrg(shuraByOrg)
                .byDate(ReportCounts.byDate(Stream.of(
                        sawanihList.stream().map(this::sawanihDate),
                        waradaSaderaList.stream().map(this::effectiveDate),
                        shuraList.stream().map(ShuraAaliResolution::getSendDate),
                        allHazari.stream().map(h -> createdDay(h.getCreatedDate())),
                        minotList.stream().map(m -> createdDay(m.getCreatedDate())))
                        .flatMap(dates -> dates)))
                .byOrg(ReportCounts.byName(Stream.of(
                        sawanihList.stream().map(s -> orgName(s.getOrg())),
                        waradaSaderaList.stream().map(w -> orgName(otherOrg(w))),
                        shuraList.stream().map(s -> orgName(s.getOrg())),
                        allHazari.stream().map(h -> orgName(h.getOrg())),
                        minotList.stream().map(m -> orgName(m.getOrg())))
                        .flatMap(names -> names)))
                .build();
    }

    public byte[] generateExcel(LocalDate dateFrom, LocalDate dateTo, String lang) {
        HifziyaReportDataDTO data = buildReportData(dateFrom, dateTo);
        ReportLanguage language = ReportLanguage.fromCode(lang);
        NarrativeReportDTO narrative = narrativeReportGenerator.build(data, language);
        return excelReportGenerator.generate(narrative, language);
    }

    // ---------- Helpers ----------

    private LocalDate createdDay(java.time.LocalDateTime createdDate) {
        return createdDate == null ? null : createdDate.toLocalDate();
    }

    private String orgName(Org org) {
        return org == null ? null : org.getName();
    }

    // The organization on the other side: who sent it to us, or whom we sent it to
    private Org otherOrg(HifziyaWaradaSadera w) {
        boolean outgoing = w.getDirection() != null && "OUTGOING".equals(w.getDirection().toString());
        return outgoing ? w.getReceiverOrg() : w.getSenderOrg();
    }

    private LocalDate sawanihDate(Sawanih s) {
        return s.getIncommingDate() != null ? s.getIncommingDate() : s.getOutgoingDate();
    }

    private LocalDate effectiveDate(HifziyaWaradaSadera w) {
        return w.getIncommingDate() != null ? w.getIncommingDate() : w.getOutgoingDate();
    }

    private boolean matchesDate(LocalDate date, LocalDate from, LocalDate to) {
        if (date == null)
            return from == null && to == null;
        if (from != null && date.isBefore(from))
            return false;
        if (to != null && date.isAfter(to))
            return false;
        return true;
    }

    private boolean matchesCreatedDate(java.time.LocalDateTime createdDate, LocalDate from, LocalDate to) {
        if (createdDate == null)
            return from == null && to == null;
        return matchesDate(createdDate.toLocalDate(), from, to);
    }

    private <T> Map<String, Long> groupByOrgName(List<T> items, java.util.function.Function<T, String> nameExtractor) {
        Map<String, Long> counts = items.stream()
                .map(nameExtractor)
                .map(name -> (name == null || name.isBlank()) ? "نامعلومه اداره" : name)
                .collect(Collectors.groupingBy(n -> n, LinkedHashMap::new, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(TOP_N)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }
}