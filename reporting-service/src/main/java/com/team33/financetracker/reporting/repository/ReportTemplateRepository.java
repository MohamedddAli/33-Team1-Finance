package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReportTemplateRepository extends JpaRepository<ReportTemplate, Long> {

    Optional<ReportTemplate> findByCode(String code);

    @Query(value = """
            SELECT
                rt.id AS templateId,
                rt.code AS code,
                rt.template_type AS templateType,
                rt.max_pages AS maxPages,
                rt.current_uses AS timesUsed,
                COALESCE(SUM(rtu.pages_generated), 0) AS totalPagesGenerated,
                rt.active AS active,
                rt.expiry_date AS expiryDate
            FROM report_templates rt
            LEFT JOIN report_template_usages rtu ON rtu.report_template_id = rt.id
            GROUP BY rt.id, rt.code, rt.template_type, rt.max_pages, rt.current_uses, rt.active, rt.expiry_date
            ORDER BY rt.current_uses DESC, rt.id ASC
            LIMIT :limitValue
            """, nativeQuery = true)
    List<TemplateUsageProjection> findTopUsedTemplates(@Param("limitValue") int limitValue);
}