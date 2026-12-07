package it.unisa.prenotate.common;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @brief Risultato immutabile della cancellazione da occorrenza; classe final.
 *
 * @invariant Liste non modificabili; orari di inizio delle occorrenze considerate; possono essere
 * vuote. Nessuna cancellazione non è un errore.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public final class EsitoCancellazioneSerie {

    private final List<LocalDateTime> cancellate;
    private final List<LocalDateTime> mantenute;

    /**
     * @brief Liste non nulle, elementi non nulli, disgiunte; copie difensive non modificabili.
     *
     * @param cancellate Orari di inizio delle occorrenze cancellate.
     * @param mantenute Orari di inizio delle occorrenze considerate ma mantenute.
     *
     */
    public EsitoCancellazioneSerie(List<LocalDateTime> cancellate, List<LocalDateTime> mantenute) {
        throw new UnsupportedOperationException("Da implementare: EsitoCancellazioneSerie.EsitoCancellazioneSerie");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Lista non modificabile degli orari di inizio delle occorrenze cancellate.
     *
     */
    public List<LocalDateTime> getCancellate() {
        throw new UnsupportedOperationException("Da implementare: EsitoCancellazioneSerie.getCancellate");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Lista non modificabile degli orari di inizio delle occorrenze mantenute.
     *
     */
    public List<LocalDateTime> getMantenute() {
        throw new UnsupportedOperationException("Da implementare: EsitoCancellazioneSerie.getMantenute");
    }

}

