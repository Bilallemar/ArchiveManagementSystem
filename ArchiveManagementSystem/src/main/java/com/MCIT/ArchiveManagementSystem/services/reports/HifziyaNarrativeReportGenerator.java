package com.MCIT.ArchiveManagementSystem.services.reports;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.MCIT.ArchiveManagementSystem.dtos.reports.HifziyaReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeSectionDTO;
import com.MCIT.ArchiveManagementSystem.util.HijriDateConverter;

@Component
public class HifziyaNarrativeReportGenerator {

  private static final String[] EASTERN_DIGITS = { "٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩" };

  // Key used by HifziyaReportService.groupByOrgName for records without an
  // organization
  private static final String UNKNOWN_ORG_PS = "نامعلومه اداره";
  private static final String UNKNOWN_ORG_FA = "اداره نامعلوم";

  /** Backward-compatible: Pashto (default). */
  public NarrativeReportDTO build(HifziyaReportDataDTO data) {
    return build(data, ReportLanguage.PS);
  }

  public NarrativeReportDTO build(HifziyaReportDataDTO data, ReportLanguage lang) {
    String periodLabel = formatPeriod(data.getDateFrom(), data.getDateTo(), lang);

    String introduction = String.format(
        tr(lang,
            "د حفظیه مدیریت راپور %s قرار لاندې دی چې ټول شمېر (%s) قطعي اسناد رانغاړي:",
            "راپور مدیریت حفظیه %s قرار ذیل است که مجموعاً (%s) سند قطعی را در بر می‌گیرد:"),
        periodLabel, toDigits(data.getGrandTotal()));

    List<NarrativeSectionDTO> sections = new ArrayList<>();
    sections.add(buildSection(
        tr(lang, "الف: سوانح", "الف: سوانح"),
        data.getTotalSawanih(), data.getSawanihByOrg(),
        tr(lang, "هېڅ د سوانح سند ثبت شوی نه دی.", "هیچ سند سوانح ثبت نشده است."), lang));
    sections.add(buildSection(
        tr(lang, "ب: حضري", "ب: حضری"),
        data.getTotalHazari(), data.getHazariByOrg(),
        tr(lang, "هېڅ د حضري سند ثبت شوی نه دی.", "هیچ سند حضری ثبت نشده است."), lang));
    sections.add(buildSection(
        tr(lang, "ج: انداج", "ج: اندراج"),
        data.getTotalIndraj(), data.getIndrajByOrg(),
        tr(lang, "هېڅ د اندراج سند ثبت شوی نه دی.", "هیچ سند اندراج ثبت نشده است."), lang));
    sections.add(buildWaradaSaderaSection(data, lang));
    sections.add(buildSection(
        tr(lang, "ه: مینوټونه او مکاتیب", "ه: مینوت‌ها و مکاتیب"),
        data.getTotalMinotMakatib(), data.getMinotMakatibByOrg(),
        tr(lang, "هېڅ مینوټ یا مکتوب ثبت شوی نه دی.", "هیچ مینوت یا مکتوب ثبت نشده است."), lang));
    sections.add(buildShuraSection(data, lang));

    String conclusion = String.format(
        tr(lang,
            "پورته آمار ښیي چې د حفظیه مدیریت %s په ټوليز ډول (%s) قطعي اسناد سره سم منظم ډول "
                + "ثبت، ساتنه او مربوطه شعباتو ته لیږدولي دي.",
            "آمار فوق نشان می‌دهد که مدیریت حفظیه %s در مجموع (%s) سند قطعی را به صورت منظم "
                + "ثبت، نگهداری و به شعبات مربوطه انتقال داده است."),
        periodLabel, toDigits(data.getGrandTotal()));

    return NarrativeReportDTO.builder()
        .title(tr(lang, "د حفظیه مدیریت راپور", "راپور مدیریت حفظیه"))
        .periodLabel(periodLabel)
        .introduction(introduction)
        .sections(sections)
        .conclusion(conclusion)
        .build();
  }

  private NarrativeSectionDTO buildSection(String heading, long total, Map<String, Long> byOrg, String emptyMsg,
      ReportLanguage lang) {
    String body;
    if (total == 0) {
      body = emptyMsg;
    } else {
      String intro = String.format(
          tr(lang,
              "په تعداد (%s) قطعي اسناد ثبت شوي دي چې ترکیب یې لاندې ډول دی:",
              "به تعداد (%s) سند قطعی ثبت شده است که ترکیب آن قرار ذیل است:"),
          toDigits(total));
      String list = buildNumberedList(byOrg, lang);
      body = intro + "\n" + list;
    }
    return NarrativeSectionDTO.builder().heading(heading).body(body).build();
  }

