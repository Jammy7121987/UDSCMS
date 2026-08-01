package ke.university.udscms.finance.entity;

import jakarta.persistence.*;
import ke.university.udscms.student.entity.Student;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Imported fee balance (UDSCMS-010 Section 10, FR-041/FR-042).
 * One row per student; re-importing updates the existing balance (FR-042).
 */
@Entity
@Table(name = "FINANCE_BALANCE")
@Getter
@Setter
@NoArgsConstructor
public class FinanceBalance {

    @Id
    @Column(name = "balanceid")
    private UUID balanceId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "studentid", nullable = false, unique = true)
    private Student student;

    @Column(name = "outstandingbalance", precision = 15, scale = 2, nullable = false)
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false)
    private String currency = "KES";

    @Column(name = "importeddate")
    private LocalDateTime importedDate;

    @Column(name = "batchid")
    private UUID batchId;

    @PrePersist
    public void prePersist() {
        if (balanceId == null) {
            balanceId = UUID.randomUUID();
        }
        if (importedDate == null) {
            importedDate = LocalDateTime.now();
        }
    }

    public boolean isEligibleForClearance() {
        return outstandingBalance.compareTo(BigDecimal.ZERO) <= 0;
    }
}
