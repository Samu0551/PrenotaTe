package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.util.Locale;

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
     * @brief Crea un docente attivo, valida i dati e normalizza l’email.
     *
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Docente(String nome, String cognome, String email) {
        this(nome, cognome, email, true);
    }

    /**
     * @brief Crea con stato esplicito, per ricostruzione e copia; stessi vincoli locali.
     *
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @param attivo Stato di attivazione del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Docente(String nome, String cognome, String email, boolean attivo) {
        impostaDati(nome, cognome, email);
        this.attivo = attivo;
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
        if (altro == null) {
            throw new OperazioneNonConsentitaException("Docente da copiare obbligatorio");
        }
        nome = altro.nome;
        cognome = altro.cognome;
        email = altro.email;
        attivo = altro.attivo;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Nome.
     *
     */
    public String getNome() {
        return nome;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Cognome.
     *
     */
    public String getCognome() {
        return cognome;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Email.
     *
     */
    public String getEmail() {
        return email;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return true se il docente è attivo.
     *
     */
    public boolean isAttivo() {
        return attivo;
    }

    /**
     * @brief Valida tutti i dati e normalizza l’email prima di assegnare gli attributi anagrafici.
     * @post Lo stato di attivazione resta invariato.
     *
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void aggiornaDati(String nome, String cognome, String email) {
        impostaDati(nome, cognome, email);
    }

    /**
     * @brief Richiede attivo; imposta false, altrimenti eccezione applicativa.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void disattiva() {
        if (!attivo) {
            throw new OperazioneNonConsentitaException("Il docente è già inattivo");
        }
        attivo = false;
    }

    /**
     * @brief Richiede non attivo; imposta true, altrimenti eccezione applicativa.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void riattiva() {
        if (attivo) {
            throw new OperazioneNonConsentitaException("Il docente è già attivo");
        }
        attivo = true;
    }

    /**
     * @brief Applica trim e converte in minuscolo con Locale.ROOT.
     * La verifica della sintassi è effettuata quando si assegnano i dati anagrafici.
     *
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     * @return Identificativo normalizzato.
     *
     */
    public static String normalizzaEmail(String email) {
        if (email == null) {
            throw new OperazioneNonConsentitaException("Email obbligatoria");
        }
        String rifilata = email.trim();
        if (rifilata.codePoints().allMatch(Docente::spazio)) {
            throw new OperazioneNonConsentitaException("Email obbligatoria");
        }
        return rifilata.toLowerCase(Locale.ROOT);
    }

    /**
     * @brief Valida vincoli locali; riusato da costruttori e aggiornamento.
     *
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email già normalizzato.
     * @throws OperazioneNonConsentitaException Se un campo è obbligatorio e assente o se l’email
     * non presenta una sola @ con testo su entrambi i lati e senza spazi.
     *
     */
    private static void validaDati(String nome, String cognome, String email) {
        if (nome == null || nome.codePoints().allMatch(Docente::spazio)) {
            throw new OperazioneNonConsentitaException("Nome obbligatorio");
        }
        if (cognome == null || cognome.codePoints().allMatch(Docente::spazio)) {
            throw new OperazioneNonConsentitaException("Cognome obbligatorio");
        }
        int separatore = email.indexOf('@');
        if (separatore <= 0 || separatore == email.length() - 1
                || separatore != email.lastIndexOf('@')
                || email.codePoints().anyMatch(Docente::spazio)) {
            throw new OperazioneNonConsentitaException("Formato email non valido");
        }
    }

    private void impostaDati(String nome, String cognome, String email) {
        String normalizzata = normalizzaEmail(email);
        validaDati(nome, cognome, normalizzata);
        this.nome = nome;
        this.cognome = cognome;
        this.email = normalizzata;
    }

    private static boolean spazio(int carattere) {
        return Character.isWhitespace(carattere) || Character.isSpaceChar(carattere);
    }
}

//ciaooo