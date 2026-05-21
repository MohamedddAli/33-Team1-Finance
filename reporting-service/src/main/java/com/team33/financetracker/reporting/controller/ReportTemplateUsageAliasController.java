package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.TemplateUsageDto;
import com.team33.financetracker.reporting.service.ReportTemplateUsageService;
import com.team33.financetracker.reporting.service.TemplateUsageReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportTemplateUsageAliasController {

    private final ReportTemplateUsageService reportTemplateUsageService;
    private final TemplateUsageReportService templateUsageReportService;

    public ReportTemplateUsageAliasController(ReportTemplateUsageService reportTemplateUsageService,
                                              TemplateUsageReportService templateUsageReportService) {
        this.reportTemplateUsageService = reportTemplateUsageService;
        this.templateUsageReportService = templateUsageReportService;
    }

    @PostMapping("/{reportId}/templates/{templateId}")
    public ResponseEntity<ReportDetailsDto> applyTemplateToReport(
            @PathVariable Long reportId,
            @PathVariable Long templateId
    ) {
        return ResponseEntity.ok(reportTemplateUsageService.applyTemplateToReport(reportId, templateId));
    }

    @GetMapping("/templates/top-used")
    public List<TemplateUsageDto> getTopUsedTemplates(@RequestParam(defaultValue = "5") int limit) {
        return templateUsageReportService.getTopUsedTemplates(limit);
    }
}
