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
    @Column(name = "IMPORTERRORID")
    private UUID importErrorId;

    @Column(name = "BATCHID", nullable = false)
    private UUID batchId;

    @Column(name = "ROWNUMBER")
    private Integer rowNumber;

    @Column(name = "ERRORMESSAGE", columnDefinition = "TEXT")
    private String errorMessage;

    @PrePersist
    public void prePersist() {
        if (importErrorId == null) {
            importErrorId = UUID.randomUUID();
        }
    }
}
