package it.unisa.prenotate.service;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.persistence.StatoPrenotaTe;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @brief Operazioni applicative sulle entità docenti, vincoli anagrafici e storici.
 *
 * @invariant Dipendenze non nulle. Mutazioni tramite eseguiModifica; consultazioni tramite
 * snapshot. Violazioni applicative: OperazioneNonConsentitaException; errori di salvataggio:
 * PersistenzaException. Nessuna modifica pubblicata su errore. Clock letto una volta per
 * operazione temporale; nessun accesso diretto al filesystem o alla GUI.
 *
 * @note Responsabile assegnato: Samuel Pomposelli.
 */
public class GestioneDocenti {

    private final GestoreStato gestoreStato;
    private final Clock clock;

    /**
     * @brief Inietta dipendenze condivise non nulle.
     *
     * @param gestoreStato Coordinatore dello stato condiviso, non nullo.
     * @param clock Orologio iniettato, non nullo.
     * @pre Tutte le dipendenze devono essere non nulle.
     * @throws NullPointerException Se una dipendenza è nulla.
     *
     */
    public GestioneDocenti(GestoreStato gestoreStato, Clock clock) {
        this.gestoreStato = Objects.requireNonNull(gestoreStato, "Gestore dello stato obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Orologio obbligatorio");
    }

