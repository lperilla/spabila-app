package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationPreferencesJpaRepository extends JpaRepository<NotificationPreferencesEntity, Long> {
}
