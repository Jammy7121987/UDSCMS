package ke.university.udscms.imports.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Records every data import (UDSCMS-010 Section 10, FR-013, FR-072).
 */
@Entity
@Table(name = "IMPORT_BATCH")
@Getter
@Setter
@NoArgsConstructor
public class ImportBatch {

    @Id
    @Column(name = "batchid")
    private UUID batchId;

    /** STUDENT, FINANCE */
    @Column(name = "batchtype", nullable = false)
    private String batchType;

    @Column(name = "filename")
    private String fileName;

    @Column(name = "importedby")
    private UUID importedBy;

    @Column(name = "importeddate")
    private LocalDateTime importedDate;

    @Column(name = "totalrecords")
    private Integer totalRecords = 0;

    @Column(name = "successfulrecords")
    private Integer successfulRecords = 0;

    @Column(name = "failedrecords")
    private Integer failedRecords = 0;

    @PrePersist
    public void prePersist() {
        if (batchId == null) {
            batchId = UUID.randomUUID();
        }
        if (importedDate == null) {
            importedDate = LocalDateTime.now();
        }
    }
}
