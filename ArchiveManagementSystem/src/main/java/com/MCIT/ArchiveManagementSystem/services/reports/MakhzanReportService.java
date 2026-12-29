package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.MCIT.ArchiveManagementSystem.dtos.reports.MakhzanReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.MakhzanWaradaSaderaRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.MakzanAnnualReportRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.MakzanReceiptRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.MakzanSubmissionReportRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakhzanWaradaSadera;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanAnnualReport;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanReceipt;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanSubmissionReport;
import com.MCIT.ArchiveManagementSystem.repositories.ManagementRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakhzanWaradaSaderaRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanAnnualReportRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanReceiptRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanSubmissionReportRepository;

import lombok.RequiredArgsConstructor;

/**
 * PERIOD SEMANTICS — read before modifying filters below.
 *
 * This report answers "how much work did Makhzan perform during the
 * selected 3-month period", not "which records are nominally about the
 * selected year". Two different date sources are used depending on
 * what each entity actually stores:
 *
 *  CATEGORY A — entities with a real business date (MakzanReceipt.letterDate,
 *  MakhzanWaradaSadera.incommingDate/outgoingDate): filtered directly
 *  against dateFrom/dateTo. This is the ground truth.
 *
 *  CATEGORY B — entities that only store a bare `year` integer
 *  (MakzanAnnualReport, MakzanSubmissionReport): `year` is NOT used
 *  for period filtering, because a year alone can't tell you which
 *  quarter a record belongs to, and using it would put every record
 *  for that year into every quarter's report. Instead these are
 *  filtered by `createdDate` (from Auditable), which reflects when
 *  the management actually registered the record — i.e. the real
 *  work being measured. `year` is still returned/displayed as a label
 *  on each row; it is simply not a filter criterion.
 */
@Service
@RequiredArgsConstructor
public class MakhzanReportService {

  private static final String MAKHZAN_MANAGEMENT_NAME = "Makhzan";

  private final MakzanReceiptRepository makzanReceiptRepository;
  private final MakzanAnnualReportRepository makzanAnnualReportRepository;
  private final MakzanSubmissionReportRepository makzanSubmissionReportRepository;
  private final MakhzanWaradaSaderaRepository makhzanWaradaSaderaRepository;
  private final ManagementRepository managementRepository;
  private final MakhzanExcelReportGenerator excelReportGenerator;
  private final MakhzanNarrativeReportGenerator narrativeReportGenerator;

  public MakhzanReportDataDTO buildReportData(String username, LocalDate dateFrom, LocalDate dateTo) {
    // This endpoint is specifically for the Makhzan report, regardless of
    // which management the requesting user happens to be assigned to.
    Management management = managementRepository.findByManagementName(MAKHZAN_MANAGEMENT_NAME)
        .orElseThrow(() -> new RuntimeException("Makhzan management not found"));

    // ---- Category A: real business dates ----

    List<MakzanReceipt> receipts = makzanReceiptRepository.findByManagement(management).stream()
        .filter(r -> matchesDate(r.getLetterDate(), dateFrom, dateTo))
        .collect(Collectors.toList());

    List<MakhzanWaradaSadera> waradaSadera = makhzanWaradaSaderaRepository.findByManagement(management).stream()
        .filter(r -> matchesDate(effectiveDate(r), dateFrom, dateTo))
        .collect(Collectors.toList());

    long totalWarada = waradaSadera.stream()
        .filter(r -> r.getDirection() != null && r.getDirection().toString().toUpperCase().contains("INCOMING"))
        .count();
    long totalSadera = waradaSadera.stream()
        .filter(r -> r.getDirection() != null && r.getDirection().toString().toUpperCase().contains("OUTGOING"))
        .count();

    // ---- Category B: year-only entities, filtered by createdDate ----

    List<MakzanAnnualReport> annualReports = makzanAnnualReportRepository.findByManagement(management).stream()
        .filter(r -> matchesCreatedDate(r.getCreatedDate(), dateFrom, dateTo))
        .collect(Collectors.toList());

    List<MakzanSubmissionReport> submissionReports = makzanSubmissionReportRepository.findByManagement(management)
        .stream()
        .filter(r -> matchesCreatedDate(r.getCreatedDate(), dateFrom, dateTo))
        .collect(Collectors.toList());

    long grandTotal = receipts.size() + annualReports.size() + submissionReports.size() + waradaSadera.size();

    return MakhzanReportDataDTO.builder()
        .managementName(management.getManagementName())
        .dateFrom(dateFrom)
        .dateTo(dateTo)
        .generatedOn(LocalDate.now().toString())
        .totalReceipts(receipts.size())
        .totalAnnualReports(annualReports.size())
        .totalSubmissionReports(submissionReports.size())
        .totalWarada(totalWarada)
        .totalSadera(totalSadera)
        .grandTotal(grandTotal)
        .receiptRows(receipts.stream().map(this::toReceiptRow).collect(Collectors.toList()))
        .annualReportRows(annualReports.stream().map(this::toAnnualRow).collect(Collectors.toList()))
        .submissionReportRows(submissionReports.stream().map(this::toSubmissionRow).collect(Collectors.toList()))
        .waradaSaderaRows(waradaSadera.stream().map(this::toWaradaSaderaRow).collect(Collectors.toList()))
        .byDate(ReportCounts.byDate(Stream.of(
            receipts.stream().map(MakzanReceipt::getLetterDate),
            waradaSadera.stream().map(this::effectiveDate),
            annualReports.stream().map(r -> createdDay(r.getCreatedDate())),
            submissionReports.stream().map(r -> createdDay(r.getCreatedDate())))
            .flatMap(dates -> dates)))
        .build();
  }

