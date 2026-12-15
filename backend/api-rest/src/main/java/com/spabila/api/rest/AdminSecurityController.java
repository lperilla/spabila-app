package com.spabila.api.rest;

import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.LockFilter;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.SortField;
import com.spabila.domain.user.model.LoginAttemptStatus;
import com.spabila.domain.user.port.in.DeleteLoginAttemptsUseCase;
import com.spabila.domain.user.port.in.SearchLoginAttemptsUseCase;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/** Intentos de acceso fallidos y bloqueos. Solo el superadministrador (lo impone SecurityConfig). */
@RestController
@RequestMapping("/api/admin/security/login-attempts")
class AdminSecurityController {

    record LoginAttemptDto(String email, int failures, Instant lastFailureAt, Instant lockedUntil, boolean locked) {

        static LoginAttemptDto from(LoginAttemptStatus s) {
            return new LoginAttemptDto(s.email(), s.failures(), s.lastFailureAt(), s.lockedUntil(), s.locked());
        }
    }

    record LoginAttemptsPage(List<LoginAttemptDto> items, int page, int size, long total) {

        static LoginAttemptsPage from(PageResult<LoginAttemptStatus> result) {
            return new LoginAttemptsPage(result.items().stream().map(LoginAttemptDto::from).toList(), result.page(),
                    result.size(), result.total());
        }
    }

    record DeletedResponse(int deleted) {
    }

    private final SearchLoginAttemptsUseCase searchLoginAttempts;
    private final DeleteLoginAttemptsUseCase deleteLoginAttempts;

    AdminSecurityController(SearchLoginAttemptsUseCase searchLoginAttempts,
                            DeleteLoginAttemptsUseCase deleteLoginAttempts) {
        this.searchLoginAttempts = searchLoginAttempts;
        this.deleteLoginAttempts = deleteLoginAttempts;
    }

    /**
     * Búsqueda paginada. {@code q}: texto dentro del correo; {@code email}: correo exacto; {@code lock}: ALL (por
     * defecto), LOCKED o NOT_LOCKED; {@code minFailures}; {@code from}/{@code to}: acotan el último fallo;
     * {@code sort}: LAST_FAILURE (por defecto), EMAIL, FAILURES o LOCKED_UNTIL; {@code dir}: desc (por defecto) o asc.
     */
    @GetMapping
    LoginAttemptsPage search(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String email,
                             @RequestParam(required = false) LockFilter lock,
                             @RequestParam(required = false) Integer minFailures,
                             @RequestParam(required = false) Instant from,
                             @RequestParam(required = false) Instant to,
                             @RequestParam(required = false) SortField sort,
                             @RequestParam(defaultValue = "desc") String dir,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size) {
        return LoginAttemptsPage.from(searchLoginAttempts.execute(
                criteria(q, email, lock, minFailures, from, to, sort, dir, page, size)));
    }

    /**
     * Borra todos los registros que cumplen los filtros (sin paginar): con un correo exacto, solo ese; sin filtros,
     * todos. Levanta los bloqueos correspondientes.
     */
    @DeleteMapping
    DeletedResponse delete(@RequestParam(required = false) String q,
                           @RequestParam(required = false) String email,
                           @RequestParam(required = false) LockFilter lock,
                           @RequestParam(required = false) Integer minFailures,
                           @RequestParam(required = false) Instant from,
                           @RequestParam(required = false) Instant to) {
        return new DeletedResponse(deleteLoginAttempts.execute(
                criteria(q, email, lock, minFailures, from, to, null, "desc", 0, 1)));
    }

    private static LoginAttemptSearchCriteria criteria(String q, String email, LockFilter lock, Integer minFailures,
                                                       Instant from, Instant to, SortField sort, String dir,
                                                       int page, int size) {
        return new LoginAttemptSearchCriteria(email, q, lock, minFailures, from, to, sort,
                !"asc".equalsIgnoreCase(dir), page, size);
    }
}
