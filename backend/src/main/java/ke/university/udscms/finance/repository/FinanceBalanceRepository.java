package ke.university.udscms.finance.repository;

import ke.university.udscms.finance.entity.FinanceBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FinanceBalanceRepository extends JpaRepository<FinanceBalance, UUID> {
    Optional<FinanceBalance> findByStudent_StudentId(UUID studentId);
}
