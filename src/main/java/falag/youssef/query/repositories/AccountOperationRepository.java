package falag.youssef.query.repositories;

import falag.youssef.query.model.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, String> {
    List<AccountOperation> findByAccountIdOrderBySequenceAsc(UUID accountId);
}
