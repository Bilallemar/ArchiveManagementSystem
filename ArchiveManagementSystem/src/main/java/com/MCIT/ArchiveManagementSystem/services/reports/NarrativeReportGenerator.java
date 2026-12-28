package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.MCIT.ArchiveManagementSystem.dtos.reports.ArchiveReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.ArchiveReportRowDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeSectionDTO;
import com.MCIT.ArchiveManagementSystem.util.HijriDateConverter;

@Component
public class NarrativeReportGenerator {

  private static final int TOP_N_DEPARTMENTS = 5;

  // Arabic-Indic digits (used for Pashto narrative, matching existing output)
  private static final String[] ARABIC_INDIC_DIGITS = { "٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩" };
  // Extended (Persian) Arabic-Indic digits, conventional for Dari/Farsi
  private static final String[] PERSIAN_DIGITS = { "۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹" };

  public NarrativeReportDTO build(ArchiveReportDataDTO data, ReportLanguage language) {
    Labels l = labelsFor(language);
    String periodLabel = formatPeriod(data.getDateFrom(), data.getDateTo(), l, language);
    List<ArchiveReportRowDTO> rows = data.getRows() != null ? data.getRows() : List.of();

    List<ArchiveReportRowDTO> incoming = rows.stream()
        .filter(r -> isCategory(r, "ARCHIVE") && isDirection(r, "INCOMING"))
        .collect(Collectors.toList());
    List<ArchiveReportRowDTO> outgoing = rows.stream()
        .filter(r -> isCategory(r, "ARCHIVE") && isDirection(r, "OUTGOING"))
        .collect(Collectors.toList());
    List<ArchiveReportRowDTO> nasharat = rows.stream()
        .filter(r -> isCategory(r, "NASHARAT"))
        .collect(Collectors.toList());

    List<NarrativeSectionDTO> sections = new ArrayList<>();
    sections.add(buildIncomingSection(incoming, l, language));
    sections.add(buildOutgoingSection(outgoing, l, language));
    sections.add(buildNasharatSection(nasharat, l, language));

    String introduction = String.format(l.introductionTemplate,
        toDigits(data.getTotal(), language), periodLabel);

    String conclusion = String.format(l.conclusionTemplate,
        periodLabel, toDigits(data.getTotal(), language));

    return NarrativeReportDTO.builder()
        .title(l.title)
        .periodLabel(periodLabel)
        .introduction(introduction)
        .sections(sections)
        .conclusion(conclusion)
        .build();
  }

  // ---------- Sections ----------

  private NarrativeSectionDTO buildIncomingSection(List<ArchiveReportRowDTO> incoming, Labels l,
      ReportLanguage language) {
    if (incoming.isEmpty()) {
      return NarrativeSectionDTO.builder()
          .heading(l.incomingHeading)
          .body(l.incomingEmpty)
          .build();
    }

    Map<String, Long> byReceiver = groupAndCount(incoming, ArchiveReportRowDTO::getReceiverOrgName, l.unknownOrg);
    String intro = String.format(l.incomingIntroTemplate, toDigits(incoming.size(), language));
    String list = buildNumberedList(byReceiver, l, language);

    return NarrativeSectionDTO.builder()
        .heading(l.incomingHeading)
        .body(intro + "\n" + list)
        .build();
  }

  private NarrativeSectionDTO buildOutgoingSection(List<ArchiveReportRowDTO> outgoing, Labels l,
      ReportLanguage language) {
    if (outgoing.isEmpty()) {
      return NarrativeSectionDTO.builder()
          .heading(l.outgoingHeading)
          .body(l.outgoingEmpty)
          .build();
    }

    Map<String, Long> byReceiver = groupAndCount(outgoing, ArchiveReportRowDTO::getReceiverOrgName, l.unknownOrg);
    String intro = String.format(l.outgoingIntroTemplate, toDigits(outgoing.size(), language));
    String list = buildNumberedList(byReceiver, l, language);

    return NarrativeSectionDTO.builder()
        .heading(l.outgoingHeading)
        .body(intro + "\n" + list)
        .build();
  }

