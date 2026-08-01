package ke.university.udscms.student.entity;

import jakarta.persistence.*;
import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Imported graduating student (UDSCMS-010 Section 5, FR-010..FR-020).
 */
@Entity
@Table(name = "STUDENT")
@Getter
@Setter
@NoArgsConstructor
public class Student extends AuditableEntity {

    @Id
    @Column(name = "studentid")
    private UUID studentId;

    @Column(name = "userid")
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cohortid", nullable = false)
    private GraduationCohort cohort;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programmeid", nullable = false)
    private Programme programme;

    @Column(name = "registrationnumber", nullable = false, unique = true)
    private String registrationNumber;

    @Column(name = "admissionnumber")
    private String admissionNumber;

    @Column(name = "nationalid")
    private String nationalId;

    @Column(name = "firstname", nullable = false)
    private String firstName;

    @Column(name = "middlename")
    private String middleName;

    @Column(name = "lastname", nullable = false)
    private String lastName;

    @Column(name = "gender")
    private String gender;

    @Column(name = "email")
    private String email;

    @Column(name = "phonenumber")
    private String phoneNumber;

    /** ACTIVE, CLEARED, SUSPENDED */
    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void prePersist() {
        if (studentId == null) {
            studentId = UUID.randomUUID();
        }
    }

    public String getFullName() {
        return String.join(" ",
                firstName,
                middleName != null ? middleName : "",
                lastName).replaceAll("\\s+", " ").trim();
    }
}
