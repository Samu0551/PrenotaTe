package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDateTime;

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
     * @brief UUID canonico; codice/email normalizzati; attività non bianche; inizio/fine non
     * nulli, stesso giorno, fine > inizio; idSerie null o UUID valido.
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
        throw new UnsupportedOperationException("Da implementare: Prenotazione.Prenotazione");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Id.
     *
     */
    public String getId() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getId");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo CodiceAula.
     *
     */
    public String getCodiceAula() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getCodiceAula");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo EmailDocente.
     *
     */
    public String getEmailDocente() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getEmailDocente");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo TipoAttivita.
     *
     */
    public String getTipoAttivita() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getTipoAttivita");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Denominazione.
     *
     */
    public String getDenominazione() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getDenominazione");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Inizio.
     *
     */
    public LocalDateTime getInizio() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getInizio");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return Valore dell’attributo Fine.
     *
     */
    public LocalDateTime getFine() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getFine");
    }

    /**
     * @brief Restituisce il valore dell’attributo; nessun effetto sullo stato.
     *
     * @return UUID della serie oppure null per una prenotazione indipendente.
     *
     */
    public String getIdSerie() {
        throw new UnsupportedOperationException("Da implementare: Prenotazione.getIdSerie");
    }

}