  private NarrativeSectionDTO buildNasharatSection(List<ArchiveReportRowDTO> nasharat, Labels l,
      ReportLanguage language) {
    if (nasharat.isEmpty()) {
      return NarrativeSectionDTO.builder()
          .heading(l.nasharatHeading)
          .body(l.nasharatEmpty)
          .build();
    }

    Map<String, Long> byReceiver = groupAndCount(nasharat, ArchiveReportRowDTO::getReceiverOrgName, l.unknownOrg);
    String intro = String.format(l.nasharatIntroTemplate, toDigits(nasharat.size(), language));
    String list = buildNumberedList(byReceiver, l, language);

    return NarrativeSectionDTO.builder()
        .heading(l.nasharatHeading)
        .body(intro + "\n" + list)
        .build();
  }

  // ---------- Helpers ----------

  private boolean isCategory(ArchiveReportRowDTO row, String category) {
    return row.getCategory() != null && row.getCategory().equalsIgnoreCase(category);
  }

  private boolean isDirection(ArchiveReportRowDTO row, String direction) {
    return row.getDirection() != null && row.getDirection().toUpperCase().contains(direction);
  }

  private Map<String, Long> groupAndCount(List<ArchiveReportRowDTO> rows,
      java.util.function.Function<ArchiveReportRowDTO, String> classifier, String unknownLabel) {
    return rows.stream()
        .map(classifier)
        .map(name -> (name == null || name.isBlank()) ? unknownLabel : name)
        .collect(Collectors.groupingBy(n -> n, LinkedHashMap::new, Collectors.counting()));
  }

  private String buildNumberedList(Map<String, Long> counts, Labels l, ReportLanguage language) {
    List<Map.Entry<String, Long>> sorted = counts.entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
        .collect(Collectors.toList());

    List<Map.Entry<String, Long>> top = sorted.stream()
        .limit(TOP_N_DEPARTMENTS)
        .collect(Collectors.toList());

    long othersCount = sorted.stream().skip(TOP_N_DEPARTMENTS).mapToLong(Map.Entry::getValue).sum();

    StringBuilder sb = new StringBuilder();
    int i = 1;
    for (Map.Entry<String, Long> entry : top) {
      sb.append(toDigits(i, language)).append("- ")
          .append(String.format(l.listItemTemplate, toDigits(entry.getValue(), language), entry.getKey()))
          .append("\n");
      i++;
    }
    if (othersCount > 0) {
      sb.append(toDigits(i, language)).append("- ")
          .append(String.format(l.listOthersTemplate, toDigits(othersCount, language)));
    }
    return sb.toString().stripTrailing();
  }

  private String toDigits(long n, ReportLanguage language) {
    String[] digitSet = language == ReportLanguage.FA ? PERSIAN_DIGITS : ARABIC_INDIC_DIGITS;
    String s = String.valueOf(n);
    StringBuilder sb = new StringBuilder();
    for (char c : s.toCharArray()) {
      sb.append(Character.isDigit(c) ? digitSet[c - '0'] : String.valueOf(c));
    }
    return sb.toString();
  }

  private String toDigits(String s, ReportLanguage language) {
    String[] digitSet = language == ReportLanguage.FA ? PERSIAN_DIGITS : ARABIC_INDIC_DIGITS;
    StringBuilder sb = new StringBuilder();
    for (char c : s.toCharArray()) {
      sb.append(Character.isDigit(c) ? digitSet[c - '0'] : String.valueOf(c));
    }
    return sb.toString();
  }

