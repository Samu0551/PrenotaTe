package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * @brief Identità e periodo originale di una ricorrenza settimanale; classe final.
 *
 * @invariant Resta in archivio anche senza occorrenze; non memorizza una lista duplicata. Nessun
 * setter. Errori locali: OperazioneNonConsentitaException.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public final class SeriePrenotazioni {

    private final String id;
    private final LocalDate dataInizio;
    private final LocalDate dataFineInclusiva;

    /**
     * @brief Memorizza l’UUID in forma canonica e il periodo originale della serie.
     * Richiede date non nulle e un termine almeno sette giorni dopo l’inizio.
     * Il termine conserva la data ricevuta, anche tra due ricorrenze settimanali.
     *
     * @param id Identificativo UUID.
     * @param dataInizio Data iniziale della serie.
     * @param dataFineInclusiva Data limite inclusiva della serie.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public SeriePrenotazioni(String id, LocalDate dataInizio, LocalDate dataFineInclusiva) {
        if (dataInizio == null || dataFineInclusiva == null) {
            throw new OperazioneNonConsentitaException("Data iniziale e data finale obbligatorie");
        }
        if (ChronoUnit.DAYS.between(dataInizio, dataFineInclusiva) < 7) {
            throw new OperazioneNonConsentitaException("La data finale deve essere almeno sette giorni dopo l’inizio");
        }

        this.id = Prenotazione.normalizzaUuid(id, "ID serie");
        this.dataInizio = dataInizio;
        this.dataFineInclusiva = dataFineInclusiva;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Id.
     *
     */
    public String getId() {
        return id;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo DataInizio.
     *
     */
    public LocalDate getDataInizio() {
        return dataInizio;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo DataFineInclusiva.
     *
     */
    public LocalDate getDataFineInclusiva() {
        return dataFineInclusiva;
    }

}

//ciaooo