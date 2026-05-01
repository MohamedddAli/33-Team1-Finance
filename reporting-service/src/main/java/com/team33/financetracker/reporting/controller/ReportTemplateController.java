package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.model.ReportTemplate;
import com.team33.financetracker.reporting.service.ReportTemplateService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/report-templates")
public class ReportTemplateController {

    private final ReportTemplateService reportTemplateService;

    public ReportTemplateController(ReportTemplateService reportTemplateService) {
        this.reportTemplateService = reportTemplateService;
    }

    @GetMapping
    public List<ReportTemplate> getAllTemplates() { return reportTemplateService.getAllTemplates(); }

    @GetMapping("/{id}")
    public ResponseEntity<ReportTemplate> getTemplateById(@PathVariable Long id) {
        Optional<ReportTemplate> template = reportTemplateService.getTemplateById(id);
        return template.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ReportTemplate> createTemplate(@RequestBody ReportTemplate reportTemplate) {
        return new ResponseEntity<>(reportTemplateService.createTemplate(reportTemplate), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReportTemplate> updateTemplate(@PathVariable Long id, @RequestBody ReportTemplate reportTemplate) {
        ReportTemplate updatedTemplate = reportTemplateService.updateTemplate(id, reportTemplate);
        if (updatedTemplate != null) {
            return ResponseEntity.ok(updatedTemplate);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        Optional<ReportTemplate> template = reportTemplateService.getTemplateById(id);
        if (template.isPresent()) {
            reportTemplateService.deleteTemplate(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}