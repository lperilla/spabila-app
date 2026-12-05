package com.spabila.persistence.postgres;

import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Una sola transacción para la operación y su aviso: los adaptadores que se llaman dentro se unen a ella. */
@Component
class PostgresUnitOfWorkAdapter implements UnitOfWorkPort {

    private final TransactionTemplate transaction;

    PostgresUnitOfWorkAdapter(PlatformTransactionManager manager) {
        this.transaction = new TransactionTemplate(manager);
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return transaction.execute(status -> work.get());
    }
}
