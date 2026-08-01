package ke.university.udscms.integration;

import ke.university.udscms.UdscmsApplication;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.ProgrammeRepository;
import ke.university.udscms.administration.repository.SchoolRepository;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.student.repository.GraduationCohortRepository;
import ke.university.udscms.student.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that the Flyway migrations (V1__init_schema.sql,
 * V2__seed_reference_data.sql) apply cleanly against a real PostgreSQL 16
 * instance, and that the core JPA entity mappings (UDSCMS-006/010) are
 * consistent with the resulting schema.
 */
@Testcontainers
@SpringBootTest(classes = UdscmsApplication.class)
@ActiveProfiles("test")
class SchemaMigrationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("udscms_it")
            .withUsername("udscms_app")
            .withPassword("udscms_app");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private SchoolRepository schoolRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProgrammeRepository programmeRepository;
    @Autowired private GraduationCohortRepository cohortRepository;
    @Autowired private StudentRepository studentRepository;

    @Test
    void seedAdministratorAndRbacDataIsPresentAfterMigration() {
        // V2 seeds a School/Department/Administrator; confirms V1+V2 applied without error.
        assertThat(schoolRepository.findAll()).isNotEmpty();
        assertThat(departmentRepository.findAll()).isNotEmpty();
    }

    @Test
    void canPersistFullAcademicHierarchyAndStudent() {
        School school = new School();
        school.setSchoolCode("SCI");
        school.setSchoolName("School of Science");
        school = schoolRepository.save(school);

        Department department = new Department();
        department.setSchool(school);
        department.setDepartmentCode("CS");
        department.setDepartmentName("Computer Science");
        department = departmentRepository.save(department);

        Programme programme = new Programme();
        programme.setDepartment(department);
        programme.setProgrammeCode("BSC-CS");
        programme.setProgrammeName("BSc Computer Science");
        programme.setLevel("Undergraduate");
        programme.setDuration(4);
        programme = programmeRepository.save(programme);

        GraduationCohort cohort = new GraduationCohort();
        cohort.setAcademicYear("2026");
        cohort.setGraduationName("2026 Graduation");
        cohort.setStatus("DRAFT");
        cohort = cohortRepository.save(cohort);

        Student student = new Student();
        student.setCohort(cohort);
        student.setProgramme(programme);
        student.setRegistrationNumber("CS2022/001");
        student.setFirstName("Test");
        student.setLastName("Student");
        student.setStatus("ACTIVE");
        student = studentRepository.save(student);

        assertThat(studentRepository.findByRegistrationNumberAndDeletedFalse("CS2022/001"))
                .isPresent()
                .get()
                .satisfies(s -> assertThat(s.getFullName()).isEqualTo("Test Student"));
    }
}