  /**
   * Produces a period phrase (Pashto or Dari) based on whatever range was
   * selected, using the Hijri (Islamic lunar) calendar in both languages.
   */
  private String formatPeriod(LocalDate from, LocalDate to, Labels l, ReportLanguage language) {
    if (from == null && to == null) {
      return l.periodAllRecords;
    }
    if (from == null) {
      return String.format(l.periodUntilTemplate, toDigits(dateNum(to), language));
    }
    if (to == null) {
      return String.format(l.periodSinceTemplate, toDigits(dateNum(from), language));
    }
    if (from.equals(to)) {
      return String.format(l.periodSingleTemplate, toDigits(dateNum(from), language));
    }
    return String.format(l.periodRangeTemplate, toDigits(dateNum(from), language), toDigits(dateNum(to), language));
  }

  /**
   * Converts a Gregorian LocalDate to a Hijri "year/month/day" string,
   * e.g. LocalDate 2026-07-01 -> "1448/1/1". Digits are later converted to
   * language-appropriate numerals by toDigits(String, ReportLanguage).
   */
  private String dateNum(LocalDate date) {
    return HijriDateConverter.format(date); // e.g. "1448/1/1"
  }

  // ---------- Language label bundles ----------

  private Labels labelsFor(ReportLanguage language) {
    return language == ReportLanguage.FA ? Labels.DARI : Labels.PASHTO;
  }

  /**
   * Holds every translatable string/template used by the narrative. Two
   * static instances (PASHTO, DARI) are populated below; add more languages
   * here later if needed.
   */
  private static final class Labels {

    String title;
    String incomingHeading;
    String outgoingHeading;
    String nasharatHeading;
    String incomingEmpty;
    String outgoingEmpty;
    String nasharatEmpty;
    String incomingIntroTemplate;
    String outgoingIntroTemplate;
    String nasharatIntroTemplate;
    String listItemTemplate; // %s (count), %s (org name)
    String listOthersTemplate; // %s (count)
    String unknownOrg;
    String introductionTemplate; // %s (total), %s (period)
    String conclusionTemplate; // %s (period), %s (total)
    String periodAllRecords;
    String periodUntilTemplate; // %s (date)
    String periodSinceTemplate; // %s (date)
    String periodSingleTemplate; // %s (date)
    String periodRangeTemplate; // %s (from), %s (to)

    static final Labels PASHTO = new Labels();
    static final Labels DARI = new Labels();

