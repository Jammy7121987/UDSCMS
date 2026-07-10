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
    @Column(name = "BATCHID")
    private UUID batchId;

    /** STUDENT, FINANCE */
    @Column(name = "BATCHTYPE", nullable = false)
    private String batchType;

    @Column(name = "FILENAME")
    private String fileName;

    @Column(name = "IMPORTEDBY")
    private UUID importedBy;

    @Column(name = "IMPORTEDDATE")
    private LocalDateTime importedDate;

    @Column(name = "TOTALRECORDS")
    private Integer totalRecords = 0;

    @Column(name = "SUCCESSFULRECORDS")
    private Integer successfulRecords = 0;

    @Column(name = "FAILEDRECORDS")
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
