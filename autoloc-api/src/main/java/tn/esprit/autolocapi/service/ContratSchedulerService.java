package tn.esprit.autolocapi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autolocapi.domain.Contrat;
import tn.esprit.autolocapi.domain.Reservation;
import tn.esprit.autolocapi.repository.IContratRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Service planifie : chaque jour de la semaine (lundi -> vendredi) a 7h00,
 * identifie les contrats arrivant a echeance sous 48 heures.
 *
 * Le contrat n'ayant pas de date de fin propre, son echeance correspond
 * a la date de fin de la reservation associee (reservation.dateFin).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContratSchedulerService {

    private final IContratRepository contratRepository;

    // Format cron Spring : seconde minute heure jour-du-mois mois jour-de-la-semaine
    @Scheduled(cron = "0 0 7 * * MON-FRI")
    @Transactional(readOnly = true)
    public void identifierContratsArrivantAEcheance() {
        LocalDate aujourdhui = LocalDate.now();
        LocalDate dans48h = aujourdhui.plusDays(2);

        List<Contrat> contrats =
                contratRepository.findByValideTrueAndReservationDateFinBetween(aujourdhui, dans48h);

        if (contrats.isEmpty()) {
            log.info("[Scheduler Contrat] Aucun contrat n'arrive a echeance entre le {} et le {}",
                    aujourdhui, dans48h);
            return;
        }

        log.info("[Scheduler Contrat] {} contrat(s) arrivent a echeance sous 48h :", contrats.size());
        for (Contrat contrat : contrats) {
            Reservation reservation = contrat.getReservation();
            String client = reservation.getClient() != null
                    ? reservation.getClient().getNom() + " " + reservation.getClient().getPrenom()
                    : "inconnu";
            String vehicule = reservation.getVehicule() != null
                    ? reservation.getVehicule().getImmatriculation()
                    : "inconnu";
            log.warn("  -> Contrat #{} | Reservation #{} | Client : {} | Vehicule : {} | Echeance : {}",
                    contrat.getIdContrat(), reservation.getIdReservation(), client, vehicule,
                    reservation.getDateFin());
        }
    }
}
