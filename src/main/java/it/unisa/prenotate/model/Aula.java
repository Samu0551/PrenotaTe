package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.util.Locale;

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
     * @param nome Nome dell’aula.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Aula(String codice, String nome, String edificio, String piano, int capienza) {
        this(codice, nome, edificio, piano, capienza, true);
    }

    /**
     * @brief Crea con stato esplicito, per ricostruzione e copia.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’aula.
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
        impostaDati(codice, nome, edificio, piano, capienza);
        this.attiva = attiva;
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
        if (altro == null) {
            throw new OperazioneNonConsentitaException("Aula da copiare obbligatoria");
        }
        codice = altro.codice;
        nome = altro.nome;
        edificio = altro.edificio;
        piano = altro.piano;
        capienza = altro.capienza;
        attiva = altro.attiva;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Codice.
     *
     */
    public String getCodice() {
        return codice;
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
     * @return Valore dell’attributo Edificio.
     *
     */
    public String getEdificio() {
        return edificio;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Piano.
     *
     */
    public String getPiano() {
        return piano;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Capienza.
     *
     */
    public int getCapienza() {
        return capienza;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return true se l’aula è attiva.
     *
     */
    public boolean isAttiva() {
        return attiva;
    }

    /**
     * @brief Valida tutti i dati prima di aggiornarli e memorizza il codice normalizzato.
     * @post Lo stato di attivazione resta invariato.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’aula.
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
        impostaDati(codice, nome, edificio, piano, capienza);
    }

    /**
     * @brief Disattiva l’aula se è attiva.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void disattiva() {
        if (!attiva) {
            throw new OperazioneNonConsentitaException("L’aula è già inattiva");
        }
        attiva = false;
    }

    /**
     * @brief Riattiva l’aula se è inattiva.
     *
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public void riattiva() {
        if (attiva) {
            throw new OperazioneNonConsentitaException("L’aula è già attiva");
        }
        attiva = true;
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
        String codiceFormattato = codice == null ? null : codice.trim();
        verificaTesto(codiceFormattato, "Codice");
        return codiceFormattato.toUpperCase(Locale.ROOT);
    }

    /**
     * @brief Valida i campi locali prima dell’assegnazione.
     *
     * @param codice Codice dell’aula dopo il trim.
     * @throws OperazioneNonConsentitaException Se manca un campo o la capienza non è positiva.
     * @param nome Nome dell’aula.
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
        verificaTesto(codice, "Codice");
        verificaTesto(nome, "Nome");
        verificaTesto(edificio, "Edificio");
        verificaTesto(piano, "Piano");
        if (capienza <= 0) {
            throw new OperazioneNonConsentitaException("La capienza deve essere strettamente positiva");
        }
    }

    private void impostaDati(String codice, String nome, String edificio, String piano, int capienza) {
        String codiceFormattato = codice == null ? null : codice.trim();
        validaDati(codiceFormattato, nome, edificio, piano, capienza);
        this.codice = codiceFormattato.toUpperCase(Locale.ROOT);
        this.nome = nome;
        this.edificio = edificio;
        this.piano = piano;
        this.capienza = capienza;
    }

    private static void verificaTesto(String testo, String campo) {
        if (testo == null || testo.codePoints()
                .allMatch(carattere -> Character.isWhitespace(carattere) || Character.isSpaceChar(carattere))) {
            throw new OperazioneNonConsentitaException("Campo obbligatorio: " + campo);
        }
    }
}

//ciaooo