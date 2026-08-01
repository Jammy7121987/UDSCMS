package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.DepartmentRequest;
import ke.university.udscms.administration.dto.DepartmentResponse;
import ke.university.udscms.administration.dto.SchoolRequest;
import ke.university.udscms.administration.dto.SchoolResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.service.OrganizationService;
import ke.university.udscms.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 11 — ADM-007 Departments, plus School Management
 * (a prerequisite reference table for Department/Programme).
 */
@RestController
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    // ---- Schools ----

    @GetMapping("/schools")
    public ResponseEntity<List<School>> listSchools() {
        return ResponseEntity.ok(organizationService.listSchools());
    }

    @GetMapping("/schools/search")
    public ResponseEntity<PageResponse<SchoolResponse>> searchSchools(
            @RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(organizationService.searchSchools(search, pageable));
    }

    @GetMapping("/schools/{id}")
    public ResponseEntity<SchoolResponse> getSchool(@PathVariable UUID id) {
        return ResponseEntity.ok(organizationService.getSchool(id));
    }

    @PostMapping("/schools")
    public ResponseEntity<SchoolResponse> createSchool(@Valid @RequestBody SchoolRequest request) {
        return ResponseEntity.status(201).body(organizationService.createSchool(request));
    }

    @PutMapping("/schools/{id}")
    public ResponseEntity<SchoolResponse> updateSchool(@PathVariable UUID id, @Valid @RequestBody SchoolRequest request) {
        return ResponseEntity.ok(organizationService.updateSchool(id, request));
    }

    @PatchMapping("/schools/{id}/deactivate")
    public ResponseEntity<Void> deactivateSchool(@PathVariable UUID id) {
        organizationService.deactivateSchool(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/schools/{id}")
    public ResponseEntity<Void> deleteSchool(@PathVariable UUID id) {
        organizationService.deleteSchool(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Departments ----

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> listDepartments() {
        return ResponseEntity.ok(organizationService.listDepartments());
    }

    @GetMapping("/departments/search")
    public ResponseEntity<PageResponse<DepartmentResponse>> searchDepartments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID schoolId,
            Pageable pageable) {
        return ResponseEntity.ok(organizationService.searchDepartments(search, schoolId, pageable));
    }

    @GetMapping("/departments/{id}")
    public ResponseEntity<DepartmentResponse> getDepartment(@PathVariable UUID id) {
        return ResponseEntity.ok(organizationService.getDepartment(id));
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(201).body(organizationService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<DepartmentResponse> updateDepartment(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(organizationService.updateDepartment(id, request));
    }

    @PatchMapping("/departments/{id}/deactivate")
    public ResponseEntity<Void> deactivateDepartment(@PathVariable UUID id) {
        organizationService.deactivateDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
