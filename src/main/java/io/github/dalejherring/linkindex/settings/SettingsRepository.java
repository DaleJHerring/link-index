package io.github.dalejherring.linkindex.settings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingsRepository extends JpaRepository<SiteSettings, Long> {
}
