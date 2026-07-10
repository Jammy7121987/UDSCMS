package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.DepartmentRequest;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.service.OrganizationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 11 — ADM-007 Departments, plus School lookups
 * required to support Department/Programme/Student data entry.
 */
@RestController
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping("/schools")
    public ResponseEntity<List<School>> listSchools() {
        return ResponseEntity.ok(organizationService.listSchools());
    }

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> listDepartments() {
        return ResponseEntity.ok(organizationService.listDepartments());
    }

    @PostMapping("/departments")
    public ResponseEntity<Department> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(201).body(organizationService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<Department> updateDepartment(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(organizationService.updateDepartment(id, request));
    }

    @PatchMapping("/departments/{id}/deactivate")
    public ResponseEntity<Void> deactivateDepartment(@PathVariable UUID id) {
        organizationService.deactivateDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
