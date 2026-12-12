package it.unisa.prenotate.service;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.persistence.StatoPrenotaTe;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @brief Operazioni applicative sulle entità aule, vincoli anagrafici e storici.
 *
 * @invariant Dipendenze non nulle. Mutazioni tramite eseguiModifica; consultazioni tramite
 * snapshot. Violazioni applicative: OperazioneNonConsentitaException; errori di salvataggio:
 * PersistenzaException. Nessuna modifica pubblicata su errore. Clock letto una volta per
 * operazione temporale; nessun accesso diretto al filesystem o alla GUI.
 *
 * @note Responsabile assegnato: Samuel Pomposelli.
 */
public class GestioneAule {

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
    public GestioneAule(GestoreStato gestoreStato, Clock clock) {
        this.gestoreStato = Objects.requireNonNull(gestoreStato, "Gestore dello stato obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Orologio obbligatorio");
    }

    /**
     * @brief UC-A01: dati validi, codice univoco anche tra inattive; crea entità attiva e salva.
     *
     * @param codice Codice identificativo dell’aula.
     * @param nome Nome dell’aula.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @pre Dati validi, capienza positiva, codice non utilizzato anche da aule inattive.
     * @post Nuova aula attiva, salvata con codice normalizzato.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void registraAula(
            String codice,
            String nome,
            String edificio,
            String piano,
            int capienza
    ) {
        gestoreStato.eseguiModifica(stato -> {
            stato.aggiungiAula(new Aula(codice, nome, edificio, piano, capienza));
            return null;
        });
    }

    /**
     * @brief Entità esistente attiva, dati validi e nuovo codice libero. Nessuna prenotazione:
     * tutti i dati; solo terminate: nome, edificio e piano; codice e capienza invariati; almeno
     * una con fine > adesso: rifiuta l’intera richiesta. Aggiorna copia e chiave tramite
     * sostituisciAula; salva, riferimenti storici invariati.
     *
     * @param codiceAttuale Codice identificativo dell’aula prima della modifica.
     * @param nuovoCodice Codice richiesto dopo la modifica.
     * @param nome Nome dell’aula.
     * @param edificio Edificio in cui si trova l’aula.
     * @param piano Piano in cui si trova l’aula.
     * @param capienza Numero di posti dell’aula, strettamente positivo.
     * @pre Aula attiva esistente, dati validi; nuovo codice libero o uguale. Nessuna prenotazione
     * non terminata; se solo storiche, codice e capienza invariati.
     * @post Dati aggiornati insieme, chiave eventualmente sostituita, storico preservato e
     * salvataggio riuscito.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void modificaAula(
            String codiceAttuale,
            String nuovoCodice,
            String nome,
            String edificio,
            String piano,
            int capienza
    ) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        gestoreStato.eseguiModifica(stato -> {
            Aula aula = richiediAula(stato, codiceAttuale, true);
            String codicePrecedente = aula.getCodice();
            int capienzaPrecedente = aula.getCapienza();
            aula.aggiornaDati(nuovoCodice, nome, edificio, piano, capienza);

            if (codicePrecedente.equals(aula.getCodice()) && capienzaPrecedente == aula.getCapienza()) {
                if (haPrenotazioniNonTerminate(stato, codicePrecedente, adesso)) {
                    throw new OperazioneNonConsentitaException("L’aula ha prenotazioni in corso o future");
                }
            } else if (haPrenotazioni(stato, codicePrecedente)) {
                throw new OperazioneNonConsentitaException("Codice e capienza sono vincolati dalle prenotazioni");
            }

            stato.sostituisciAula(codicePrecedente, aula);
            return null;
        });
    }

    /**
     * @brief Entità attiva esistente, nessuna prenotazione con fine > adesso; disattiva
     * logicamente e salva; identità e storico preservati.
     *
     * @param codice Codice identificativo dell’aula.
     * @pre Aula attiva esistente, nessuna prenotazione associata con fine successiva ad adesso.
     * @post Aula inattiva; codice riservato e storico preservato; salvataggio riuscito.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void eliminaAula(String codice) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        gestoreStato.eseguiModifica(stato -> {
            Aula aula = richiediAula(stato, codice, true);
            if (haPrenotazioniNonTerminate(stato, aula.getCodice(), adesso)) {
                throw new OperazioneNonConsentitaException("L’aula ha prenotazioni in corso o future");
            }
            aula.disattiva();
            stato.sostituisciAula(aula.getCodice(), aula);
            return null;
        });
    }

    /**
     * @brief Identificativo valido di entità inattiva esistente; restituisce copia indipendente,
     * altrimenti eccezione applicativa; nessuna modifica.
     *
     * @param codice Codice identificativo dell’aula.
     * @pre Codice valido di aula esistente e inattiva.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copia indipendente dell’aula inattiva.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public Aula trovaAulaDaRiattivare(String codice) {
        return richiediAula(gestoreStato.snapshot(), codice, false);
    }

    /**
     * @brief Identificativo valido di entità inattiva esistente; riattiva stesso record e salva;
     * identità e storico invariati.
     *
     * @param codice Codice identificativo dell’aula.
     * @pre Codice valido di aula esistente e inattiva.
     * @post Stessa aula riattivata e salvata; storico invariato.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void riattivaAula(String codice) {
        gestoreStato.eseguiModifica(stato -> {
            Aula aula = richiediAula(stato, codice, false);
            aula.riattiva();
            stato.sostituisciAula(aula.getCodice(), aula);
            return null;
        });
    }

    /**
     * @brief Solo entità attive, filtri AND, null = omesso, confronto testuale senza distinzione
     * di maiuscole; nome parziale, codice esatto, capienza >= minimo; minimo null o >=0, negativo
     * rifiutato. Lista indipendente di copie, vuota se nessuna corrispondenza; nessuna scrittura.
     *
     * @param nome Filtro facoltativo; null indica nessun filtro.
     * @param codice Filtro facoltativo; null indica nessun filtro.
     * @param capienzaMinima Numero minimo di posti; null omette il filtro; valore non negativo.
     * @pre Filtri facoltativi; capienza minima null o non negativa.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copie indipendenti delle aule attive corrispondenti; lista vuota se nessuna.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public List<Aula> cercaAule(String nome, String codice, Integer capienzaMinima) {
        if (capienzaMinima != null && capienzaMinima < 0) {
            throw new OperazioneNonConsentitaException("La capienza minima non può essere negativa");
        }
        String filtroNome = nome == null ? null : nome.toLowerCase(Locale.ROOT);
        String filtroCodice = codice == null ? null : Aula.normalizzaCodice(codice);

        return gestoreStato.snapshot().getAule().stream()
                .filter(Aula::isAttiva)
                .filter(aula -> filtroNome == null || aula.getNome().toLowerCase(Locale.ROOT).contains(filtroNome))
                .filter(aula -> filtroCodice == null || filtroCodice.equals(aula.getCodice()))
                .filter(aula -> capienzaMinima == null || aula.getCapienza() >= capienzaMinima)
                .collect(Collectors.toList());
    }

    /**
     * @brief Esistenza di qualsiasi prenotazione associata.
     *
     * @param stato Stato sul quale operare.
     * @param codice Codice identificativo dell’aula.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean haPrenotazioni(StatoPrenotaTe stato, String codice) {
        return stato.getPrenotazioni().stream()
                .anyMatch(prenotazione -> codice.equals(prenotazione.getCodiceAula()));
    }

    /**
     * @brief Esistenza di prenotazione associata con fine > adesso.
     *
     * @param stato Stato sul quale operare.
     * @param codice Codice identificativo dell’aula.
     * @param adesso Riferimento temporale acquisito una sola volta.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean haPrenotazioniNonTerminate(
            StatoPrenotaTe stato,
            String codice,
            LocalDateTime adesso
    ) {
        return stato.getPrenotazioni().stream()
                .anyMatch(prenotazione -> codice.equals(prenotazione.getCodiceAula())
                        && prenotazione.getFine().isAfter(adesso));
    }

    private static Aula richiediAula(StatoPrenotaTe stato, String codice, boolean attiva) {
        Aula aula = stato.trovaAula(codice)
                .orElseThrow(() -> new OperazioneNonConsentitaException("Aula inesistente"));
        if (aula.isAttiva() != attiva) {
            throw new OperazioneNonConsentitaException(attiva ? "L’aula è inattiva" : "L’aula è già attiva");
        }
        return aula;
    }
}
