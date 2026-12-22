package ru.yandex.practicum.accounts.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.model.TransferOperation;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Account a
               set a.sum = a.sum + :delta
             where a.login = :login
               and a.sum + :delta >= 0
            """)
    int changeSumIfEnough(@Param("login") String login, @Param("delta") int delta);

    @Modifying
    @Query(value = """
            insert into accounts.transfers (request_id, from_login, to_login, amount)
            values (:requestId, :fromLogin, :toLogin, :amount)
            on conflict (request_id) do nothing
            """, nativeQuery = true)
    int insertTransferIfAbsent(@Param("requestId") String requestId,
                               @Param("fromLogin") String fromLogin,
                               @Param("toLogin") String toLogin,
                               @Param("amount") int amount);

    @Query("select t from TransferOperation t where t.requestId = :requestId")
    Optional<TransferOperation> findTransfer(@Param("requestId") String requestId);
}
