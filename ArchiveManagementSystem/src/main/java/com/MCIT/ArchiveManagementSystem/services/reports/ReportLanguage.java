package com.MCIT.ArchiveManagementSystem.services.reports;

public enum ReportLanguage {
    PS, // Pashto
    FA; // Dari / Farsi

    public static ReportLanguage fromCode(String code) {
        if (code == null) {
            return PS;
        }
        switch (code.trim().toLowerCase()) {
            case "fa":
            case "dari":
            case "farsi":
                return FA;
            case "ps":
            case "pashto":
            default:
                return PS;
        }
    }
}