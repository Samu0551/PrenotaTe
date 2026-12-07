package it.unisa.prenotate.common;


/**
 * @brief Dati non validi o violazioni applicative; messaggio leggibile.
 *
 * @invariant Estende RuntimeException; unchecked, nessun campo applicativo aggiuntivo.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public class OperazioneNonConsentitaException extends RuntimeException {

    /**
     * @brief Delega a super(messaggio).
     *
     * @param messaggio Descrizione dell’errore.
     */
    public OperazioneNonConsentitaException(String messaggio) {
        super(messaggio);
    }

    /**
     * @brief Delega a super(messaggio, causa).
     *
     * @param messaggio Descrizione dell’errore.
     * @param causa Eccezione originale da conservare.
     */
    public OperazioneNonConsentitaException(String messaggio, Throwable causa) {
        super(messaggio, causa);
    }

}