    static {
      PASHTO.title = "د آرشیف مدیریت راپور";
      PASHTO.incomingHeading = "الف: د واردو په برخه کي:";
      PASHTO.outgoingHeading = "ب: د صادرو په برخه کي:";
      PASHTO.nasharatHeading = "ج: د نشراتو په برخه کي:";
      PASHTO.incomingEmpty = "د ټاکل شوي مهال په جریان کي هېڅ واردیز سند ثبت شوی نه دی.";
      PASHTO.outgoingEmpty = "د ټاکل شوي مهال په جریان کي هېڅ صادریز سند ثبت شوی نه دی.";
      PASHTO.nasharatEmpty = "د ټاکل شوي مهال په جریان کي هېڅ نشریه ثبت شوې نه ده.";
      PASHTO.incomingIntroTemplate = "په تعداد (%s) قطعي مکتوبونه او پارسلونه دې مدیریت ته وارد شوي دي "
          + "چې ورسته له لازمو کړنېو نه مربوطه شعبو ته لاندې ډول لیږل شوي دي:";
      PASHTO.outgoingIntroTemplate = "په تعداد (%s) قطعي مکتوبونه او پارسلونه د آرشیف د مدیریت له طریقه اړوندو ادارو ته "
          + "صادر شوي دي چې ترکیب یې لاندې ډول دی:";
      PASHTO.nasharatIntroTemplate = "په تعداد (%s) قطعي نشرات د آرشیف د مدیریت له طریقه اړوندو ادارو ته خپاره شوي دي "
          + "چې ترکیب یې لاندې ډول دی:";
      PASHTO.listItemTemplate = "په تعداد (%s) قطعي مکتوبونه او پارسلونه د لازم کړنېو لپاره %s ته لیږل شوي دي.";
      PASHTO.listOthersTemplate = "پاتې (%s) قطعي نورو شعباتو ته لیږل شوي دي.";
      PASHTO.unknownOrg = "نامشخصه اداره";
      PASHTO.introductionTemplate = "په تعداد (%s) قطعي مکتوبونه، پارسلونه او نشرات %s د آرشیف مدیریت نه صادر، وارد او خپاره شوي دي "
          + "چې ورسته له لازمو کړنېو نه مربوطه شعباتو ته لاندې ډول لیږل شوي دي:";
      PASHTO.conclusionTemplate = "پورته آمار ښیي چې د آرشیف مدیریت %s په تعداد (%s) قطعي اسناد، پارسلونه او نشرات "
          + "د اړوندو مقرراتو سره سم منظم ډول پروسس او مربوطه شعباتو ته لیږدولي دي.";
      PASHTO.periodAllRecords = "د ټولو شتون لرونکو ریکارډونو لپاره";
      PASHTO.periodUntilTemplate = "تر %s پورې";
      PASHTO.periodSinceTemplate = "د %s نه وروسته";
      PASHTO.periodSingleTemplate = "د %s لپاره";
      PASHTO.periodRangeTemplate = "د %s نه تر %s پورې";

      DARI.title = "راپور مدیریت آرشیف";
      DARI.incomingHeading = "الف: در بخش واردات:";
      DARI.outgoingHeading = "ب: در بخش صادرات:";
      DARI.nasharatHeading = "ج: در بخش نشرات:";
      DARI.incomingEmpty = "در جریان دوره تعیین شده هیچ سند واردی ثبت نگردیده است.";
      DARI.outgoingEmpty = "در جریان دوره تعیین شده هیچ سند صادری ثبت نگردیده است.";
      DARI.nasharatEmpty = "در جریان دوره تعیین شده هیچ نشریه ثبت نگردیده است.";
      DARI.incomingIntroTemplate = "تعداد (%s) قطعه مکتوب و پارسل به این مدیریت وارد گردیده که بعد از کړنې لازم "
          + "به شعبات مربوطه به ترتیب ذیل ارسال شده است:";
      DARI.outgoingIntroTemplate = "تعداد (%s) قطعه مکتوب و پارسل از طریق مدیریت آرشیف به ادارات مربوطه صادر گردیده "
          + "که ترکیب آن به ترتیب ذیل است:";
      DARI.nasharatIntroTemplate = "تعداد (%s) قطعه نشریه از طریق مدیریت آرشیف به ادارات مربوطه توزیع گردیده "
          + "که ترکیب آن به ترتیب ذیل است:";
      DARI.listItemTemplate = "تعداد (%s) قطعه مکتوب و پارسل جهت کړنې لازم به %s ارسال گردیده است.";
      DARI.listOthersTemplate = "متباقی (%s) قطعه به سایر شعبات ارسال گردیده است.";
      DARI.unknownOrg = "اداره نامشخص";
      DARI.introductionTemplate = "تعداد (%s) قطعه مکتوب، پارسل و نشریه %s از مدیریت آرشیف صادر، وارد و توزیع گردیده "
          + "که بعد از کړنې لازم به شعبات مربوطه به ترتیب ذیل ارسال شده است:";
      DARI.conclusionTemplate = "آمار فوق نشان می‌دهد که مدیریت آرشیف %s تعداد (%s) قطعه سند، پارسل و نشریه را "
          + "مطابق مقررات مربوطه به شکل منظم پروسس و به شعبات مربوطه انتقال داده است.";
      DARI.periodAllRecords = "برای همه رکوردهای موجود";
      DARI.periodUntilTemplate = "الی %s";
      DARI.periodSinceTemplate = "بعد از %s";
      DARI.periodSingleTemplate = "برای %s";
      DARI.periodRangeTemplate = "از %s الی %s";
    }
  }
}