    /**
     * @brief UC-D01: dati validi, email univoca anche tra inattivi; crea entità attiva e salva.
     *
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param email Indirizzo email del docente.
     * @pre Dati anagrafici validi; email non utilizzata da alcun docente, anche inattivo.
     * @post Nuovo docente attivo, salvato; email normalizzata.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void registraDocente(String nome, String cognome, String email) {
        gestoreStato.eseguiModifica(stato -> {
            stato.aggiungiDocente(new Docente(nome, cognome, email));
            return null;
        });
    }

    /**
     * @brief Entità esistente attiva, dati validi e nuova email libera. Nessuna prenotazione:
     * tutti i dati; solo terminate: nome e cognome; email invariata; almeno una con fine > adesso:
     * rifiuta l’intera richiesta. Aggiorna copia e chiave tramite sostituisciDocente; salva,
     * riferimenti storici invariati.
     *
     * @param emailAttuale Email identificativa del docente prima della modifica.
     * @param nome Nome del docente.
     * @param cognome Cognome del docente.
     * @param nuovaEmail Email richiesta dopo la modifica.
     * @pre Docente attivo esistente; dati validi; email nuova libera o uguale alla precedente.
     * Nessuna prenotazione non terminata; se esistono prenotazioni storiche, email invariata.
     * @post Dati aggiornati insieme; eventuale chiave aggiornata; storico preservato; salvataggio
     * riuscito.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void modificaDocente(
            String emailAttuale,
            String nome,
            String cognome,
            String nuovaEmail
    ) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        gestoreStato.eseguiModifica(stato -> {
            Docente docente = richiediDocente(stato, emailAttuale, true);
            String emailPrecedente = docente.getEmail();
            docente.aggiornaDati(nome, cognome, nuovaEmail);

            if (emailPrecedente.equals(docente.getEmail())) {
                if (haPrenotazioniNonTerminate(stato, emailPrecedente, adesso)) {
                    throw new OperazioneNonConsentitaException("Il docente ha prenotazioni in corso o future");
                }
            } else if (haPrenotazioni(stato, emailPrecedente)) {
                throw new OperazioneNonConsentitaException("L’email è associata a prenotazioni");
            }

            stato.sostituisciDocente(emailPrecedente, docente);
            return null;
        });
    }

    /**
     * @brief Entità attiva esistente, nessuna prenotazione con fine > adesso; disattiva
     * logicamente e salva; identità e storico preservati.
     *
     * @param email Indirizzo email del docente.
     * @pre Docente attivo esistente, nessuna prenotazione associata con fine successiva ad adesso.
     * @post Docente inattivo; identità e storico preservati; salvataggio riuscito.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void eliminaDocente(String email) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        gestoreStato.eseguiModifica(stato -> {
            Docente docente = richiediDocente(stato, email, true);
            String chiave = docente.getEmail();
            if (haPrenotazioniNonTerminate(stato, chiave, adesso)) {
                throw new OperazioneNonConsentitaException("Il docente ha prenotazioni in corso o future");
            }
            docente.disattiva();
            stato.sostituisciDocente(chiave, docente);
            return null;
        });
    }

    /**
     * @brief Identificativo valido di entità inattiva esistente; restituisce copia indipendente,
     * altrimenti eccezione applicativa; nessuna modifica.
     *
     * @param email Indirizzo email del docente.
     * @pre Email valida di docente esistente e inattivo.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copia indipendente del docente inattivo.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public Docente trovaDocenteDaRiattivare(String email) {
        return richiediDocente(gestoreStato.snapshot(), email, false);
    }

    /**
     * @brief Identificativo valido di entità inattiva esistente; riattiva stesso record e salva;
     * identità e storico invariati.
     *
     * @param email Indirizzo email del docente.
     * @pre Email valida di docente esistente e inattivo.
     * @post Stesso docente riattivato e salvato; identità e storico invariati.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void riattivaDocente(String email) {
        gestoreStato.eseguiModifica(stato -> {
            Docente docente = richiediDocente(stato, email, false);
            docente.riattiva();
            stato.sostituisciDocente(docente.getEmail(), docente);
            return null;
        });
    }

    /**
     * @brief Solo entità attive, filtri AND, null = omesso, confronto testuale senza distinzione
     * di maiuscole; nome/cognome parziali, email esatta; ordine cognome, poi nome. Lista
     * indipendente di copie, vuota se nessuna corrispondenza; nessuna scrittura.
     *
     * @param nome Filtro facoltativo; null indica nessun filtro.
     * @param cognome Filtro facoltativo; null indica nessun filtro.
     * @param email Filtro facoltativo; null indica nessun filtro.
     * @pre Filtri facoltativi, null = omesso.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copie indipendenti di docenti attivi, ordinate per cognome e nome, anche lista
     * vuota.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public List<Docente> cercaDocenti(String nome, String cognome, String email) {
        String filtroNome = nome == null ? null : nome.toLowerCase(Locale.ROOT);
        String filtroCognome = cognome == null ? null : cognome.toLowerCase(Locale.ROOT);
        String filtroEmail = email == null ? null : Docente.normalizzaEmail(email);

        return gestoreStato.snapshot().getDocenti().stream()
                .filter(Docente::isAttivo)
                .filter(docente -> contiene(docente.getNome(), filtroNome))
                .filter(docente -> contiene(docente.getCognome(), filtroCognome))
                .filter(docente -> filtroEmail == null || filtroEmail.equals(docente.getEmail()))
                .sorted(Comparator.comparing(Docente::getCognome, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Docente::getNome, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * @brief Esistenza di qualsiasi prenotazione associata.
     *
     * @param stato Stato sul quale operare.
     * @param email Indirizzo email del docente.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean haPrenotazioni(StatoPrenotaTe stato, String email) {
        return stato.getPrenotazioni().stream()
                .anyMatch(prenotazione -> email.equals(prenotazione.getEmailDocente()));
    }

    /**
     * @brief Esistenza di prenotazione associata con fine > adesso.
     *
     * @param stato Stato sul quale operare.
     * @param email Indirizzo email del docente.
     * @param adesso Riferimento temporale acquisito una sola volta.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean haPrenotazioniNonTerminate(
            StatoPrenotaTe stato,
            String email,
            LocalDateTime adesso
    ) {
        return stato.getPrenotazioni().stream()
                .anyMatch(prenotazione -> email.equals(prenotazione.getEmailDocente())
                        && prenotazione.getFine().isAfter(adesso));
    }

    private static Docente richiediDocente(StatoPrenotaTe stato, String email, boolean attivo) {
        Docente docente = stato.trovaDocente(email)
                .orElseThrow(() -> new OperazioneNonConsentitaException("Docente inesistente"));
        if (docente.isAttivo() != attivo) {
            throw new OperazioneNonConsentitaException(attivo
                    ? "Il docente è inattivo" : "Il docente è già attivo");
        }
        return docente;
    }

    private static boolean contiene(String valore, String filtro) {
        return filtro == null || valore.toLowerCase(Locale.ROOT).contains(filtro);
    }
}
