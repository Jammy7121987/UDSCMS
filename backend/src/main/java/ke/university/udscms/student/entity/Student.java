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
    @Column(name = "STUDENTID")
    private UUID studentId;

    @Column(name = "USERID")
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COHORTID", nullable = false)
    private GraduationCohort cohort;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROGRAMMEID", nullable = false)
    private Programme programme;

    @Column(name = "REGISTRATIONNUMBER", nullable = false, unique = true)
    private String registrationNumber;

    @Column(name = "ADMISSIONNUMBER")
    private String admissionNumber;

    @Column(name = "NATIONALID")
    private String nationalId;

    @Column(name = "FIRSTNAME", nullable = false)
    private String firstName;

    @Column(name = "MIDDLENAME")
    private String middleName;

    @Column(name = "LASTNAME", nullable = false)
    private String lastName;

    @Column(name = "GENDER")
    private String gender;

    @Column(name = "EMAIL")
    private String email;

    @Column(name = "PHONENUMBER")
    private String phoneNumber;

    /** ACTIVE, CLEARED, SUSPENDED */
    @Column(name = "STATUS", nullable = false)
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
