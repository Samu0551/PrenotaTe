package it.unisa.prenotate.common;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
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
     * @throws IllegalArgumentException Se una lista o un elemento è nullo oppure se un orario
     * compare in entrambe le liste.
     *
     */
    public EsitoCancellazioneSerie(List<LocalDateTime> cancellate, List<LocalDateTime> mantenute) {
        verificaOrari(cancellate, "cancellate");
        verificaOrari(mantenute, "mantenute");
        if (!Collections.disjoint(new HashSet<>(cancellate), mantenute)) {
            throw new IllegalArgumentException("Un orario compare sia tra le cancellate sia tra le mantenute");
        }

        this.cancellate = Collections.unmodifiableList(new ArrayList<>(cancellate));
        this.mantenute = Collections.unmodifiableList(new ArrayList<>(mantenute));
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Lista non modificabile degli orari di inizio delle occorrenze cancellate.
     *
     */
    public List<LocalDateTime> getCancellate() {
        return cancellate;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Lista non modificabile degli orari di inizio delle occorrenze mantenute.
     *
     */
    public List<LocalDateTime> getMantenute() {
        return mantenute;
    }

    private static void verificaOrari(List<LocalDateTime> orari, String nomeLista) {
        if (orari == null) {
            throw new IllegalArgumentException("Lista obbligatoria: " + nomeLista);
        }
        for (LocalDateTime orario : orari) {
            if (orario == null) {
                throw new IllegalArgumentException("Orario nullo nella lista " + nomeLista);
            }
        }
    }
}