  public byte[] generateExcel(String username, LocalDate dateFrom, LocalDate dateTo, String lang) {
    MakhzanReportDataDTO data = buildReportData(username, dateFrom, dateTo);
    NarrativeReportDTO narrative = narrativeReportGenerator.build(data);
    return excelReportGenerator.generate(data, narrative, ReportLanguage.fromCode(lang));
  }

  // ---------- Row mapping ----------

  private MakzanReceiptRowDTO toReceiptRow(MakzanReceipt r) {
    return MakzanReceiptRowDTO.builder()
        .docNo(cleanText(r.getDocNo()))
        .department(cleanText(r.getDepartment()))
        .orgName(r.getOrg() != null ? cleanText(r.getOrg().getName()) : "")
        .letterNo(cleanText(r.getLetterNo()))
        .letterDate(r.getLetterDate())
        .subjectType(cleanText(r.getSubjectType()))
        .description(cleanText(r.getDescription()))
        .build();
  }

  private MakzanAnnualReportRowDTO toAnnualRow(MakzanAnnualReport r) {
    return MakzanAnnualReportRowDTO.builder()
        .provinceName(r.getProvince() != null ? cleanText(r.getProvince().getName()) : "")
        .districtName(r.getDistrict() != null ? cleanText(r.getDistrict().getName()) : "")
        .year(r.getYear())
        .docTypeName(r.getDocType() != null ? cleanText(r.getDocType().getName()) : "")
        .summaryWaseqa(cleanText(r.getSummaryWaseqa()))
        .description(cleanText(r.getDescription()))
        .build();
  }

  private MakzanSubmissionReportRowDTO toSubmissionRow(MakzanSubmissionReport r) {
    return MakzanSubmissionReportRowDTO.builder()
        .provinceName(r.getProvince() != null ? cleanText(r.getProvince().getName()) : "")
        .districtName(r.getDistrict() != null ? cleanText(r.getDistrict().getName()) : "")
        .year(r.getYear())
        .docTypeName(r.getDocType() != null ? cleanText(r.getDocType().getName()) : "")
        .summaryWaseqa(cleanText(r.getSummaryWaseqa()))
        .description(cleanText(r.getDescription()))
        .build();
  }

  private MakhzanWaradaSaderaRowDTO toWaradaSaderaRow(MakhzanWaradaSadera r) {
    return MakhzanWaradaSaderaRowDTO.builder()
        .no(cleanText(r.getNo()))
        .orgName(r.getSenderOrg() != null
            ? cleanText(r.getSenderOrg().getName())
            : "")
        .letterNumber(cleanText(r.getLetterNumber()))
        .date(effectiveDate(r))
        .direction(r.getDirection() != null ? r.getDirection().toString() : "")
        .subjectType(cleanText(r.getSubjectType()))
        .summary(cleanText(r.getSummary()))
        .description(cleanText(r.getDescription()))
        .build();
  }

  // ---------- Helpers ----------

  private LocalDate createdDay(LocalDateTime createdDate) {
    return createdDate == null ? null : createdDate.toLocalDate();
  }

  private LocalDate effectiveDate(MakhzanWaradaSadera r) {
    return r.getIncommingDate() != null ? r.getIncommingDate() : r.getOutgoingDate();
  }

  private boolean matchesDate(LocalDate date, LocalDate from, LocalDate to) {
    if (date == null) return from == null && to == null;
    if (from != null && date.isBefore(from)) return false;
    if (to != null && date.isAfter(to)) return false;
    return true;
  }

  private boolean matchesCreatedDate(LocalDateTime createdDate, LocalDate from, LocalDate to) {
    if (createdDate == null) return from == null && to == null;
    return matchesDate(createdDate.toLocalDate(), from, to);
  }

  private String cleanText(String text) {
    if (text == null)
      return "";
    return text.replace("\u200C", "").replace("\u064A", "\u06CC");
  }
}