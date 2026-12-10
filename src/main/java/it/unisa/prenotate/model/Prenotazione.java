package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * @brief Singola occorrenza immutabile (classe final).
 *
 * @invariant Nessun setter. Identificativi immutabili, riferimenti logici tramite chiavi. Il
 * servizio verifica conflitti, anticipo, esistenza e stato delle entità; il costruttore non
 * dipende dal tempo. Errori locali: OperazioneNonConsentitaException.
 *
 * @note Responsabile assegnato: Karol Vignola.
 */
public final class Prenotazione {

    private final String id;
    private final String codiceAula;
    private final String emailDocente;
    private final String tipoAttivita;
    private final String denominazione;
    private final LocalDateTime inizio;
    private final LocalDateTime fine;
    private final String idSerie;

    /**
     * @brief Memorizza gli UUID nel formato canonico a 36 caratteri in minuscolo e normalizza
     * codice ed email. Richiede testi descrittivi non bianchi e un intervallo positivo nella
     * stessa giornata. L’ID della serie è facoltativo.
     *
     * @param id Identificativo UUID.
     * @param codiceAula Codice identificativo dell’aula.
     * @param emailDocente Email identificativa del docente responsabile.
     * @param tipoAttivita Tipo di attività.
     * @param denominazione Denominazione dell’attività.
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @param idSerie Identificativo UUID della serie, oppure null se indipendente.
     * @throws OperazioneNonConsentitaException Se un vincolo locale è violato; nessuna modifica
     * parziale.
     *
     */
    public Prenotazione(
            String id,
            String codiceAula,
            String emailDocente,
            String tipoAttivita,
            String denominazione,
            LocalDateTime inizio,
            LocalDateTime fine,
            String idSerie
    ) {
        this.id = normalizzaUuid(id, "ID prenotazione");
        this.codiceAula = Aula.normalizzaCodice(codiceAula);
        this.emailDocente = Docente.normalizzaEmail(emailDocente);
        verificaTesto(tipoAttivita, "Tipo di attività");
        verificaTesto(denominazione, "Denominazione");
        if (inizio == null || fine == null) {
            throw new OperazioneNonConsentitaException("Inizio e fine obbligatori");
        }
        if (!inizio.toLocalDate().equals(fine.toLocalDate()) || !fine.isAfter(inizio)) {
            throw new OperazioneNonConsentitaException("La fine deve seguire l’inizio nella stessa giornata");
        }

        this.tipoAttivita = tipoAttivita;
        this.denominazione = denominazione;
        this.inizio = inizio;
        this.fine = fine;
        this.idSerie = idSerie == null ? null : normalizzaUuid(idSerie, "ID serie");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Id.
     *
     */
    public String getId() {
        return id;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo CodiceAula.
     *
     */
    public String getCodiceAula() {
        return codiceAula;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo EmailDocente.
     *
     */
    public String getEmailDocente() {
        return emailDocente;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo TipoAttivita.
     *
     */
    public String getTipoAttivita() {
        return tipoAttivita;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Denominazione.
     *
     */
    public String getDenominazione() {
        return denominazione;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Inizio.
     *
     */
    public LocalDateTime getInizio() {
        return inizio;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Fine.
     *
     */
    public LocalDateTime getFine() {
        return fine;
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return UUID della serie oppure null per una prenotazione indipendente.
     *
     */
    public String getIdSerie() {
        return idSerie;
    }

    /**
     * @brief Convalida e normalizza gli identificativi UUID di prenotazioni e serie.
     *
     * @param valore Identificativo ricevuto.
     * @param campo Nome del campo per i messaggi di errore.
     * @return Identificativo nel formato canonico in minuscolo.
     * @throws OperazioneNonConsentitaException Se il valore non è un UUID valido.
     */
    static String normalizzaUuid(String valore, String campo) {
        if (valore == null || valore.length() != 36) {
            throw new OperazioneNonConsentitaException(campo + " non valido");
        }
        String canonico;
        try {
            canonico = UUID.fromString(valore).toString();
        } catch (IllegalArgumentException causa) {
            throw new OperazioneNonConsentitaException(campo + " non valido", causa);
        }
        // Java 8 accetta anche alcuni gruppi non canonici durante il parsing.
        if (!canonico.equalsIgnoreCase(valore)) {
            throw new OperazioneNonConsentitaException(campo + " non valido");
        }
        return canonico;
    }

    private static void verificaTesto(String testo, String campo) {
        if (testo == null || testo.codePoints()
                .allMatch(carattere -> Character.isWhitespace(carattere) || Character.isSpaceChar(carattere))) {
            throw new OperazioneNonConsentitaException("Campo obbligatorio: " + campo);
        }
    }
}

//ciaooo