package ke.university.udscms.registrar.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Clearance certificate (UDSCMS-010 Section 11, FR-050, UDSCMS-013
 * Section 19 Certificate Security: unique number, QR code, tamper-evident PDF).
 */
@Entity
@Table(name = "CERTIFICATE")
@Getter
@Setter
@NoArgsConstructor
public class Certificate {

    @Id
    @Column(name = "certificateid")
    private UUID certificateId;

    @Column(name = "requestid", nullable = false, unique = true)
    private UUID requestId;

    @Column(name = "certificatenumber", nullable = false, unique = true)
    private String certificateNumber;

    @Column(name = "generateddate")
    private LocalDateTime generatedDate;

    @Column(name = "generatedby")
    private UUID generatedBy;

    @Column(name = "qrcode", columnDefinition = "TEXT")
    private String qrCode;

    @Column(name = "pdflocation")
    private String pdfLocation;

    @PrePersist
    public void prePersist() {
        if (certificateId == null) {
            certificateId = UUID.randomUUID();
        }
        if (generatedDate == null) {
            generatedDate = LocalDateTime.now();
        }
    }
}
