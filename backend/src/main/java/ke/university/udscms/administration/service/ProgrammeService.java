package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.ProgrammeRequest;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.ProgrammeRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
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

    public List<Programme> list() {
        return programmeRepository.findAll();
    }

    @Transactional
    public Programme create(ProgrammeRequest request) {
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
        return programme;
    }

    @Transactional
    public Programme update(UUID programmeId, ProgrammeRequest request) {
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
        return programme;
    }

    @Transactional
    public void deactivate(UUID programmeId) {
        Programme programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId));
        programme.setStatus("INACTIVE");
        programmeRepository.save(programme);
        auditService.record("ADMINISTRATION", "PROGRAMME_DEACTIVATED", "PROGRAMME", programmeId);
    }
}
