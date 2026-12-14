package it.unisa.prenotate.common;


/**
 * @brief Errore di I/O, caricamento, commit o lock; causa originale conservata.
 *
 * @invariant Estende RuntimeException; unchecked, nessun campo applicativo aggiuntivo.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public class PersistenzaException extends RuntimeException {

    /**
     * @brief Delega a super(messaggio).
     *
     * @param messaggio Descrizione dell’errore.
     */
    public PersistenzaException(String messaggio) {
        super(messaggio);
    }

    /**
     * @brief Delega a super(messaggio, causa).
     *
     * @param messaggio Descrizione dell’errore.
     * @param causa Eccezione originale da conservare.
     */
    public PersistenzaException(String messaggio, Throwable causa) {
        super(messaggio, causa);
    }

}

