package tn.esprit.autolocapi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autolocapi.domain.Reservation;
import tn.esprit.autolocapi.domain.StatutReservation;
import tn.esprit.autolocapi.domain.StatutVehicule;
import tn.esprit.autolocapi.domain.Vehicule;
import tn.esprit.autolocapi.repository.IReservationRepository;
import tn.esprit.autolocapi.repository.IVehiculeRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Service planifie : chaque jour a 1h00 du matin, cloture les locations terminees.
 *  - la reservation CONFIRMEE dont la date de fin est passee passe a TERMINEE ;
 *  - le vehicule associe (s'il etait LOUE) redevient DISPONIBLE.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VehiculeSchedulerService {

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;

    // Format cron Spring : seconde minute heure jour-du-mois mois jour-de-la-semaine
    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void libererVehiculesFinLocation() {
        LocalDate aujourdhui = LocalDate.now();

        // A 1h du matin, une location dont la date de fin est hier (ou avant) est terminee
        List<Reservation> reservationsTerminees =
                reservationRepository.findByStatutAndDateFinBefore(StatutReservation.CONFIRMEE, aujourdhui);

        if (reservationsTerminees.isEmpty()) {
            log.info("[Scheduler Vehicule] Aucune location a cloturer le {}", aujourdhui);
            return;
        }

        int vehiculesLiberes = 0;
        for (Reservation reservation : reservationsTerminees) {
            // 1) Fermeture de la location
            reservation.setStatut(StatutReservation.TERMINEE);
            reservationRepository.save(reservation);

            // 2) Remise du vehicule a DISPONIBLE
            Vehicule vehicule = reservation.getVehicule();
            if (vehicule != null && vehicule.getStatut() == StatutVehicule.LOUE
                    && !estEncoreLoue(vehicule, aujourdhui)) {
                vehicule.setStatut(StatutVehicule.DISPONIBLE);
                vehiculeRepository.save(vehicule);
                vehiculesLiberes++;
                log.info("[Scheduler Vehicule] Vehicule {} remis a DISPONIBLE (reservation #{} terminee)",
                        vehicule.getImmatriculation(), reservation.getIdReservation());
            }
        }

        log.info("[Scheduler Vehicule] {} reservation(s) passee(s) a TERMINEE, {} vehicule(s) libere(s)",
                reservationsTerminees.size(), vehiculesLiberes);
    }

    /**
     * Un vehicule en MAINTENANCE n'est pas touche (filtre sur LOUE ci-dessus).
     * Un vehicule deja engage dans une autre location confirmee couvrant aujourd'hui reste LOUE.
     */
    private boolean estEncoreLoue(Vehicule vehicule, LocalDate date) {
        return reservationRepository.existsByVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                vehicule, StatutReservation.CONFIRMEE, date, date);
    }
}
