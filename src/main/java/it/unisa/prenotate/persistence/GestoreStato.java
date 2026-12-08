package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.PersistenzaException;
import java.util.Objects;
import java.util.function.Function;

/**
 * @brief Coordina modifiche atomiche e snapshot; condivide stato tra servizi.
 *
 * @invariant Non valida regole di business. Utilizzo seriale su JavaFX Application Thread, nessuna
 * sincronizzazione interna. Dopo salvataggio riuscito pubblica senza operazioni fallibili
 * intermedie.
 *
 * @note Responsabile assegnato: Giovanni Senatore.
 */
public class GestoreStato {

    private StatoPrenotaTe statoCorrente;
    private final ArchivioPrenotaTe archivio;

    /**
     * @brief Dipendenza non nulla; carica una volta mediante archivio.carica(); errore blocca
     * costruzione.
     *
     * @param archivio Archivio persistente, non nullo.
     * @throws NullPointerException Se l’archivio è nullo.
     * @throws PersistenzaException Se l’operazione di caricamento o salvataggio non riesce.
     *
     */
    public GestoreStato(ArchivioPrenotaTe archivio) {
        this.archivio = Objects.requireNonNull(archivio, "Archivio obbligatorio");
        statoCorrente = archivio.carica();
    }

    /**
     * @brief Restituisce copia indipendente, nessun I/O.
     *
     * @return Copia indipendente dello stato corrente.
     *
     */
    public StatoPrenotaTe snapshot() {
        return new StatoPrenotaTe(statoCorrente);
    }

    /**
     * @brief Un solo candidato da costruttore di copia; operazione non nulla, applica sul
     * candidato, salva, pubblica candidato in RAM, restituisce risultato. Callback non trattiene
     * né restituisce candidato o riferimenti interni, non esegue I/O né chiamate annidate.
     * Eccezioni prima del commit: scarta candidato e propaga; nessuna seconda copia.
     *
     * @tparam T Tipo del risultato dell’operazione.
     * @param operazione Funzione che opera esclusivamente sul candidato e restituisce il
     * risultato.
     * @throws PersistenzaException Se l’operazione di caricamento o salvataggio non riesce.
     * @throws NullPointerException Se l’operazione è nulla.
     * @post In caso di errore prima del commit lo stato corrente resta invariato.
     * @return Risultato prodotto dal callback, restituito dopo il commit.
     *
     */
    public <T> T eseguiModifica(Function<StatoPrenotaTe, T> operazione) {
        Objects.requireNonNull(operazione, "Operazione obbligatoria");
        StatoPrenotaTe candidato = new StatoPrenotaTe(statoCorrente);
        T risultato = operazione.apply(candidato);
        archivio.salva(candidato);
        statoCorrente = candidato;
        return risultato;
    }

}