  private NarrativeSectionDTO buildWaradaSaderaSection(HifziyaReportDataDTO data, ReportLanguage lang) {
    long total = data.getTotalWaradaSaderaIncoming() + data.getTotalWaradaSaderaOutgoing();
    String body;
    if (total == 0) {
      body = tr(lang, "هېڅ د واردې یا صادرې سند ثبت شوی نه دی.", "هیچ سند وارده یا صادره ثبت نشده است.");
    } else {
      String intro = String.format(
          tr(lang,
              "په تعداد (%s) قطعي واردات او په تعداد (%s) قطعي صادرات ثبت شوي دي چې ترکیب یې لاندې ډول دی:",
              "به تعداد (%s) قطعی وارده و به تعداد (%s) قطعی صادره ثبت شده است که ترکیب آن قرار ذیل است:"),
          toDigits(data.getTotalWaradaSaderaIncoming()), toDigits(data.getTotalWaradaSaderaOutgoing()));
      String list = buildNumberedList(data.getWaradaSaderaByOrg(), lang);
      body = intro + "\n" + list;
    }
    return NarrativeSectionDTO.builder()
        .heading(tr(lang, "د: واردات او صادرات", "د: وارده و صادره"))
        .body(body)
        .build();
  }

  private NarrativeSectionDTO buildShuraSection(HifziyaReportDataDTO data, ReportLanguage lang) {
    long total = data.getTotalMosawaba() + data.getTotalYadasht();
    String body;
    if (total == 0) {
      body = tr(lang,
          "هېڅ د شورای عالی قرارونه (مصوبه یا یاداشت) ثبت شوي نه دي.",
          "هیچ مصوبه یا یادداشت شورای عالی ثبت نشده است.");
    } else {
      String intro = String.format(
          tr(lang,
              "په تعداد (%s) قطعي مصوبې او په تعداد (%s) قطعي یاداشتونه ثبت شوي دي چې ترکیب یې لاندې ډول دی:",
              "به تعداد (%s) قطعی مصوبه و به تعداد (%s) قطعی یادداشت ثبت شده است که ترکیب آن قرار ذیل است:"),
          toDigits(data.getTotalMosawaba()), toDigits(data.getTotalYadasht()));
      String list = buildNumberedList(data.getShuraByOrg(), lang);
      body = intro + "\n" + list;
    }
    return NarrativeSectionDTO.builder()
        .heading(tr(lang, "و: د شورای عالی قرارونه", "و: مصوبات شورای عالی"))
        .body(body)
        .build();
  }

  private String buildNumberedList(Map<String, Long> byOrg, ReportLanguage lang) {
    if (byOrg == null || byOrg.isEmpty())
      return "";
    StringBuilder sb = new StringBuilder();
    int i = 1;
    for (Map.Entry<String, Long> entry : byOrg.entrySet()) {
      String orgName = entry.getKey();
      if (lang == ReportLanguage.FA && UNKNOWN_ORG_PS.equals(orgName)) {
        orgName = UNKNOWN_ORG_FA;
      }
      sb.append(toDigits(i)).append("- ");
      if (lang == ReportLanguage.FA) {
        sb.append("به تعداد (").append(toDigits(entry.getValue())).append(") سند قطعی با ")
            .append(orgName).append(" ارتباط دارد.");
      } else {
        sb.append("په تعداد (").append(toDigits(entry.getValue())).append(") قطعي اسناد ")
            .append(orgName).append(" سره تړاو لري.");
      }
      sb.append("\n");
      i++;
    }
    return sb.toString().stripTrailing();
  }

  private String formatPeriod(LocalDate from, LocalDate to, ReportLanguage lang) {
    if (lang == ReportLanguage.FA) {
      if (from == null && to == null)
        return "برای تمام سوابق موجود";
      if (from == null)
        return "تا " + toDigits(dateNum(to));
      if (to == null)
        return "بعد از " + toDigits(dateNum(from));
      if (from.equals(to))
        return "برای " + toDigits(dateNum(from));
      return "از " + toDigits(dateNum(from)) + " تا " + toDigits(dateNum(to));
    }
    if (from == null && to == null)
      return "د ټولو شتون لرونکو ریکارډونو لپاره";
    if (from == null)
      return "تر " + toDigits(dateNum(to)) + " پورې";
    if (to == null)
      return "د " + toDigits(dateNum(from)) + " نه وروسته";
    if (from.equals(to))
      return "د " + toDigits(dateNum(from)) + " لپاره";
    return "د " + toDigits(dateNum(from)) + " نه تر " + toDigits(dateNum(to)) + " پورې";
  }

  private String tr(ReportLanguage lang, String ps, String fa) {
    return lang == ReportLanguage.FA ? fa : ps;
  }

  private String dateNum(LocalDate date) {
    return HijriDateConverter.format(date);
  }

  private String toDigits(long n) {
    String s = String.valueOf(n);
    StringBuilder sb = new StringBuilder();
    for (char c : s.toCharArray()) {
      sb.append(Character.isDigit(c) ? EASTERN_DIGITS[c - '0'] : String.valueOf(c));
    }
    return sb.toString();
  }

  private String toDigits(String s) {
    StringBuilder sb = new StringBuilder();
    for (char c : s.toCharArray()) {
      sb.append(Character.isDigit(c) ? EASTERN_DIGITS[c - '0'] : String.valueOf(c));
    }
    return sb.toString();
  }
}