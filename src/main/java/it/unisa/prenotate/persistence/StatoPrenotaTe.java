package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
        docenti = new HashMap<>();
        aule = new HashMap<>();
        prenotazioni = new HashMap<>();
        serie = new HashMap<>();
    }

    /**
     * @brief Copia indipendente delle quattro mappe: copie di Docente/Aula, riferimenti agli
     * elementi immutabili Prenotazione/Serie.
     *
     * @param altro Oggetto sorgente da copiare, non nullo.
     * @throws OperazioneNonConsentitaException Se lo stato sorgente è nullo.
     *
     */
    public StatoPrenotaTe(StatoPrenotaTe altro) {
        this();
        verificaNonNullo(altro, "Stato sorgente");
        altro.docenti.forEach((email, docente) -> docenti.put(email, new Docente(docente)));
        altro.aule.forEach((codice, aula) -> aule.put(codice, new Aula(aula)));
        prenotazioni.putAll(altro.prenotazioni);
        serie.putAll(altro.serie);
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
        return Optional.ofNullable(docenti.get(Docente.normalizzaEmail(email))).map(Docente::new);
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
        List<Docente> copie = new ArrayList<>(docenti.size());
        for (Docente docente : docenti.values()) {
            copie.add(new Docente(docente));
        }
        return copie;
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
        verificaNonNullo(docente, "Docente");
        Docente copia = new Docente(docente);
        aggiungi(docenti, copia.getEmail(), copia);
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
        return Optional.ofNullable(aule.get(Aula.normalizzaCodice(codice))).map(Aula::new);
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
        List<Aula> copie = new ArrayList<>(aule.size());
        for (Aula aula : aule.values()) {
            copie.add(new Aula(aula));
        }
        return copie;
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
        verificaNonNullo(aula, "Aula");
        Aula copia = new Aula(aula);
        aggiungi(aule, copia.getCodice(), copia);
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
        return Optional.ofNullable(prenotazioni.get(normalizzaId(id)));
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
        return new ArrayList<>(prenotazioni.values());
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
        verificaNonNullo(prenotazione, "Prenotazione");
        aggiungi(prenotazioni, prenotazione.getId(), prenotazione);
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
        return Optional.ofNullable(serie.get(normalizzaId(id)));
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
        return new ArrayList<>(serie.values());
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
        verificaNonNullo(serie, "Serie");
        aggiungi(this.serie, serie.getId(), serie);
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
        String precedente = Docente.normalizzaEmail(emailAttuale);
        verificaNonNullo(aggiornato, "Docente aggiornato");
        Docente copia = new Docente(aggiornato);
        sostituisci(docenti, precedente, copia.getEmail(), copia);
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
        String precedente = Aula.normalizzaCodice(codiceAttuale);
        verificaNonNullo(aggiornata, "Aula aggiornata");
        Aula copia = new Aula(aggiornata);
        sostituisci(aule, precedente, copia.getCodice(), copia);
    }

    /**
     * @brief Rimuove la prenotazione identificata da un UUID valido ed esistente.
     * @post Le altre prenotazioni, le serie e le anagrafiche restano invariate.
     *
     * @param id Identificativo UUID.
     * @throws OperazioneNonConsentitaException Se i vincoli strutturali applicabili non sono
     * rispettati.
     *
     */
    public void rimuoviPrenotazione(String id) {
        if (prenotazioni.remove(normalizzaId(id)) == null) {
            throw new OperazioneNonConsentitaException("Prenotazione inesistente: " + id);
        }
    }

    private static String normalizzaId(String id) {
        verificaNonNullo(id, "Identificativo");
        String normalizzato = id.trim().toLowerCase(Locale.ROOT);
        if (normalizzato.isEmpty()) {
            throw new OperazioneNonConsentitaException("Identificativo vuoto");
        }
        return normalizzato;
    }

    private static void verificaNonNullo(Object valore, String nome) {
        if (valore == null) {
            throw new OperazioneNonConsentitaException(nome + " obbligatorio");
        }
    }

    private static <T> void aggiungi(Map<String, T> mappa, String id, T entita) {
        if (mappa.putIfAbsent(id, entita) != null) {
            throw new OperazioneNonConsentitaException("Identificativo duplicato: " + id);
        }
    }

    private static <T> void sostituisci(Map<String, T> mappa, String precedente, String nuovo, T entita) {
        if (!mappa.containsKey(precedente)) {
            throw new OperazioneNonConsentitaException("Identificativo inesistente: " + precedente);
        }
        if (precedente.equals(nuovo)) {
            mappa.put(nuovo, entita);
        } else {
            aggiungi(mappa, nuovo, entita);
            mappa.remove(precedente);
        }
    }
}