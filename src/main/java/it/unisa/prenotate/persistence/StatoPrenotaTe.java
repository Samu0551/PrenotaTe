package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @brief Contenitore strutturale delle quattro collezioni; no I/O, no regole contestuali.
 *
 * @invariant Mappe inizializzate, chiavi normalizzate uguali agli ID, nessuna chiave o valore
 * nullo, ID unici. Copie difensive ingresso/uscita per entità mutabili. Errori strutturali:
 * OperazioneNonConsentitaException. Non espone Map.
 *
 * @note Responsabile assegnato: Giovanni Senatore.
 */
public class StatoPrenotaTe {

    private final Map<String, Docente> docenti;
    private final Map<String, Aula> aule;
    private final Map<String, Prenotazione> prenotazioni;
    private final Map<String, SeriePrenotazioni> serie;

    /**
     * @brief Inizializza quattro mappe vuote.
     *
     *
     */
    public StatoPrenotaTe() {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.StatoPrenotaTe");
    }

    /**
     * @brief Copia indipendente delle quattro mappe: copie di Docente/Aula, riferimenti agli
     * elementi immutabili Prenotazione/Serie.
     *
     * @param altro Oggetto sorgente da copiare, non nullo.
     *
     */
    public StatoPrenotaTe(StatoPrenotaTe altro) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.StatoPrenotaTe");
    }

    /**
     * @brief Normalizza chiave; null/bianco invalido; Optional.empty se assente, copia difensiva
     * per mutabili.
     *
     * @param email Indirizzo email del docente.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     * @post Lo stato interno non viene modificato né esposto.
     * @return Entità corrispondente (copia per entità mutabili) oppure Optional.empty().
     *
     */
    public Optional<Docente> trovaDocente(String email) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.trovaDocente");
    }

    /**
     * @brief Lista indipendente di tutte le entità, attive e inattive ove previsto; ordine non
     * specificato; copie per mutabili, vuota ammessa.
     *
     * @post Lo stato interno non viene modificato né esposto.
     * @return Lista indipendente, eventualmente vuota; copie difensive per le entità mutabili.
     *
     */
    public List<Docente> getDocenti() {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.getDocenti");
    }

    /**
     * @brief Non nullo, ID unico; no sovrascrittura. Copia difensiva per mutabili; su errore
     * nessuna modifica.
     *
     * @param docente Docente da aggiungere, non nullo.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void aggiungiDocente(Docente docente) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.aggiungiDocente");
    }

    /**
     * @brief Normalizza chiave; null/bianco invalido; Optional.empty se assente, copia difensiva
     * per mutabili.
     *
     * @param codice Codice identificativo dell’aula.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     * @post Lo stato interno non viene modificato né esposto.
     * @return Entità corrispondente (copia per entità mutabili) oppure Optional.empty().
     *
     */
    public Optional<Aula> trovaAula(String codice) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.trovaAula");
    }

    /**
     * @brief Lista indipendente di tutte le entità, attive e inattive ove previsto; ordine non
     * specificato; copie per mutabili, vuota ammessa.
     *
     * @post Lo stato interno non viene modificato né esposto.
     * @return Lista indipendente, eventualmente vuota; copie difensive per le entità mutabili.
     *
     */
    public List<Aula> getAule() {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.getAule");
    }

    /**
     * @brief Non nullo, ID unico; no sovrascrittura. Copia difensiva per mutabili; su errore
     * nessuna modifica.
     *
     * @param aula Aula da aggiungere, non nulla.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void aggiungiAula(Aula aula) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.aggiungiAula");
    }

    /**
     * @brief Normalizza chiave; null/bianco invalido; Optional.empty se assente, copia difensiva
     * per mutabili.
     *
     * @param id Identificativo UUID.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     * @post Lo stato interno non viene modificato né esposto.
     * @return Entità corrispondente (copia per entità mutabili) oppure Optional.empty().
     *
     */
    public Optional<Prenotazione> trovaPrenotazione(String id) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.trovaPrenotazione");
    }

    /**
     * @brief Lista indipendente di tutte le entità, attive e inattive ove previsto; ordine non
     * specificato; copie per mutabili, vuota ammessa.
     *
     * @post Lo stato interno non viene modificato né esposto.
     * @return Lista indipendente, eventualmente vuota; copie difensive per le entità mutabili.
     *
     */
    public List<Prenotazione> getPrenotazioni() {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.getPrenotazioni");
    }

    /**
     * @brief Non nullo, ID unico; no sovrascrittura. Copia difensiva per mutabili; su errore
     * nessuna modifica.
     *
     * @param prenotazione Prenotazione da aggiungere, non nulla.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void aggiungiPrenotazione(Prenotazione prenotazione) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.aggiungiPrenotazione");
    }

    /**
     * @brief Normalizza chiave; null/bianco invalido; Optional.empty se assente, copia difensiva
     * per mutabili.
     *
     * @param id Identificativo UUID.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     * @post Lo stato interno non viene modificato né esposto.
     * @return Entità corrispondente (copia per entità mutabili) oppure Optional.empty().
     *
     */
    public Optional<SeriePrenotazioni> trovaSerie(String id) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.trovaSerie");
    }

    /**
     * @brief Lista indipendente di tutte le entità, attive e inattive ove previsto; ordine non
     * specificato; copie per mutabili, vuota ammessa.
     *
     * @post Lo stato interno non viene modificato né esposto.
     * @return Lista indipendente, eventualmente vuota; copie difensive per le entità mutabili.
     *
     */
    public List<SeriePrenotazioni> getSerie() {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.getSerie");
    }

    /**
     * @brief Non nullo, ID unico; no sovrascrittura. Copia difensiva per mutabili; su errore
     * nessuna modifica.
     *
     * @param serie Serie da aggiungere, non nulla.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void aggiungiSerie(SeriePrenotazioni serie) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.aggiungiSerie");
    }

    /**
     * @brief Chiave attuale esistente, aggiornato non nullo, nuova chiave libera o identica;
     * sostituzione con copia; se cambia chiave rimuove vecchia dopo tutte le verifiche.
     *
     * @param emailAttuale Email identificativa del docente prima della modifica.
     * @param aggiornato Docente con i dati aggiornati, non nullo.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void sostituisciDocente(String emailAttuale, Docente aggiornato) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.sostituisciDocente");
    }

    /**
     * @brief Stesse garanzie della sostituzione docente.
     *
     * @param codiceAttuale Codice identificativo dell’aula prima della modifica.
     * @param aggiornata Aula con i dati aggiornati, non nulla.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void sostituisciAula(String codiceAttuale, Aula aggiornata) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.sostituisciAula");
    }

    /**
     * @brief Rimuove la prenotazione per UUID; nessuna rimozione di serie o anagrafiche. Semantica
     * ID assente da precisare; servizi verificano esistenza prima della rimozione.
     *
     * @param id Identificativo UUID.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void rimuoviPrenotazione(String id) {
        throw new UnsupportedOperationException("Da implementare: StatoPrenotaTe.rimuoviPrenotazione");
    }

}
