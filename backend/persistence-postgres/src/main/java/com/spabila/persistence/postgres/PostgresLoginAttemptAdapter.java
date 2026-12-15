package com.spabila.persistence.postgres;

import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
class PostgresLoginAttemptAdapter implements LoginAttemptPort {

    private final LoginAttemptJpaRepository jpa;

    PostgresLoginAttemptAdapter(LoginAttemptJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<LoginAttempt> find(String email) {
        return jpa.findById(email).map(LoginAttemptEntity::toDomain);
    }

    @Override
    public PageResult<LoginAttempt> search(LoginAttemptSearchCriteria criteria, Instant now) {
        var direction = criteria.descending() ? Sort.Direction.DESC : Sort.Direction.ASC;
        // Desempate por correo para que las páginas sean estables.
        var sort = Sort.by(direction, LoginAttemptSpecifications.sortProperty(criteria.sortBy()))
                .and(Sort.by(Sort.Direction.ASC, "email"));
        var page = jpa.findAll(LoginAttemptSpecifications.matching(criteria, now),
                PageRequest.of(criteria.page(), criteria.size(), sort));
        return new PageResult<>(page.getContent().stream().map(LoginAttemptEntity::toDomain).toList(),
                criteria.page(), criteria.size(), page.getTotalElements());
    }

    @Override
    @Transactional
    public int deleteMatching(LoginAttemptSearchCriteria criteria, Instant now) {
        return (int) jpa.delete(LoginAttemptSpecifications.matching(criteria, now));
    }

    @Override
    @Transactional
    public void save(LoginAttempt attempt) {
        jpa.save(LoginAttemptEntity.fromDomain(attempt));
    }

    @Override
    @Transactional
    public void clear(String email) {
        jpa.deleteById(email);
    }

    @Override
    @Transactional
    public void deleteLastFailureBefore(Instant limit) {
        jpa.deleteLastFailureBefore(limit);
    }
}
