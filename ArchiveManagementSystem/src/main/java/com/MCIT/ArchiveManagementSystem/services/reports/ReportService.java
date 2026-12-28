package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.MCIT.ArchiveManagementSystem.dtos.reports.ArchiveReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.ArchiveReportRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.User;
import com.MCIT.ArchiveManagementSystem.models.ArchiveManagement.Archive;
import com.MCIT.ArchiveManagementSystem.models.ArchiveManagement.Nasharat;
import com.MCIT.ArchiveManagementSystem.repositories.UserRepository;
import com.MCIT.ArchiveManagementSystem.repositories.ArchiveManagement.ArchiveRepository;
import com.MCIT.ArchiveManagementSystem.repositories.ArchiveManagement.NasharatRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {
        private final ArchiveRepository archiveRepository;
        private final NasharatRepository nasharatRepository;
        private final UserRepository userRepository;
        private final ExcelReportGenerator excelReportGenerator;
        private final NarrativeReportGenerator narrativeReportGenerator;

        public ArchiveReportDataDTO buildReportData(String username, LocalDate dateFrom, LocalDate dateTo,
                        String direction) {
                User user = userRepository.findByUserName(username)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                Management management = user.getManagement();
                if (management == null) {
                        throw new RuntimeException("No management assigned to this user");
                }

                boolean hasDirectionFilter = direction != null && !direction.isBlank();

                // ---- Archive (has direction: INCOMING / OUTGOING) ----
                List<Archive> archiveDocs = archiveRepository.findByManagement(management);
                List<Archive> filteredArchive = archiveDocs.stream()
                                .filter(doc -> matchesDateRange(effectiveArchiveDate(doc), dateFrom, dateTo))
                                .filter(doc -> !hasDirectionFilter
                                                || doc.getDirection().toString().equalsIgnoreCase(direction))
                                .collect(Collectors.toList());

                long totalIncoming = filteredArchive.stream()
                                .filter(d -> d.getDirection().toString().toUpperCase().contains("INCOMING"))
                                .count();
                long totalOutgoing = filteredArchive.stream()
                                .filter(d -> d.getDirection().toString().toUpperCase().contains("OUTGOING"))
                                .count();

                // ---- Nasharat (no direction — only included when no direction filter is set)
                // ----
                List<Nasharat> nasharatDocs = hasDirectionFilter
                                ? List.of()
                                : nasharatRepository.findByManagement(management).stream()
                                                .filter(doc -> matchesDateRange(effectiveNasharatDate(doc), dateFrom,
                                                                dateTo))
                                                .collect(Collectors.toList());

                long totalNasharat = nasharatDocs.size();

                List<ArchiveReportRowDTO> rows = new java.util.ArrayList<>();
                filteredArchive.stream().map(this::toArchiveRowDto).forEach(rows::add);
                nasharatDocs.stream().map(this::toNasharatRowDto).forEach(rows::add);

                return ArchiveReportDataDTO.builder()
                                .managementName(management.getManagementName())
                                .dateFrom(dateFrom)
                                .dateTo(dateTo)
                                .generatedOn(LocalDate.now())
                                .totalIncoming(totalIncoming)
                                .totalOutgoing(totalOutgoing)
                                .totalNasharat(totalNasharat)
                                .total(totalIncoming + totalOutgoing + totalNasharat)
                                .rows(rows)
                                .build();
        }

        public byte[] generateArchiveReport(String username, LocalDate dateFrom, LocalDate dateTo, String direction,
                        String lang) {
                ArchiveReportDataDTO reportData = buildReportData(username, dateFrom, dateTo, direction);
                ReportLanguage language = ReportLanguage.fromCode(lang);
                NarrativeReportDTO narrative = narrativeReportGenerator.build(reportData, language);
                return excelReportGenerator.generate(reportData, narrative, language);
        }

        private ArchiveReportRowDTO toArchiveRowDto(Archive doc) {
                return ArchiveReportRowDTO.builder()
                                .category("ARCHIVE")
                                .docNo(cleanText(doc.getDocNo()))
                                .senderOrgName(doc.getSenderOrg() != null ? cleanText(doc.getSenderOrg().getName())
                                                : "")
                                .receiverOrgName(
                                                doc.getReceiverOrg() != null ? cleanText(doc.getReceiverOrg().getName())
                                                                : "")
                                .docTypeName(doc.getDocType() != null ? cleanText(doc.getDocType().getName()) : "")
                                .direction(doc.getDirection().toString())
                                .sendDate(doc.getSendDate())
                                .receiveDate(doc.getReceiveDate())
                                .departmentDate(doc.getDepartmentDate())
                                .description(cleanText(doc.getDescription()))
                                .build();
        }

        private ArchiveReportRowDTO toNasharatRowDto(Nasharat doc) {
                return ArchiveReportRowDTO.builder()
                                .category("NASHARAT")
                                .docNo(cleanText(doc.getDocNo()))
                                .senderOrgName(doc.getSenderOrg() != null ? cleanText(doc.getSenderOrg().getName())
                                                : "")
                                .receiverOrgName(
                                                doc.getReceiverOrg() != null ? cleanText(doc.getReceiverOrg().getName())
                                                                : "")
                                .docTypeName(doc.getDocType() != null ? cleanText(doc.getDocType().getName()) : "")
                                .direction(null)
                                .sendDate(doc.getSendDate())
                                .receiveDate(doc.getReceiveDate())
                                .departmentDate(doc.getDepartmentDate())
                                .description(cleanText(doc.getDescription()))
                                .build();
        }

        private LocalDate effectiveArchiveDate(Archive doc) {
                if (doc.getSendDate() != null)
                        return doc.getSendDate();
                if (doc.getDepartmentDate() != null)
                        return doc.getDepartmentDate();
                return doc.getReceiveDate();
        }

        private LocalDate effectiveNasharatDate(Nasharat doc) {
                if (doc.getSendDate() != null)
                        return doc.getSendDate();
                if (doc.getDepartmentDate() != null)
                        return doc.getDepartmentDate();
                return doc.getReceiveDate();
        }

        private boolean matchesDateRange(LocalDate date, LocalDate from, LocalDate to) {
                if (date == null)
                        return from == null && to == null;
                if (from != null && date.isBefore(from))
                        return false;
                if (to != null && date.isAfter(to))
                        return false;
                return true;
        }

        private String cleanText(String text) {
                if (text == null)
                        return "";
                return text
                                .replace("\u200C", "")
                                .replace("\u064A", "\u06CC");
        }
}