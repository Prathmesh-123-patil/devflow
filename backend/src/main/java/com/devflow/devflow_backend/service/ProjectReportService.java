
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Label;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.User;

import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProjectReportService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public ProjectReportService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    // ==========================================
    // CSV EXPORT
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] exportProjectCsv(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = validateAccess(
                organizationId,
                projectId,
                email
        );

        List<Task> tasks =
                taskRepository.findByProjectAndDeletedFalse(project);

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM for Excel compatibility
        csv.append('\uFEFF');

        csv.append("Project Name,Project Status,Project Start Date,")
                .append("Project Due Date,Task ID,Task Title,")
                .append("Description,Status,Priority,Assignee,")
                .append("Created By ID,Due Date,Labels\n");

        for (Task task : tasks) {

            csv.append(escape(project.getName())).append(",");
            csv.append(escape(project.getStatus())).append(",");
            csv.append(escape(project.getStartDate())).append(",");
            csv.append(escape(project.getDueDate())).append(",");

            csv.append(escape(task.getId())).append(",");
            csv.append(escape(task.getTitle())).append(",");
            csv.append(escape(task.getDescription())).append(",");
            csv.append(escape(task.getStatus())).append(",");
            csv.append(escape(task.getPriority())).append(",");

            String assignee = task.getAssignedTo() == null
                    ? ""
                    : task.getAssignedTo().getFullName();

            csv.append(escape(assignee)).append(",");

            csv.append(escape(task.getCreatedBy().getId())).append(",");
            csv.append(escape(task.getDueDate())).append(",");

            String labels = task.getLabels()
                    .stream()
                    .map(Label::getName)
                    .collect(Collectors.joining("; "));

            csv.append(escape(labels)).append("\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==========================================
    // EXCEL EXPORT
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] exportProjectExcel(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = validateAccess(
                organizationId,
                projectId,
                email
        );

        List<Task> tasks =
                taskRepository.findByProjectAndDeletedFalse(project);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Project Report");

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            headerStyle.setFont(headerFont);

            headerStyle.setFillForegroundColor(
                    IndexedColors.DARK_BLUE.getIndex()
            );

            headerStyle.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND
            );

            headerStyle.setBorderBottom(BorderStyle.THIN);

            // Project information
            Row projectRow = sheet.createRow(0);
            projectRow.createCell(0).setCellValue("Project Name");
            projectRow.createCell(1).setCellValue(project.getName());

            Row statusRow = sheet.createRow(1);
            statusRow.createCell(0).setCellValue("Project Status");
            statusRow.createCell(1).setCellValue(
                    project.getStatus().name()
            );

            Row startRow = sheet.createRow(2);
            startRow.createCell(0).setCellValue("Project Start Date");
            startRow.createCell(1).setCellValue(
                    project.getStartDate() == null
                            ? ""
                            : project.getStartDate().toString()
            );

            Row dueRow = sheet.createRow(3);
            dueRow.createCell(0).setCellValue("Project Due Date");
            dueRow.createCell(1).setCellValue(
                    project.getDueDate() == null
                            ? ""
                            : project.getDueDate().toString()
            );

            // Task table header
            String[] columns = {
                    "Task ID",
                    "Task Title",
                    "Description",
                    "Status",
                    "Priority",
                    "Assignee",
                    "Created By ID",
                    "Due Date",
                    "Labels"
            };

            Row headerRow = sheet.createRow(5);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Task data
            int rowIndex = 6;

            for (Task task : tasks) {

                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(task.getId());

                row.createCell(1).setCellValue(
                        safe(task.getTitle())
                );

                row.createCell(2).setCellValue(
                        safe(task.getDescription())
                );

                row.createCell(3).setCellValue(
                        task.getStatus().name()
                );

                row.createCell(4).setCellValue(
                        task.getPriority().name()
                );

                String assignee = task.getAssignedTo() == null
                        ? ""
                        : task.getAssignedTo().getFullName();

                row.createCell(5).setCellValue(assignee);

                row.createCell(6).setCellValue(
                        task.getCreatedBy().getId()
                );

                row.createCell(7).setCellValue(
                        task.getDueDate() == null
                                ? ""
                                : task.getDueDate().toString()
                );

                String labels = task.getLabels()
                        .stream()
                        .map(Label::getName)
                        .collect(Collectors.joining("; "));

                row.createCell(8).setCellValue(labels);
            }

            // Adjust column widths
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            sheet.createFreezePane(0, 6);

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to generate Excel report",
                    exception
            );
        }
    }

    // ==========================================
    // PDF EXPORT
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] exportProjectPdf(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = validateAccess(
                organizationId,
                projectId,
                email
        );

        List<Task> tasks =
                taskRepository.findByProjectAndDeletedFalse(project);

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            PDType1Font font = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

            PDType1Font boldFont = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA_BOLD
            );

            PDPage page = new PDPage();
            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(document, page);

            float y = 750;

            // Report title
            y = writePdfLine(
                    content,
                    boldFont,
                    20,
                    "DevFlow - Project Report",
                    y
            );

            y -= 20;

            // Project information
            y = writePdfLine(
                    content,
                    boldFont,
                    12,
                    "Project: " + safe(project.getName()),
                    y
            );

            y = writePdfLine(
                    content,
                    font,
                    11,
                    "Status: " + project.getStatus(),
                    y
            );

            y = writePdfLine(
                    content,
                    font,
                    11,
                    "Start Date: " + project.getStartDate(),
                    y
            );

            y = writePdfLine(
                    content,
                    font,
                    11,
                    "Due Date: " + project.getDueDate(),
                    y
            );

            y -= 15;

            y = writePdfLine(
                    content,
                    boldFont,
                    14,
                    "Task Details",
                    y
            );

            y -= 10;

            // Task details
            for (Task task : tasks) {

                if (y < 100) {

                    content.close();

                    page = new PDPage();
                    document.addPage(page);

                    content = new PDPageContentStream(
                            document,
                            page
                    );

                    y = 750;
                }

                String assignee = task.getAssignedTo() == null
                        ? "Unassigned"
                        : task.getAssignedTo().getFullName();

                String labels = task.getLabels()
                        .stream()
                        .map(Label::getName)
                        .collect(Collectors.joining(", "));

                y = writePdfLine(
                        content,
                        boldFont,
                        11,
                        "Task #" + task.getId() + ": "
                                + safe(task.getTitle()),
                        y
                );

                y = writePdfLine(
                        content,
                        font,
                        9,
                        "Status: " + task.getStatus()
                                + " | Priority: " + task.getPriority(),
                        y
                );

                y = writePdfLine(
                        content,
                        font,
                        9,
                        "Assignee: " + assignee,
                        y
                );

                y = writePdfLine(
                        content,
                        font,
                        9,
                        "Due Date: " + task.getDueDate(),
                        y
                );

                y = writePdfLine(
                        content,
                        font,
                        9,
                        "Labels: " + labels,
                        y
                );

                y -= 12;
            }

            content.close();

            document.save(outputStream);

            return outputStream.toByteArray();

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to generate PDF report",
                    exception
            );
        }
    }

    // ==========================================
    // PDF TEXT HELPER
    // ==========================================

    private float writePdfLine(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            String text,
            float y) throws IOException {

        String safeText = text == null
                ? ""
                : text.replaceAll("[^\\x20-\\x7E]", "?");

        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(50, y);
        content.showText(safeText);
        content.endText();

        return y - 18;
    }

    // ==========================================
    // ACCESS VALIDATION
    // ==========================================

    private Project validateAccess(
            Long organizationId,
            Long projectId,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organization not found"
                ));

        Project project = projectRepository
                .findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        if (!project.getOrganization().getId()
                .equals(organization.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in organization"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization"
            );
        }

        return project;
    }

    // ==========================================
    // CSV ESCAPE HELPER
    // ==========================================

    private String escape(Object value) {

        if (value == null) {
            return "";
        }

        String text = value.toString();

        if (!text.isEmpty()
                && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    // ==========================================
    // NULL-SAFE HELPER
    // ==========================================

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
