package ke.university.udscms.imports.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Per-row import validation failure, feeding SCR-017/018
 * "Download Errors" and the Import Summary report.
 */
@Entity
@Table(name = "IMPORT_ERROR")
@Getter
@Setter
@NoArgsConstructor
public class ImportError {

    @Id
    @Column(name = "importerrorid")
    private UUID importErrorId;

    @Column(name = "batchid", nullable = false)
    private UUID batchId;

    @Column(name = "rownumber")
    private Integer rowNumber;

    @Column(name = "errormessage", columnDefinition = "TEXT")
    private String errorMessage;

    @PrePersist
    public void prePersist() {
        if (importErrorId == null) {
            importErrorId = UUID.randomUUID();
        }
    }
}
