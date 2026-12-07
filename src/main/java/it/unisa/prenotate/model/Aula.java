package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;

/**
 * @brief Entità anagrafica mutabile.
 *
 * @invariant Campi testuali non nulli/non bianchi; codice normalizzato; capienza > 0. Unicità e
 * vincoli sulle prenotazioni nel servizio. Errore locale: OperazioneNonConsentitaException,
 * nessuna modifica.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public class Aula {

    private String codice;
    private String nome;
    private String edificio;
    private String piano;
    private int capienza;
    private boolean attiva;

    /**
     * @brief Crea attiva; valida tutti i dati.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Aula(String codice, String nome, String edificio, String piano, int capienza) {
        throw new UnsupportedOperationException("Da implementare: Aula.Aula");
    }

    /**
     * @brief Crea con stato esplicito, per ricostruzione e copia.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @param attiva Stato di attivazione dell’aula.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Aula(
            String codice,
            String nome,
            String edificio,
            String piano,
            int capienza,
            boolean attiva
    ) {
        throw new UnsupportedOperationException("Da implementare: Aula.Aula");
    }

    /**
     * @brief Copia indipendente; altro non nullo.
     *
     * @param altro Oggetto sorgente da copiare, non nullo.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Aula(Aula altro) {
        throw new UnsupportedOperationException("Da implementare: Aula.Aula");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Codice.
     *
     */
    public String getCodice() {
        throw new UnsupportedOperationException("Da implementare: Aula.getCodice");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Nome.
     *
     */
    public String getNome() {
        throw new UnsupportedOperationException("Da implementare: Aula.getNome");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Edificio.
     *
     */
    public String getEdificio() {
        throw new UnsupportedOperationException("Da implementare: Aula.getEdificio");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Piano.
     *
     */
    public String getPiano() {
        throw new UnsupportedOperationException("Da implementare: Aula.getPiano");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Capienza.
     *
     */
    public int getCapienza() {
        throw new UnsupportedOperationException("Da implementare: Aula.getCapienza");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    public boolean isAttiva() {
        throw new UnsupportedOperationException("Da implementare: Aula.isAttiva");
    }

    /**
     * @brief Valida tutti i dati prima di aggiornare congiuntamente.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void aggiornaDati(
            String codice,
            String nome,
            String edificio,
            String piano,
            int capienza
    ) {
        throw new UnsupportedOperationException("Da implementare: Aula.aggiornaDati");
    }

    /**
     * @brief Richiede attiva; imposta false.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void disattiva() {
        throw new UnsupportedOperationException("Da implementare: Aula.disattiva");
    }

    /**
     * @brief Richiede inattiva; imposta true.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void riattiva() {
        throw new UnsupportedOperationException("Da implementare: Aula.riattiva");
    }

    /**
     * @brief Trim e maiuscolo Locale.ROOT; rifiuta null/vuoto.
     *
     * @param codice Codice identificativo dell’aula.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     * @return Identificativo normalizzato.
     *
     */
    public static String normalizzaCodice(String codice) {
        throw new UnsupportedOperationException("Da implementare: Aula.normalizzaCodice");
    }

    /**
     * @brief Valida campi locali.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     *
     */
    private static void validaDati(
            String codice,
            String nome,
            String edificio,
            String piano,
            int capienza
    ) {
        throw new UnsupportedOperationException("Da implementare: Aula.validaDati");
    }

}

