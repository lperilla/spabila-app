package com.spabila.domain.notification.port.out;

import java.util.function.Supplier;

/** Ejecuta el trabajo en una sola transacción: la operación y su aviso se guardan juntos o no se guarda ninguno. */
public interface UnitOfWorkPort {

    <T> T execute(Supplier<T> work);
}
