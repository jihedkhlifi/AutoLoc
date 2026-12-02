package tn.esprit.autolocapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autolocapi.domain.Reservation;
import tn.esprit.autolocapi.domain.StatutReservation;
import tn.esprit.autolocapi.domain.Vehicule;
import java.time.LocalDate;
import java.util.List;

public interface IReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByDateDebutAndDateFin(LocalDate dateDebut, LocalDate dateFin);

    /**
     * Reservations ayant un statut donne et dont la date de fin est strictement anterieure a la date passee.
     * Utilise par le scheduler pour retrouver les locations terminees.
     */
    List<Reservation> findByStatutAndDateFinBefore(StatutReservation statut, LocalDate date);

    /**
     * Indique si le vehicule possede une reservation du statut donne couvrant la date passee
     * (dateDebut <= date <= dateFin). Evite de liberer un vehicule deja reloue.
     */
    boolean existsByVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Vehicule vehicule, StatutReservation statut, LocalDate date1, LocalDate date2);
}
