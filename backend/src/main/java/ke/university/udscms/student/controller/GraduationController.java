package ke.university.udscms.student.controller;

import jakarta.validation.Valid;
import ke.university.udscms.student.dto.CohortRequest;
import ke.university.udscms.student.entity.ClearanceSession;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.service.GraduationCohortService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 5 â€” Graduation APIs (REG-001..REG-005).
 */
@RestController
public class GraduationController {

    private final GraduationCohortService graduationCohortService;

    public GraduationController(GraduationCohortService graduationCohortService) {
        this.graduationCohortService = graduationCohortService;
    }

    @PostMapping("/graduation-cohorts")
    public ResponseEntity<GraduationCohort> create(@Valid @RequestBody CohortRequest request) {
        return ResponseEntity.status(201).body(graduationCohortService.createCohort(request));
    }

    @PutMapping("/graduation-cohorts/{id}")
    public ResponseEntity<GraduationCohort> update(@PathVariable UUID id, @Valid @RequestBody CohortRequest request) {
        return ResponseEntity.ok(graduationCohortService.updateCohort(id, request));
    }

    @GetMapping("/graduation-cohorts")
    public ResponseEntity<List<GraduationCohort>> list() {
        return ResponseEntity.ok(graduationCohortService.listCohorts());
    }

    @GetMapping("/graduation-cohorts/{id}")
    public ResponseEntity<GraduationCohort> get(@PathVariable UUID id) {
        return ResponseEntity.ok(graduationCohortService.getCohort(id));
    }

    @PostMapping("/clearance-sessions")
    public ResponseEntity<ClearanceSession> openSession(@RequestParam UUID cohortId) {
        return ResponseEntity.status(201).body(graduationCohortService.openSession(cohortId));
    }

    @PatchMapping("/clearance-sessions/{id}/close")
    public ResponseEntity<ClearanceSession> closeSession(@PathVariable UUID id) {
        return ResponseEntity.ok(graduationCohortService.closeSession(id));
    }
}
