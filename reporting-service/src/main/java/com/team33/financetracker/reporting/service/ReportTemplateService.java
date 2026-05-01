package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.model.ReportTemplate;
import com.team33.financetracker.reporting.repository.ReportTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ReportTemplateService {

    private final ReportTemplateRepository reportTemplateRepository;

    public ReportTemplateService(ReportTemplateRepository reportTemplateRepository) {
        this.reportTemplateRepository = reportTemplateRepository;
    }

    public List<ReportTemplate> getAllTemplates() {
        return reportTemplateRepository.findAll();
    }

    public Optional<ReportTemplate> getTemplateById(Long id) {
        return reportTemplateRepository.findById(id);
    }

    public ReportTemplate findTemplateOrThrow(Long id) {
        return reportTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "template not found"));
    }

    public ReportTemplate createTemplate(ReportTemplate reportTemplate) {
        return reportTemplateRepository.save(reportTemplate);
    }

    public ReportTemplate updateTemplate(Long id, ReportTemplate updatedTemplate) {
        Optional<ReportTemplate> existingTemplate = reportTemplateRepository.findById(id);

        if (existingTemplate.isPresent()) {
            ReportTemplate template = existingTemplate.get();

            template.setCode(updatedTemplate.getCode());
            template.setTemplateType(updatedTemplate.getTemplateType());
            template.setActive(updatedTemplate.getActive());
            template.setExpiryDate(updatedTemplate.getExpiryDate());
            template.setMaxPages(updatedTemplate.getMaxPages());
            template.setMaxUses(updatedTemplate.getMaxUses());
            template.setCurrentUses(updatedTemplate.getCurrentUses());
            template.setMetadata(updatedTemplate.getMetadata());

            return reportTemplateRepository.save(template);
        }

        return null;
    }

    public void deleteTemplate(Long id) {
        reportTemplateRepository.deleteById(id);
    }

    public ReportTemplate save(ReportTemplate reportTemplate) {
        return reportTemplateRepository.save(reportTemplate);
    }
}