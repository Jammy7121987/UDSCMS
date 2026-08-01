package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.ProgrammeRequest;
import ke.university.udscms.administration.dto.ProgrammeResponse;
import ke.university.udscms.administration.service.ProgrammeService;
import ke.university.udscms.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Programme management (supports Student Excel Import ProgrammeCode lookups
 * and SCR-015-adjacent administration screens).
 */
@RestController
@RequestMapping("/programmes")
public class ProgrammeController {

    private final ProgrammeService programmeService;

    public ProgrammeController(ProgrammeService programmeService) {
        this.programmeService = programmeService;
    }

    @GetMapping
    public ResponseEntity<List<ProgrammeResponse>> list() {
        return ResponseEntity.ok(programmeService.list());
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<ProgrammeResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            Pageable pageable) {
        return ResponseEntity.ok(programmeService.search(search, departmentId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgrammeResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(programmeService.getById(id));
    }

    @PostMapping
    public ResponseEntity<ProgrammeResponse> create(@Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.status(201).body(programmeService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgrammeResponse> update(@PathVariable UUID id, @Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.ok(programmeService.update(id, request));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        programmeService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
