package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;

/**
 * @brief Entità anagrafica mutabile; non conosce archivio né prenotazioni.
 *
 * @invariant Nome e cognome non nulli/non bianchi; email istituzionale sintatticamente valida,
 * normalizzata. Unicità globale e vincoli temporali sono esterni. Validazione locale fallita:
 * OperazioneNonConsentitaException, stato immutato.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public class Docente {

    private String nome;
    private String cognome;
    private String email;
    private boolean attivo;

    /**
     * @brief Crea un docente attivo; valida e normalizza tutti i dati.
     *
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Docente(String nome, String cognome, String email) {
        throw new UnsupportedOperationException("Da implementare: Docente.Docente");
    }

    /**
     * @brief Crea con stato esplicito, per ricostruzione e copia; stessi vincoli locali.
     *
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @param attivo Stato di attivazione del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Docente(String nome, String cognome, String email, boolean attivo) {
        throw new UnsupportedOperationException("Da implementare: Docente.Docente");
    }

    /**
     * @brief Copia indipendente di tutti gli attributi; altro non nullo.
     *
     * @param altro Oggetto sorgente da copiare, non nullo.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Docente(Docente altro) {
        throw new UnsupportedOperationException("Da implementare: Docente.Docente");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Nome.
     *
     */
    public String getNome() {
        throw new UnsupportedOperationException("Da implementare: Docente.getNome");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Cognome.
     *
     */
    public String getCognome() {
        throw new UnsupportedOperationException("Da implementare: Docente.getCognome");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Email.
     *
     */
    public String getEmail() {
        throw new UnsupportedOperationException("Da implementare: Docente.getEmail");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    public boolean isAttivo() {
        throw new UnsupportedOperationException("Da implementare: Docente.isAttivo");
    }

    /**
     * @brief Valida tutti i dati prima di assegnare; nessun aggiornamento parziale.
     *
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void aggiornaDati(String nome, String cognome, String email) {
        throw new UnsupportedOperationException("Da implementare: Docente.aggiornaDati");
    }

    /**
     * @brief Richiede attivo; imposta false, altrimenti eccezione applicativa.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void disattiva() {
        throw new UnsupportedOperationException("Da implementare: Docente.disattiva");
    }

    /**
     * @brief Richiede non attivo; imposta true, altrimenti eccezione applicativa.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void riattiva() {
        throw new UnsupportedOperationException("Da implementare: Docente.riattiva");
    }

    /**
     * @brief Rimuove spazi ai bordi e converte in minuscolo Locale.ROOT; rifiuta null/vuoto.
     *
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     * @return Identificativo normalizzato.
     *
     */
    public static String normalizzaEmail(String email) {
        throw new UnsupportedOperationException("Da implementare: Docente.normalizzaEmail");
    }

    /**
     * @brief Valida vincoli locali; riusato da costruttori e aggiornamento.
     *
     * @param nome Nome dell’entità o filtro testuale, secondo l’operazione.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     *
     */
    private static void validaDati(String nome, String cognome, String email) {
        throw new UnsupportedOperationException("Da implementare: Docente.validaDati");
    }

}
