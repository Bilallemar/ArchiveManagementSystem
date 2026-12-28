package com.MCIT.ArchiveManagementSystem.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.MCIT.ArchiveManagementSystem.dtos.AdminHijriMonthlyStatsDTO;
import com.MCIT.ArchiveManagementSystem.dtos.DashboardCardDTO;
import com.MCIT.ArchiveManagementSystem.dtos.DashboardPieSegmentDTO;
import com.MCIT.ArchiveManagementSystem.dtos.DashboardSeriesDTO;
import com.MCIT.ArchiveManagementSystem.dtos.DashboardStatsDTO;
import com.MCIT.ArchiveManagementSystem.dtos.ManagementStatsDTO;
import com.MCIT.ArchiveManagementSystem.models.AppRole;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.User;
import com.MCIT.ArchiveManagementSystem.models.ArchiveManagement.Archive;
import com.MCIT.ArchiveManagementSystem.models.ArchiveManagement.Nasharat;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.HifziyaHazari;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.HifziyaWaradaSadera;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.MinotMakatib;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.Sawanih;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.ShuraAaliResolution;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakhzanWaradaSadera;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanAnnualReport;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanReceipt;
import com.MCIT.ArchiveManagementSystem.models.StorageManagement.MakzanSubmissionReport;
import com.MCIT.ArchiveManagementSystem.repositories.UserRepository;
import com.MCIT.ArchiveManagementSystem.repositories.ArchiveManagement.ArchiveRepository;
import com.MCIT.ArchiveManagementSystem.repositories.ArchiveManagement.NasharatRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.HifziyaHazariRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.HifziyaWaradaSaderaRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.MinotMakatibRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.SawanihRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.ShuraAaliResolutionRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakhzanWaradaSaderaRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanAnnualReportRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanReceiptRepository;
import com.MCIT.ArchiveManagementSystem.repositories.StorageManagementRepo.MakzanSubmissionReportRepository;
import com.MCIT.ArchiveManagementSystem.util.HijriDateConverter;

import lombok.RequiredArgsConstructor;

