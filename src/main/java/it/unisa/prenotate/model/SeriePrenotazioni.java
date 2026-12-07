package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDate;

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
     * @brief UUID valido e canonico; date non nulle, termine almeno 7 giorni dopo l’inizio.
     *
     * @param id Identificativo UUID.
     * @param dataInizio Data iniziale della serie.
     * @param dataFineInclusiva Data limite inclusiva della serie.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public SeriePrenotazioni(String id, LocalDate dataInizio, LocalDate dataFineInclusiva) {
        throw new UnsupportedOperationException("Da implementare: SeriePrenotazioni.SeriePrenotazioni");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Id.
     *
     */
    public String getId() {
        throw new UnsupportedOperationException("Da implementare: SeriePrenotazioni.getId");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo DataInizio.
     *
     */
    public LocalDate getDataInizio() {
        throw new UnsupportedOperationException("Da implementare: SeriePrenotazioni.getDataInizio");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo DataFineInclusiva.
     *
     */
    public LocalDate getDataFineInclusiva() {
        throw new UnsupportedOperationException("Da implementare: SeriePrenotazioni.getDataFineInclusiva");
    }

}
