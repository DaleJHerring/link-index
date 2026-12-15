package io.github.dalejherring.linkindex.collection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollectionRepository extends JpaRepository<LinkCollection, String> {

    Optional<LinkCollection> findByNameIgnoreCase(String name);
}
