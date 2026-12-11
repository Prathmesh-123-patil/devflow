
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.service.ProjectReportService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/reports"
)
public class ProjectReportController {

    private final ProjectReportService reportService;

    public ProjectReportController(
            ProjectReportService reportService) {
        this.reportService = reportService;
    }

    // CSV EXPORT
    @GetMapping("/csv")
    public ResponseEntity<byte[]> exportCsv(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        byte[] csv = reportService.exportProjectCsv(
                organizationId,
                projectId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=devflow-project-" +
                                projectId + "-report.csv"
                )
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(csv.length)
                .body(csv);
    }

    // EXCEL EXPORT
    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportExcel(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        byte[] excel = reportService.exportProjectExcel(
                organizationId,
                projectId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=devflow-project-" +
                                projectId + "-report.xlsx"
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .contentLength(excel.length)
                .body(excel);
    }

    // PDF EXPORT
    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        byte[] pdf = reportService.exportProjectPdf(
                organizationId,
                projectId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=devflow-project-" +
                                projectId + "-report.pdf"
                )
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .body(pdf);
    }
}