/**
 * PERIOD SEMANTICS — read before modifying date-bucketing logic below.
 *
 * CATEGORY A entities (real business date): Archive, Nasharat, Sawanih,
 * HifziyaWaradaSadera, MakhzanWaradaSadera, MakzanReceipt, and
 * ShuraAaliResolution (sendDate). Bucketed directly by their business date.
 *
 * CATEGORY B entities (only a bare `year` integer, no month/day):
 * HifziyaHazari, MinotMakatib, MakzanAnnualReport, MakzanSubmissionReport.
 * `year` is NOT used for month/quarter bucketing — a bare year can't tell
 * you which month a record belongs to, and using it (via an artificial
 * "Jan 1 of that year" date) would incorrectly cluster every record for a
 * year into a single bucket. Instead these are bucketed by `createdDate`
 * (from Auditable), which reflects when the management actually
 * registered the record. `year` remains a display-only label on each row.
 *
 * LOCALIZATION: the `title` / `label` fields sent to the frontend are
 * translation KEYS (e.g. "totalArchive", "incoming"), not display text.
 * The frontend translates them with t("dashboardKeys.<key>").
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final Logger logger = LoggerFactory.getLogger(DashboardService.class);

    private final MakhzanWaradaSaderaRepository makhzanWaradaSaderaRepository;
    private final MakzanReceiptRepository makzanReceiptRepository;
    private final ArchiveRepository archiveRepository;
    private final NasharatRepository nasharatRepository;
    private final SawanihRepository sawanihRepository;
    private final HifziyaHazariRepository hifziyaHazariRepository;
    private final HifziyaWaradaSaderaRepository hifziyaWaradaSaderaRepository;
    private final MinotMakatibRepository minotMakatibRepository;
    private final ShuraAaliResolutionRepository shuraAaliResolutionRepository;
    private final MakzanAnnualReportRepository makzanAnnualReportRepository;
    private final MakzanSubmissionReportRepository makzanSubmissionReportRepository;
    private final UserRepository userRepository;

    private static final String[] HIJRI_MONTH_NAMES = {
            "محرم", "صفر", "ربیع الاول", "ربیع الثانی", "جمادی الاول", "جمادی الثانی",
            "رجب", "شعبان", "رمضان", "شوال", "ذوالقعده", "ذوالحجه"
    };

    // =============================================
    // MAIN ENTRY POINT
    // =============================================
    public DashboardStatsDTO getDashboardStatsByUser(String username, LocalDate dateFrom, LocalDate dateTo) {
        User user = userRepository.findByUserName(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole().getRoleName() == AppRole.ROLE_ADMIN) {
            return buildAdminStats();
        }

        if (user.getManagement() != null) {
            Long managementId = user.getManagement().getManagementId();
            if (managementId == 1)
                return buildArchiveStats(user.getManagement(), dateFrom, dateTo);
            if (managementId == 2)
                return buildHifziyaStats(user.getManagement(), dateFrom, dateTo);
            if (managementId == 3)
                return buildMakhzanStats(user.getManagement(), dateFrom, dateTo);
        }

        return DashboardStatsDTO.builder()
                .months(new ArrayList<>())
                .cards(new ArrayList<>())
                .chartSeries(new ArrayList<>())
                .pieSegments(new ArrayList<>())
                .build();
    }

    // =============================================
    // ADMIN — 3 cards: Archive (incl. Nasharat), Hifziya (5 entities),
    // Makhzan (4 entities, now correctly including WaradaSadera).
    // Bar chart for admin comes from getAdminHijriMonthlyStats() separately.
    // =============================================
    private DashboardStatsDTO buildAdminStats() {
        List<Archive> archiveDocs = archiveRepository.findAll();
        List<Nasharat> nasharatDocs = nasharatRepository.findAll();
        List<Sawanih> sawanihDocs = sawanihRepository.findAll();
        List<HifziyaHazari> hazariDocs = hifziyaHazariRepository.findAll();
        List<HifziyaWaradaSadera> hifziyaWSDocs = hifziyaWaradaSaderaRepository.findAll();
        List<MinotMakatib> minotDocs = minotMakatibRepository.findAll();
        List<ShuraAaliResolution> shuraDocs = shuraAaliResolutionRepository.findAll();
        List<MakzanReceipt> receiptDocs = makzanReceiptRepository.findAll();
        List<MakhzanWaradaSadera> makhzanWSDocs = makhzanWaradaSaderaRepository.findAll();
        List<MakzanAnnualReport> annualDocs = makzanAnnualReportRepository.findAll();
        List<MakzanSubmissionReport> submissionDocs = makzanSubmissionReportRepository.findAll();

        Map<String, Integer> archiveMonthMap = new TreeMap<>();
        addArchiveDatesToMap(archiveDocs, archiveMonthMap);
        addNasharatDatesToMap(nasharatDocs, archiveMonthMap);

        Map<String, Integer> hifziyaMonthMap = new TreeMap<>();
        addSawanihDatesToMap(sawanihDocs, hifziyaMonthMap);
        addHifziyaWaradaSaderaDatesToMap(hifziyaWSDocs, hifziyaMonthMap);
        addCreatedDateBasedDatesToMap(hazariDocs, hifziyaMonthMap, HifziyaHazari::getCreatedDate);
        addCreatedDateBasedDatesToMap(minotDocs, hifziyaMonthMap, MinotMakatib::getCreatedDate);
        addShuraAaliDatesToMap(shuraDocs, hifziyaMonthMap);

        Map<String, Integer> makhzanMonthMap = new TreeMap<>();
        addMakzanReceiptDatesToMap(receiptDocs, makhzanMonthMap);
        addMakhzanWaradaSaderaDatesToMap(makhzanWSDocs, makhzanMonthMap);
        addCreatedDateBasedDatesToMap(annualDocs, makhzanMonthMap, MakzanAnnualReport::getCreatedDate);
        addCreatedDateBasedDatesToMap(submissionDocs, makhzanMonthMap, MakzanSubmissionReport::getCreatedDate);

        long totalArchive = archiveDocs.size() + nasharatDocs.size();
        long totalHifziya = sawanihDocs.size() + hazariDocs.size() + hifziyaWSDocs.size()
                + minotDocs.size() + shuraDocs.size();
        long totalMakhzan = receiptDocs.size() + makhzanWSDocs.size() + annualDocs.size() + submissionDocs.size();

        List<DashboardCardDTO> cards = new ArrayList<>();
        cards.add(DashboardCardDTO.builder()
                .title("totalArchive").value(totalArchive)
                .weeklyValue(currentMonthCount(archiveMonthMap)).showYear(false)
                .color("#8B5CF6").sparkline(lastN(archiveMonthMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("totalHifziya").value(totalHifziya)
                .weeklyValue(currentMonthCount(hifziyaMonthMap)).showYear(false)
                .color("#FFAB00").sparkline(lastN(hifziyaMonthMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("totalMakhzan").value(totalMakhzan)
                .weeklyValue(currentMonthCount(makhzanMonthMap)).showYear(false)
                .color("#FF5630").sparkline(lastN(makhzanMonthMap, 7)).build());

        List<DashboardPieSegmentDTO> pie = new ArrayList<>();
        pie.add(DashboardPieSegmentDTO.builder().label("archive").color("#8B5CF6").value(totalArchive).build());
        pie.add(DashboardPieSegmentDTO.builder().label("hifziya").color("#FFAB00").value(totalHifziya).build());
        pie.add(DashboardPieSegmentDTO.builder().label("makhzan").color("#FF5630").value(totalMakhzan).build());

        logger.info("Admin - Archive:{}, Hifziya:{}, Makhzan:{}", totalArchive, totalHifziya, totalMakhzan);

        return DashboardStatsDTO.builder()
                .months(new ArrayList<>())
                .cards(cards)
                .chartSeries(new ArrayList<>())
                .pieSegments(pie)
                .build();
    }

    // =============================================
    // ARCHIVE MANAGER — 3 cards/series/segments: Incoming, Outgoing, Nasharat
    // =============================================
    private DashboardStatsDTO buildArchiveStats(Management management, LocalDate dateFrom, LocalDate dateTo) {
        List<Archive> allDocs = archiveRepository.findByManagement(management);
        List<Nasharat> nasharatDocs = nasharatRepository.findByManagement(management);

        List<Archive> incomingDocs = allDocs.stream()
                .filter(d -> d.getDirection() != null && d.getDirection().toString().toUpperCase().contains("INCOMING"))
                .collect(Collectors.toList());
        List<Archive> outgoingDocs = allDocs.stream()
                .filter(d -> d.getDirection() != null && d.getDirection().toString().toUpperCase().contains("OUTGOING"))
                .collect(Collectors.toList());

        Map<String, Integer> incomingMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> outgoingMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> nasharatMap = initMonthBuckets(dateFrom, dateTo);
        addArchiveDatesToMap(incomingDocs, incomingMap);
        addArchiveDatesToMap(outgoingDocs, outgoingMap);
        addNasharatDatesToMap(nasharatDocs, nasharatMap);

        List<String> months = new ArrayList<>(incomingMap.keySet());

        List<Integer> incomingData = months.stream().map(m -> incomingMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> outgoingData = months.stream().map(m -> outgoingMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> nasharatData = months.stream().map(m -> nasharatMap.getOrDefault(m, 0))
                .collect(Collectors.toList());

        List<DashboardSeriesDTO> series = new ArrayList<>();
        series.add(DashboardSeriesDTO.builder().label("incoming").color("#00B8D9").data(incomingData).build());
        series.add(DashboardSeriesDTO.builder().label("outgoing").color("#FF5630").data(outgoingData).build());
        series.add(DashboardSeriesDTO.builder().label("nasharat").color("#00A76F").data(nasharatData).build());

        List<DashboardCardDTO> cards = new ArrayList<>();
        cards.add(DashboardCardDTO.builder()
                .title("totalIncoming").value(incomingDocs.size())
                .weeklyValue(currentMonthCount(incomingMap)).showYear(false)
                .color("#00B8D9").sparkline(lastN(incomingMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("totalOutgoing").value(outgoingDocs.size())
                .weeklyValue(currentMonthCount(outgoingMap)).showYear(false)
                .color("#FF5630").sparkline(lastN(outgoingMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("totalNasharat").value(nasharatDocs.size())
                .weeklyValue(currentMonthCount(nasharatMap)).showYear(false)
                .color("#00A76F").sparkline(lastN(nasharatMap, 7)).build());

        List<DashboardPieSegmentDTO> pie = new ArrayList<>();
        pie.add(DashboardPieSegmentDTO.builder().label("incoming").color("#00B8D9").value(incomingDocs.size()).build());
        pie.add(DashboardPieSegmentDTO.builder().label("outgoing").color("#FF5630").value(outgoingDocs.size()).build());
        pie.add(DashboardPieSegmentDTO.builder().label("nasharat").color("#00A76F").value(nasharatDocs.size()).build());

        logger.info("Archive - Incoming:{}, Outgoing:{}, Nasharat:{}", incomingDocs.size(), outgoingDocs.size(),
                nasharatDocs.size());

        return DashboardStatsDTO.builder()
                .months(months)
                .cards(cards)
                .chartSeries(series)
                .pieSegments(pie)
                .build();
    }

    // =============================================
    // HIFZIYA MANAGER — 5 cards/series/segments:
    // Sawanih, Hazari(combined, no more hazari/indraj split), WaradaSadera,
    // MinotMakatib, ShuraAaliResolution
    // =============================================
    private DashboardStatsDTO buildHifziyaStats(Management management, LocalDate dateFrom, LocalDate dateTo) {
        List<Sawanih> sawanihDocs = sawanihRepository.findByManagement(management);
        List<HifziyaHazari> hazariDocs = hifziyaHazariRepository.findByManagement(management);
        List<HifziyaWaradaSadera> waradaSaderaDocs = hifziyaWaradaSaderaRepository.findByManagement(management);
        List<MinotMakatib> minotDocs = minotMakatibRepository.findByManagement(management);
        List<ShuraAaliResolution> shuraDocs = shuraAaliResolutionRepository.findByManagement(management);

        Map<String, Integer> sawanihMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> hazariMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> waradaSaderaMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> minotMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> shuraMap = initMonthBuckets(dateFrom, dateTo);

        addSawanihDatesToMap(sawanihDocs, sawanihMap);
        addCreatedDateBasedDatesToMap(hazariDocs, hazariMap, HifziyaHazari::getCreatedDate);
        addHifziyaWaradaSaderaDatesToMap(waradaSaderaDocs, waradaSaderaMap);
        addCreatedDateBasedDatesToMap(minotDocs, minotMap, MinotMakatib::getCreatedDate);
        addShuraAaliDatesToMap(shuraDocs, shuraMap);

        List<String> months = new ArrayList<>(sawanihMap.keySet());

        List<Integer> sawanihData = months.stream().map(m -> sawanihMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> hazariData = months.stream().map(m -> hazariMap.getOrDefault(m, 0)).collect(Collectors.toList());
        List<Integer> waradaSaderaData = months.stream().map(m -> waradaSaderaMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> minotData = months.stream().map(m -> minotMap.getOrDefault(m, 0)).collect(Collectors.toList());
        List<Integer> shuraData = months.stream().map(m -> shuraMap.getOrDefault(m, 0)).collect(Collectors.toList());

        List<DashboardSeriesDTO> series = new ArrayList<>();
        series.add(DashboardSeriesDTO.builder().label("sawanih").color("#8B5CF6").data(sawanihData).build());
        series.add(DashboardSeriesDTO.builder().label("hazari").color("#FFAB00").data(hazariData).build());
        series.add(DashboardSeriesDTO.builder().label("waradaSadera").color("#00B8D9").data(waradaSaderaData).build());
        series.add(DashboardSeriesDTO.builder().label("minotMakatib").color("#7635DC").data(minotData).build());
        series.add(DashboardSeriesDTO.builder().label("shuraAali").color("#FF5630").data(shuraData).build());

        List<DashboardCardDTO> cards = new ArrayList<>();
        cards.add(DashboardCardDTO.builder()
                .title("sawanih").value(sawanihDocs.size())
                .weeklyValue(currentMonthCount(sawanihMap)).showYear(false)
                .color("#8B5CF6").sparkline(lastN(sawanihMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("hazari").value(hazariDocs.size())
                .weeklyValue(currentMonthCount(hazariMap)).showYear(false)
                .color("#FFAB00").sparkline(lastN(hazariMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("waradaSadera").value(waradaSaderaDocs.size())
                .weeklyValue(currentMonthCount(waradaSaderaMap)).showYear(false)
                .color("#00B8D9").sparkline(lastN(waradaSaderaMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("minotMakatib").value(minotDocs.size())
                .weeklyValue(currentMonthCount(minotMap)).showYear(false)
                .color("#7635DC").sparkline(lastN(minotMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("shuraAali").value(shuraDocs.size())
                .weeklyValue(currentMonthCount(shuraMap)).showYear(false)
                .color("#FF5630").sparkline(lastN(shuraMap, 7)).build());

        List<DashboardPieSegmentDTO> pie = new ArrayList<>();
        pie.add(DashboardPieSegmentDTO.builder().label("sawanih").color("#8B5CF6").value(sawanihDocs.size()).build());
        pie.add(DashboardPieSegmentDTO.builder().label("hazari").color("#FFAB00").value(hazariDocs.size()).build());
        pie.add(DashboardPieSegmentDTO.builder().label("waradaSadera").color("#00B8D9").value(waradaSaderaDocs.size())
                .build());
        pie.add(DashboardPieSegmentDTO.builder().label("minotMakatib").color("#7635DC").value(minotDocs.size())
                .build());
        pie.add(DashboardPieSegmentDTO.builder().label("shuraAali").color("#FF5630").value(shuraDocs.size())
                .build());

        logger.info("Hifziya - Sawanih:{}, Hazari:{}, WaradaSadera:{}, MinotMakatib:{}, ShuraAali:{}",
                sawanihDocs.size(), hazariDocs.size(), waradaSaderaDocs.size(), minotDocs.size(), shuraDocs.size());

        return DashboardStatsDTO.builder()
                .months(months)
                .cards(cards)
                .chartSeries(series)
                .pieSegments(pie)
                .build();
    }

    // =============================================
    // MAKHZAN MANAGER — 4 cards/series/segments:
    // Receipt, WaradaSadera, AnnualReport, SubmissionReport
    // =============================================
    private DashboardStatsDTO buildMakhzanStats(Management management, LocalDate dateFrom, LocalDate dateTo) {
        List<MakzanReceipt> receiptDocs = makzanReceiptRepository.findByManagement(management);
        List<MakhzanWaradaSadera> waradaSaderaDocs = makhzanWaradaSaderaRepository.findByManagement(management);
        List<MakzanAnnualReport> annualDocs = makzanAnnualReportRepository.findByManagement(management);
        List<MakzanSubmissionReport> submissionDocs = makzanSubmissionReportRepository.findByManagement(management);

        Map<String, Integer> receiptMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> waradaSaderaMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> annualMap = initMonthBuckets(dateFrom, dateTo);
        Map<String, Integer> submissionMap = initMonthBuckets(dateFrom, dateTo);

        addMakzanReceiptDatesToMap(receiptDocs, receiptMap);
        addMakhzanWaradaSaderaDatesToMap(waradaSaderaDocs, waradaSaderaMap);
        addCreatedDateBasedDatesToMap(annualDocs, annualMap, MakzanAnnualReport::getCreatedDate);
        addCreatedDateBasedDatesToMap(submissionDocs, submissionMap, MakzanSubmissionReport::getCreatedDate);

        List<String> months = new ArrayList<>(receiptMap.keySet());

        List<Integer> receiptData = months.stream().map(m -> receiptMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> waradaSaderaData = months.stream().map(m -> waradaSaderaMap.getOrDefault(m, 0))
                .collect(Collectors.toList());
        List<Integer> annualData = months.stream().map(m -> annualMap.getOrDefault(m, 0)).collect(Collectors.toList());
        List<Integer> submissionData = months.stream().map(m -> submissionMap.getOrDefault(m, 0))
                .collect(Collectors.toList());

        List<DashboardSeriesDTO> series = new ArrayList<>();
        series.add(DashboardSeriesDTO.builder().label("receipts").color("#FF5630").data(receiptData).build());
        series.add(DashboardSeriesDTO.builder().label("waradaSadera").color("#00B8D9").data(waradaSaderaData).build());
        series.add(DashboardSeriesDTO.builder().label("annualReports").color("#1890FF").data(annualData).build());
        series.add(DashboardSeriesDTO.builder().label("submissionReports").color("#7635DC").data(submissionData)
                .build());

        List<DashboardCardDTO> cards = new ArrayList<>();
        cards.add(DashboardCardDTO.builder()
                .title("receipts").value(receiptDocs.size())
                .weeklyValue(currentMonthCount(receiptMap)).showYear(false)
                .color("#FF5630").sparkline(lastN(receiptMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("waradaSadera").value(waradaSaderaDocs.size())
                .weeklyValue(currentMonthCount(waradaSaderaMap)).showYear(false)
                .color("#00B8D9").sparkline(lastN(waradaSaderaMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("annualReports").value(annualDocs.size())
                .weeklyValue(currentMonthCount(annualMap)).showYear(false)
                .color("#1890FF").sparkline(lastN(annualMap, 7)).build());
        cards.add(DashboardCardDTO.builder()
                .title("submissionReports").value(submissionDocs.size())
                .weeklyValue(currentMonthCount(submissionMap)).showYear(false)
                .color("#7635DC").sparkline(lastN(submissionMap, 7)).build());

        List<DashboardPieSegmentDTO> pie = new ArrayList<>();
        pie.add(DashboardPieSegmentDTO.builder().label("receipts").color("#FF5630").value(receiptDocs.size()).build());
        pie.add(DashboardPieSegmentDTO.builder().label("waradaSadera").color("#00B8D9").value(waradaSaderaDocs.size())
                .build());
        pie.add(DashboardPieSegmentDTO.builder().label("annualReports").color("#1890FF").value(annualDocs.size())
                .build());
        pie.add(DashboardPieSegmentDTO.builder().label("submissionReports").color("#7635DC")
                .value(submissionDocs.size()).build());

        logger.info("Makhzan - Receipt:{}, WaradaSadera:{}, Annual:{}, Submission:{}",
                receiptDocs.size(), waradaSaderaDocs.size(), annualDocs.size(), submissionDocs.size());

        return DashboardStatsDTO.builder()
                .months(months)
                .cards(cards)
                .chartSeries(series)
                .pieSegments(pie)
                .build();
    }

    // =============================================
    // HELPERS: Add entity dates to YYYY-MM map
    // =============================================
    private void addArchiveDatesToMap(List<Archive> docs, Map<String, Integer> map) {
        for (Archive doc : docs) {
            LocalDate date = doc.getSendDate() != null ? doc.getSendDate() : doc.getDepartmentDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    private void addNasharatDatesToMap(List<Nasharat> docs, Map<String, Integer> map) {
        for (Nasharat doc : docs) {
            LocalDate date = doc.getSendDate() != null ? doc.getSendDate() : doc.getDepartmentDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    private void addSawanihDatesToMap(List<Sawanih> docs, Map<String, Integer> map) {
        for (Sawanih doc : docs) {
            LocalDate date = doc.getIncommingDate() != null ? doc.getIncommingDate() : doc.getOutgoingDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    private void addHifziyaWaradaSaderaDatesToMap(List<HifziyaWaradaSadera> docs, Map<String, Integer> map) {
        for (HifziyaWaradaSadera doc : docs) {
            LocalDate date = doc.getIncommingDate() != null ? doc.getIncommingDate() : doc.getOutgoingDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    private void addMakzanReceiptDatesToMap(List<MakzanReceipt> docs, Map<String, Integer> map) {
        for (MakzanReceipt doc : docs) {
            LocalDate date = doc.getLetterDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    private void addMakhzanWaradaSaderaDatesToMap(List<MakhzanWaradaSadera> docs, Map<String, Integer> map) {
        for (MakhzanWaradaSadera doc : docs) {
            LocalDate date = doc.getIncommingDate() != null ? doc.getIncommingDate() : doc.getOutgoingDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    /**
     * ShuraAaliResolution has a real sendDate — use it directly, like every
     * other Category A entity. Records with no sendDate are skipped rather
     * than approximated from approvalYear, which is a manually-entered
     * label, not a reliable period-bucketing field.
     */
    private void addShuraAaliDatesToMap(List<ShuraAaliResolution> docs, Map<String, Integer> map) {
        for (ShuraAaliResolution doc : docs) {
            LocalDate date = doc.getSendDate();
            if (date != null)
                addToMap(date, map);
        }
    }

    /**
     * For Category B (year-only) entities: buckets by createdDate instead
     * of the bare `year` field, since `year` alone can't identify a
     * specific month/quarter. createdDate reflects when the management
     * actually registered the record.
     */
    private <T> void addCreatedDateBasedDatesToMap(List<T> docs, Map<String, Integer> map,
            java.util.function.Function<T, LocalDateTime> createdDateExtractor) {
        for (T doc : docs) {
            LocalDateTime createdDate = createdDateExtractor.apply(doc);
            if (createdDate != null) {
                addToMap(createdDate.toLocalDate(), map);
            }
        }
    }

    private void addToMap(LocalDate date, Map<String, Integer> map) {
        String key = date.getYear() + "-" + String.format("%02d", date.getMonthValue());
        if (!map.containsKey(key))
            return;
        map.merge(key, 1, Integer::sum);
    }

    private Map<String, Integer> initMonthBuckets(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom == null || dateTo == null) {
            return initCurrentYearMonths();
        }
        Map<String, Integer> map = new TreeMap<>();
        LocalDate cursor = dateFrom.withDayOfMonth(1);
        LocalDate end = dateTo.withDayOfMonth(1);
        while (!cursor.isAfter(end)) {
            map.put(cursor.getYear() + "-" + String.format("%02d", cursor.getMonthValue()), 0);
            cursor = cursor.plusMonths(1);
        }
        return map;
    }

    private Map<String, Integer> initCurrentYearMonths() {
        Map<String, Integer> map = new TreeMap<>();
        int year = LocalDate.now().getYear();
        for (int m = 1; m <= 12; m++) {
            map.put(year + "-" + String.format("%02d", m), 0);
        }
        return map;
    }

    private long currentMonthCount(Map<String, Integer> monthCounts) {
        String currentMonth = LocalDate.now().getYear() + "-" + String.format("%02d", LocalDate.now().getMonthValue());
        return monthCounts.getOrDefault(currentMonth, 0);
    }

    private List<Integer> lastN(Map<String, Integer> monthMap, int n) {
        List<Integer> values = new ArrayList<>(monthMap.values());
        if (values.size() <= n)
            return values;
        return values.subList(values.size() - n, values.size());
    }

    // =============================================
    // MANAGEMENT STATS (unchanged endpoint, kept intact)
    // =============================================
    public ManagementStatsDTO getManagementStats() {
        long archivesCount = archiveRepository.count() + nasharatRepository.count();
        long sawanihCount = sawanihRepository.count();
        long hifziyaHazariCount = hifziyaHazariRepository.count();
        long hifziyaWaradaSaderaCount = hifziyaWaradaSaderaRepository.count();
        long makzanReceiptsCount = makzanReceiptRepository.count();
        long makzanAnnualCount = makzanAnnualReportRepository.count();
        long makzanSubmissionCount = makzanSubmissionReportRepository.count();
        long totalDocuments = archivesCount + sawanihCount + hifziyaHazariCount
                + hifziyaWaradaSaderaCount + makzanReceiptsCount
                + makzanAnnualCount + makzanSubmissionCount
                + minotMakatibRepository.count() + shuraAaliResolutionRepository.count()
                + makhzanWaradaSaderaRepository.count();

        return ManagementStatsDTO.builder()
                .managementName("All Managements")
                .archives(archivesCount).sawanih(sawanihCount)
                .hifziyaHazari(hifziyaHazariCount)
                .hifziyaWaradaSadera(hifziyaWaradaSaderaCount)
                .makzanReceipts(makzanReceiptsCount)
                .makzanAnnualReports(makzanAnnualCount)
                .makzanSubmissionReports(makzanSubmissionCount)
                .totalDocuments(totalDocuments)
                .build();
    }

    public List<ManagementStatsDTO> getAllManagementStats(List<Management> allManagements) {
        return allManagements.stream().map(management -> {
            long a = archiveRepository.countByManagement(management) + nasharatRepository.countByManagement(management);
            long s = sawanihRepository.countByManagement(management);
            long hh = hifziyaHazariRepository.countByManagement(management);
            long hw = hifziyaWaradaSaderaRepository.countByManagement(management);
            long mr = makzanReceiptRepository.countByManagement(management);
            long ma = makzanAnnualReportRepository.countByManagement(management);
            long ms = makzanSubmissionReportRepository.countByManagement(management);
            long total = a + s + hh + hw + mr + ma + ms
                    + minotMakatibRepository.countByManagement(management)
                    + shuraAaliResolutionRepository.countByManagement(management)
                    + makhzanWaradaSaderaRepository.countByManagement(management);
            return ManagementStatsDTO.builder()
                    .managementName(management.getManagementName())
                    .archives(a).sawanih(s).hifziyaHazari(hh)
                    .hifziyaWaradaSadera(hw).makzanReceipts(mr)
                    .makzanAnnualReports(ma).makzanSubmissionReports(ms)
                    .totalDocuments(total).build();
        }).collect(Collectors.toList());
    }

    // =============================================
    // ADMIN — HIJRI MONTHLY CHART (unchanged endpoint)
    // =============================================
    public AdminHijriMonthlyStatsDTO getAdminHijriMonthlyStats(LocalDate dateFrom, LocalDate dateTo) {
        boolean rangeFilter = dateFrom != null && dateTo != null;
        int currentHijriYear = HijriDateConverter.toHijri(LocalDate.now())[0];
        int[] archiveCounts = new int[12];
        int[] hifziyaCounts = new int[12];
        int[] makhzanCounts = new int[12];

        for (Archive a : archiveRepository.findAll()) {
            LocalDate d = a.getSendDate() != null ? a.getSendDate() : a.getDepartmentDate();
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, archiveCounts);
        }
        for (Nasharat n : nasharatRepository.findAll()) {
            LocalDate d = n.getSendDate() != null ? n.getSendDate() : n.getDepartmentDate();
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, archiveCounts);
        }

        for (Sawanih s : sawanihRepository.findAll()) {
            LocalDate d = s.getIncommingDate() != null ? s.getIncommingDate() : s.getOutgoingDate();
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, hifziyaCounts);
        }
        for (HifziyaWaradaSadera w : hifziyaWaradaSaderaRepository.findAll()) {
            LocalDate d = w.getIncommingDate() != null ? w.getIncommingDate() : w.getOutgoingDate();
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, hifziyaCounts);
        }
        for (HifziyaHazari h : hifziyaHazariRepository.findAll()) {
            LocalDate d = h.getCreatedDate() != null ? h.getCreatedDate().toLocalDate() : null;
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, hifziyaCounts);
        }
        for (MinotMakatib m : minotMakatibRepository.findAll()) {
            LocalDate d = m.getCreatedDate() != null ? m.getCreatedDate().toLocalDate() : null;
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, hifziyaCounts);
        }
        for (ShuraAaliResolution sh : shuraAaliResolutionRepository.findAll()) {
            addToHijriBucket(sh.getSendDate(), rangeFilter, dateFrom, dateTo, currentHijriYear, hifziyaCounts);
        }

        for (MakzanReceipt r : makzanReceiptRepository.findAll()) {
            addToHijriBucket(r.getLetterDate(), rangeFilter, dateFrom, dateTo, currentHijriYear, makhzanCounts);
        }
        for (MakhzanWaradaSadera w : makhzanWaradaSaderaRepository.findAll()) {
            LocalDate d = w.getIncommingDate() != null ? w.getIncommingDate() : w.getOutgoingDate();
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, makhzanCounts);
        }
        for (MakzanAnnualReport ar : makzanAnnualReportRepository.findAll()) {
            LocalDate d = ar.getCreatedDate() != null ? ar.getCreatedDate().toLocalDate() : null;
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, makhzanCounts);
        }
        for (MakzanSubmissionReport sr : makzanSubmissionReportRepository.findAll()) {
            LocalDate d = sr.getCreatedDate() != null ? sr.getCreatedDate().toLocalDate() : null;
            addToHijriBucket(d, rangeFilter, dateFrom, dateTo, currentHijriYear, makhzanCounts);
        }

        return AdminHijriMonthlyStatsDTO.builder()
                .hijriYear(currentHijriYear)
                .months(Arrays.asList(HIJRI_MONTH_NAMES))
                .archiveData(toIntegerList(archiveCounts))
                .hifziyaData(toIntegerList(hifziyaCounts))
                .makhzanData(toIntegerList(makhzanCounts))
                .build();
    }

    private void addToHijriBucket(LocalDate date, boolean rangeFilter, LocalDate from, LocalDate to,
            int currentHijriYear, int[] bucket) {
        if (date == null)
            return;
        if (rangeFilter) {
            if (date.isBefore(from) || date.isAfter(to))
                return;
            int hMonth = HijriDateConverter.toHijri(date)[1];
            bucket[hMonth - 1]++;
        } else {
            int[] h = HijriDateConverter.toHijri(date);
            int hYear = h[0];
            int hMonth = h[1];
            if (hYear == currentHijriYear)
                bucket[hMonth - 1]++;
        }
    }

    private List<Integer> toIntegerList(int[] arr) {
        List<Integer> list = new ArrayList<>();
        for (int v : arr)
            list.add(v);
        return list;
    }
}