package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Lugares, salas, horarios y cierres: el mapeo de ida y vuelta y las reglas técnicas de cada adaptador. */
@RequiresPostgres
class PostgresCatalogAdaptersTest extends PostgresTestSupport {

    @Autowired
    PostgresOpeningHoursAdapter openingHours;

    @Autowired
    PostgresClosureAdapter closures;

    @Autowired
    PostgresRecurringClosureAdapter recurringClosures;

    @Autowired
    PostgresLocationScheduleAdapter schedules;

    @Test
    void guardaYRecuperaUnLugarConSuZonaHoraria() {
        Location saved = locations.save(new Location(null, "Sede", "Desc", "Calle 1", ZoneId.of("America/Bogota"), true));

        assertThat(locations.findById(saved.id())).contains(saved);
        assertThat(saved.timezone()).isEqualTo(ZoneId.of("America/Bogota"));
    }

    @Test
    void desactivarUnLugarLoQuitaDeLosActivos() {
        Location a = newLocation();
        Location b = newLocation();

        locations.save(a.withActive(false));

        assertThat(locations.findAll()).hasSize(2);
        assertThat(locations.findAllActive()).extracting(Location::id).containsExactly(b.id());
    }

    @Test
    void guardaYActualizaSalas() {
        long locationId = newLocation().id();
        Space space = newSpace(locationId, "Sala 1");

        Space inactive = spaces.save(space.withActive(false));

        assertThat(spaces.findById(space.id())).contains(inactive);
        assertThat(spaces.findAll()).hasSize(1);
        assertThat(spaces.findAllActive()).isEmpty();
        assertThat(spaces.findAllByIds(List.of(space.id()))).hasSize(1);
        assertThat(space.minBookingMinutes()).isEqualTo(15);
    }

    @Test
    void reemplazarElHorarioSustituyeLosTramosAnteriores() {
        long locationId = newLocation().id();
        var monday = new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(18, 0));
        var friday = new OpeningSlot(DayOfWeek.FRIDAY, LocalTime.of(9, 0), LocalTime.of(14, 0));

        openingHours.replace(locationId, List.of(monday, friday));
        openingHours.replace(locationId, List.of(friday));

        assertThat(openingHours.find(locationId)).containsExactly(friday);
        assertThat(openingHours.findAll()).containsOnlyKeys(locationId);
    }

    @Test
    void reemplazarConUnaListaVaciaDejaElLugarCerrado() {
        long locationId = newLocation().id();
        openingHours.replace(locationId, List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))));

        openingHours.replace(locationId, List.of());

        assertThat(openingHours.find(locationId)).isEmpty();
    }

    @Test
    void anadeBuscaYBorraCierres() {
        long locationId = newLocation().id();
        var interval = new TimeInterval(Instant.parse("2030-03-01T00:00:00Z"), Instant.parse("2030-03-02T00:00:00Z"));

        Closure closure = closures.add(new Closure(null, locationId, interval, "Festivo"));

        assertThat(closure.id()).isNotNull();
        assertThat(closures.findById(closure.id())).contains(closure);
        assertThat(closures.findByLocation(locationId)).containsExactly(closure);

        closures.delete(closure.id());

        assertThat(closures.findByLocation(locationId)).isEmpty();
        assertThat(closures.findById(closure.id())).isEmpty();
    }

    @Test
    void elHorarioDelLugarCargaZonaTramosYSoloLosCierresVigentes() {
        // el reloj fijo del test es 2030-01-01T10:00Z
        Location madrid = newLocation();
        openingHours.replace(madrid.id(),
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(18, 0))));
        var past = new TimeInterval(Instant.parse("2029-12-01T00:00:00Z"), Instant.parse("2029-12-02T00:00:00Z"));
        var future = new TimeInterval(Instant.parse("2030-03-01T00:00:00Z"), Instant.parse("2030-03-02T00:00:00Z"));
        closures.add(new Closure(null, madrid.id(), past, "pasado"));
        closures.add(new Closure(null, madrid.id(), future, "futuro"));

        LocationSchedule schedule = schedules.load(madrid.id());

        assertThat(schedule.zone()).isEqualTo(ZoneId.of("Europe/Madrid"));
        assertThat(schedule.slots()).hasSize(1);
        assertThat(schedule.closures()).containsExactly(future);
    }

    @Test
    void guardaYRecuperaUnCierreRepetidoYElHorarioSoloCargaLosVigentes() {
        long locationId = newLocation().id();
        var weekend = new com.spabila.domain.location.model.RecurringClosure(null, locationId,
                java.util.Set.of(java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.SATURDAY),
                java.time.LocalTime.of(13, 30), java.time.LocalTime.of(15, 30), null, null, "Comida");
        var ended = new com.spabila.domain.location.model.RecurringClosure(null, locationId,
                java.util.Set.of(java.time.DayOfWeek.MONDAY), java.time.LocalTime.of(9, 0),
                java.time.LocalTime.of(10, 0), null, java.time.LocalDate.parse("2000-01-01"), "antiguo");

        var saved = recurringClosures.add(weekend);
        recurringClosures.add(ended);

        assertThat(saved.id()).isNotNull();
        assertThat(recurringClosures.findById(saved.id())).contains(saved);
        assertThat(recurringClosures.findByLocation(locationId)).hasSize(2);
        assertThat(schedules.load(locationId).recurringClosures()).containsExactly(saved);

        recurringClosures.delete(saved.id());

        assertThat(recurringClosures.findById(saved.id())).isEmpty();
    }

    @Test
    void elHorarioDeUnLugarInexistenteDaNotFound() {
        assertThatThrownBy(() -> schedules.load(424242)).isInstanceOf(NotFoundException.class);
    }
}
