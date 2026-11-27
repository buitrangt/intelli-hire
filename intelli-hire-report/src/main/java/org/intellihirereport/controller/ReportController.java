package org.intellihirereport.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihirereport.dto.*;
import org.intellihirereport.exception.ErrorCode;
import org.intellihirereport.exception.ForbiddenException;
import org.intellihirereport.service.ReportService;
import org.intellihirereport.service.ReportContentQueue;
import org.intellihirereport.service.UserProgressService;
import org.intellihirereport.utils.PaginationUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

@Slf4j
@RestController
@RequestMapping("/v1/reports")
@RequiredArgsConstructor
@Validated
public class ReportController {

    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "SUPER_ADMIN");

    private final ReportService reportService;
    private final UserProgressService userProgressService;
    private final ReportContentQueue contentQueue;
    @PostMapping
    public ResponseEntity<BaseResponse<ReportResponse>> create(
            @Valid @RequestBody CreateReportRequest request) {
        log.info("Creating report for sessionId: {}", request.getSessionId());
        ReportResponse response = reportService.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(BaseResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BaseResponse<ReportResponse>> update(
            @PathVariable String id,
            @RequestBody UpdateReportRequest request) {
        log.info("Updating report id: {}", id);
        ReportResponse response = reportService.update(id, request);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<BaseResponse<ReportResponse>> getBySessionId(
            @PathVariable String sessionId) {
        log.info("Getting report for sessionId: {}", sessionId);
        ReportResponse response = reportService.getBySessionId(sessionId);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseResponse<ReportResponse>> getById(
            @PathVariable String id) {
        log.info("Getting report by id: {}", id);
        ReportResponse response = reportService.getById(id);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<BaseResponse<Void>> deleteBySessionId(
            @PathVariable String sessionId) {
        log.info("Deleting report for sessionId: {}", sessionId);
        reportService.deleteBySessionId(sessionId);
        return ResponseEntity.ok(BaseResponse.success(null));
    }

    @GetMapping("/history/{userId}")
    public ResponseEntity<BaseResponse<PageResponse<ReportSummaryResponse>>> getHistory(
            @PathVariable Long userId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        log.info("Getting report history for userId: {}, status: {}", userId, status);
        Pageable pageable = PaginationUtils.buildPageable(
                page, size, sort, PaginationUtils.REPORT_SORTABLE_FIELDS);
        PageResponse<ReportSummaryResponse> response = reportService.getHistoryByUserId(userId, status, pageable);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/stats/{userId}")
    public ResponseEntity<BaseResponse<UserStatsResponse>> getStats(
            @PathVariable Long userId) {
        log.info("Getting stats for userId: {}", userId);
        UserStatsResponse response = reportService.getStatsByUserId(userId);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/progress/{userId}")
    public ResponseEntity<BaseResponse<List<UserProgressResponse>>> getProgress(
            @PathVariable Long userId) {
        log.info("Getting progress for userId: {}", userId);
        List<UserProgressResponse> response = userProgressService.getByUserId(userId);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/progress/{userId}/{skillName}")
    public ResponseEntity<BaseResponse<UserProgressResponse>> getProgressBySkill(
            @PathVariable Long userId,
            @PathVariable String skillName) {
        log.info("Getting progress for userId: {}, skill: {}", userId, skillName);
        UserProgressResponse response = userProgressService.getByUserIdAndSkillName(userId, skillName);
        return ResponseEntity.ok(BaseResponse.success(response));
    }


    @PostMapping("/{id}/regenerate")
    public ResponseEntity<BaseResponse<Void>> regenerate(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) Long accountId) {
        contentQueue.regenerate(id, accountId);
        return ResponseEntity.accepted().body(BaseResponse.success(null));
    }


    @GetMapping("/admin/all")
    public ResponseEntity<BaseResponse<PageResponse<ReportSummaryResponse>>> getAllReports(
            @RequestHeader(value = "X-User-Role", defaultValue = "") String userRole,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        log.info("Admin getting all reports, role: {}", userRole);
        requireAdministrator(userRole);

        Pageable pageable = PaginationUtils.buildPageable(
                page, size, sort, PaginationUtils.REPORT_SORTABLE_FIELDS);
        PageResponse<ReportSummaryResponse> response = reportService.getAllReports(pageable);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    @GetMapping("/admin/{id}")
    public ResponseEntity<BaseResponse<ReportResponse>> getAdminReport(
            @PathVariable String id, @RequestHeader(value = "X-User-Role", defaultValue = "") String userRole) {
        requireAdministrator(userRole);
        return ResponseEntity.ok(BaseResponse.success(reportService.getById(id)));
    }

    private void requireAdministrator(String userRole) {
        boolean administrator = Arrays.stream(userRole.split(","))
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .anyMatch(ADMIN_ROLES::contains);
        if (!administrator) {
            throw new ForbiddenException(ErrorCode.RPT_005);
        }

    }
}
