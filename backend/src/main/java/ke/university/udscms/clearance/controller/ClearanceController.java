package ke.university.udscms.clearance.controller;

import jakarta.validation.Valid;
import ke.university.udscms.clearance.dto.ClearanceStatusResponse;
import ke.university.udscms.clearance.dto.SubmitClearanceRequest;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.service.ClearanceService;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.student.repository.StudentRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * UDSCMS-009 Section 4 â€” Student APIs (STD-001..STD-004).
 */
@RestController
public class ClearanceController {

    private final ClearanceService clearanceService;
    private final StudentRepository studentRepository;

    public ClearanceController(ClearanceService clearanceService, StudentRepository studentRepository) {
        this.clearanceService = clearanceService;
        this.studentRepository = studentRepository;
    }

    @GetMapping("/students/{registrationNumber}")
    public ResponseEntity<Student> searchStudent(@PathVariable String registrationNumber) {
        return ResponseEntity.ok(clearanceService.searchStudent(registrationNumber));
    }

    @GetMapping("/students/profile")
    public ResponseEntity<Student> myProfile() {
        Student student = studentRepository.findByUserId(CurrentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("Student profile not found for current user."));
        return ResponseEntity.ok(student);
    }

    @PostMapping("/clearance-requests")
    public ResponseEntity<ClearanceRequest> submit(@Valid @RequestBody SubmitClearanceRequest request) {
        return ResponseEntity.status(201).body(clearanceService.submit(request));
    }

    @GetMapping("/clearance-requests/{requestId}")
    public ResponseEntity<ClearanceStatusResponse> status(@PathVariable UUID requestId) {
        return ResponseEntity.ok(clearanceService.getStatus(requestId));
    }

    @GetMapping("/clearance-requests")
    public ResponseEntity<PageResponse<ClearanceRequest>> myRequests(Pageable pageable) {
        Student student = studentRepository.findByUserId(CurrentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("Student profile not found for current user."));
        return ResponseEntity.ok(clearanceService.myRequests(student.getStudentId(), pageable));
    }
}
