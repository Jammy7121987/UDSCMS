package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.ProgrammeRequest;
import ke.university.udscms.administration.dto.ProgrammeResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.ProgrammeRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProgrammeService {

    private final ProgrammeRepository programmeRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public ProgrammeService(ProgrammeRepository programmeRepository,
                             DepartmentRepository departmentRepository,
                             AuditService auditService) {
        this.programmeRepository = programmeRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProgrammeResponse> list() {
        return programmeRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ProgrammeResponse> search(String search, UUID departmentId, Pageable pageable) {
        return PageResponse.from(programmeRepository.search(search, departmentId, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ProgrammeResponse getById(UUID programmeId) {
        return toResponse(programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId)));
    }

    @Transactional
    public ProgrammeResponse create(ProgrammeRequest request) {
        if (programmeRepository.existsByProgrammeCode(request.programmeCode())) {
            throw new ValidationException("Programme code already exists.");
        }
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        Programme programme = new Programme();
        programme.setProgrammeCode(request.programmeCode());
        programme.setProgrammeName(request.programmeName());
        programme.setLevel(request.level());
        programme.setDuration(request.duration());
        programme.setDepartment(department);
        programme.setStatus("ACTIVE");
        programmeRepository.save(programme);

        auditService.record("ADMINISTRATION", "PROGRAMME_CREATED", "PROGRAMME", programme.getProgrammeId());
        return toResponse(programme);
    }

    @Transactional
    public ProgrammeResponse update(UUID programmeId, ProgrammeRequest request) {
        Programme programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId));
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        programme.setProgrammeName(request.programmeName());
        programme.setLevel(request.level());
        programme.setDuration(request.duration());
        programme.setDepartment(department);
        programmeRepository.save(programme);

        auditService.record("ADMINISTRATION", "PROGRAMME_UPDATED", "PROGRAMME", programmeId);
        return toResponse(programme);
    }

    @Transactional
    public void deactivate(UUID programmeId) {
        Programme programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId));
        programme.setStatus("INACTIVE");
        programmeRepository.save(programme);
        auditService.record("ADMINISTRATION", "PROGRAMME_DEACTIVATED", "PROGRAMME", programmeId);
    }

    private ProgrammeResponse toResponse(Programme programme) {
        return new ProgrammeResponse(
                programme.getProgrammeId(),
                programme.getProgrammeCode(),
                programme.getProgrammeName(),
                programme.getLevel(),
                programme.getDuration(),
                programme.getStatus(),
                programme.getDepartment().getDepartmentId(),
                programme.getDepartment().getDepartmentName()
        );
    }
}
