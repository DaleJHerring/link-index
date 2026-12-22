package io.github.dalejherring.linkindex.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LinkRepository extends JpaRepository<Link, String> {

    List<Link> findByStatus(LinkStatus status);

    List<Link> findByCollection(String collection);

    Optional<Link> findByVideoKey(String videoKey);

    /** Adds one click in a single UPDATE, so two visitors clicking at once both count. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Link l set l.clicks = l.clicks + 1 where l.id = :id and l.status = :status")
    int incrementClicks(@Param("id") String id, @Param("status") LinkStatus status);
}
