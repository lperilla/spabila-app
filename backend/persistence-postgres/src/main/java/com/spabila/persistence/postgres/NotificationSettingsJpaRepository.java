package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationSettingsJpaRepository extends JpaRepository<NotificationSettingsEntity, Short> {
}
