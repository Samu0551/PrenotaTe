package it.unisa.prenotate.service;

import it.unisa.prenotate.common.EsitoCancellazioneSerie;
import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.persistence.StatoPrenotaTe;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @brief Registrazione, ricorrenze, conflitti, disponibilità e cancellazione.
 *
 * @invariant Dipendenze non nulle. Mutazioni tramite eseguiModifica; consultazioni tramite
 * snapshot. Violazioni applicative: OperazioneNonConsentitaException; errori di salvataggio:
 * PersistenzaException. Nessuna modifica pubblicata su errore. Clock letto una volta per
 * operazione temporale; nessun accesso diretto al filesystem o alla GUI.
 *
 * @note Responsabile assegnato: Samuel Pomposelli.
 */
public class GestionePrenotazioni {

    private final GestoreStato gestoreStato;
    private final Clock clock;

    /**
     * @brief Inietta dipendenze non nulle.
     *
     * @param gestoreStato Coordinatore dello stato condiviso, non nullo.
     * @param clock Orologio iniettato, non nullo.
     * @pre Tutte le dipendenze devono essere non nulle.
     * @throws NullPointerException Se una dipendenza è nulla.
     *
     */
    public GestionePrenotazioni(GestoreStato gestoreStato, Clock clock) {
        this.gestoreStato = Objects.requireNonNull(gestoreStato, "Gestore dello stato obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Orologio obbligatorio");
    }

    /**
     * @brief UC-P02. Aula e docente attivi; dati validi; stesso giorno, durata positiva; inizio >=
     * adesso+30 min; nessun conflitto di aula O docente. Crea UUID univoco, idSerie null; salva e
     * restituisce ID.
     *
     * @param codiceAula Codice identificativo dell’aula.
     * @param emailDocente Email identificativa del docente responsabile.
     * @param tipoAttivita Tipo di attività.
     * @param denominazione Denominazione dell’attività.
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @pre Aula e docente attivi esistenti; dati validi; intervallo nello stesso giorno, durata
     * positiva; anticipo di almeno 30 minuti; nessun conflitto di aula o docente.
     * @post Prenotazione indipendente con UUID univoco e idSerie null, salvata.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     * @return UUID della prenotazione creata.
     *
     */
    public String registraSingola(
            String codiceAula,
            String emailDocente,
            String tipoAttivita,
            String denominazione,
            LocalDateTime inizio,
            LocalDateTime fine
    ) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        return gestoreStato.eseguiModifica(stato -> {
            Prenotazione prenotazione = new Prenotazione(generaIdUnico(stato), codiceAula, emailDocente,
                    tipoAttivita, denominazione, inizio, fine, null);
            verificaRiferimentiAttivi(stato, prenotazione.getCodiceAula(), prenotazione.getEmailDocente());
            verificaPrenotabile(prenotazione, stato.getPrenotazioni(), adesso);
            stato.aggiungiPrenotazione(prenotazione);
            return prenotazione.getId();
        });
    }

    /**
     * @brief UC-P03. Stessi vincoli; genera date ogni 7 giorni fino al termine incluso, almeno due
     * occorrenze, nessun massimo; verifica tutte. Crea ID serie e UUID distinti, associa
     * occorrenze; un solo commit, restituisce ID serie. Conflitto in una sola: nessuna
     * registrazione.
     *
     * @param codiceAula Codice identificativo dell’aula.
     * @param emailDocente Email identificativa del docente responsabile.
     * @param tipoAttivita Tipo di attività.
     * @param denominazione Denominazione dell’attività.
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @param dataFineSerie Data limite inclusiva della serie settimanale.
     * @pre Vincoli di registrazione singola per tutte le occorrenze; data limite inclusiva con
     * almeno due occorrenze settimanali.
     * @post Serie e tutte le occorrenze salvate con un unico commit oppure nessuna; ogni
     * occorrenza ha un UUID distinto.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     * @return UUID della serie creata.
     *
     */
    public String registraSerie(
            String codiceAula,
            String emailDocente,
            String tipoAttivita,
            String denominazione,
            LocalDateTime inizio,
            LocalDateTime fine,
            LocalDate dataFineSerie
    ) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        return gestoreStato.eseguiModifica(stato -> {
            verificaIntervallo(inizio, fine);
            List<LocalDate> date = generaDateSerie(inizio.toLocalDate(), dataFineSerie);
            String codice = Aula.normalizzaCodice(codiceAula);
            String email = Docente.normalizzaEmail(emailDocente);
            verificaRiferimentiAttivi(stato, codice, email);
            List<Prenotazione> esistenti = stato.getPrenotazioni();

            String idSerie = generaIdUnico(stato);
            stato.aggiungiSerie(new SeriePrenotazioni(idSerie, inizio.toLocalDate(), dataFineSerie));
            for (LocalDate data : date) {
                Prenotazione occorrenza = new Prenotazione(generaIdUnico(stato), codice, email,
                        tipoAttivita, denominazione, data.atTime(inizio.toLocalTime()),
                        data.atTime(fine.toLocalTime()), idSerie);
                // Le altre occorrenze appena generate cadono in giornate distinte.
                verificaPrenotabile(occorrenza, esistenti, adesso);
                stato.aggiungiPrenotazione(occorrenza);
            }
            return idSerie;
        });
    }

    /**
     * @brief UC-P05. ID valido ed esistente; inizio >= adesso+30 min. Rimuove soltanto la
     * prenotazione, anche se ricorrente; conserva serie e altre occorrenze; salva.
     *
     * @param idPrenotazione Identificativo UUID della prenotazione selezionata.
     * @pre UUID di prenotazione esistente; almeno 30 minuti prima dell’inizio.
     * @post Solo la prenotazione selezionata è rimossa e la modifica salvata; serie e altre
     * occorrenze preservate.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     *
     */
    public void cancellaSingola(String idPrenotazione) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        gestoreStato.eseguiModifica(stato -> {
            Prenotazione prenotazione = richiediPrenotazione(stato, idPrenotazione);
            if (!rispettaAnticipoMinimo(prenotazione.getInizio(), adesso)) {
                throw new OperazioneNonConsentitaException("Servono almeno 30 minuti di anticipo per cancellare");
            }
            stato.rimuoviPrenotazione(prenotazione.getId());
            return null;
        });
    }

    /**
     * @brief UC-P06. ID valido ed esistente, appartiene a serie. Considera stessa serie, inizio >=
     * inizio selezionata; cancella solo quelle con inizio >= adesso+30 min, conserva altre e
     * serie. Restituisce orari di inizio cancellati e mantenuti; commit unico se vi sono
     * cancellazioni. Se nessuna è cancellabile, restituisce l’esito dallo snapshot senza salvare.
     *
     * @param idPrenotazione Identificativo UUID della prenotazione selezionata.
     * @pre UUID di prenotazione esistente appartenente a una serie.
     * @post Rimosse solo le occorrenze della stessa serie a partire dalla selezionata con almeno
     * 30 minuti di anticipo; le altre rimangono; nessuna cancellabile è esito valido.
     * @throws OperazioneNonConsentitaException Se i dati o i vincoli applicativi non sono
     * rispettati.
     * @throws PersistenzaException Se il salvataggio fallisce. In caso di errore lo stato
     * precedente resta invariato.
     * @return Esito con gli orari di inizio delle occorrenze cancellate e mantenute.
     *
     */
    public EsitoCancellazioneSerie cancellaDaOccorrenza(String idPrenotazione) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        List<Prenotazione> interessate = occorrenzeDaSelezionata(gestoreStato.snapshot(), idPrenotazione);
        if (interessate.stream().noneMatch(occorrenza -> rispettaAnticipoMinimo(occorrenza.getInizio(), adesso))) {
            return new EsitoCancellazioneSerie(Collections.emptyList(),
                    interessate.stream().map(Prenotazione::getInizio).collect(Collectors.toList()));
        }

        return gestoreStato.eseguiModifica(stato -> {
            List<LocalDateTime> cancellate = new ArrayList<>();
            List<LocalDateTime> mantenute = new ArrayList<>();
            for (Prenotazione occorrenza : occorrenzeDaSelezionata(stato, idPrenotazione)) {
                LocalDateTime inizioOccorrenza = occorrenza.getInizio();
                if (rispettaAnticipoMinimo(inizioOccorrenza, adesso)) {
                    stato.rimuoviPrenotazione(occorrenza.getId());
                    cancellate.add(inizioOccorrenza);
                } else {
                    mantenute.add(inizioOccorrenza);
                }
            }
            return new EsitoCancellazioneSerie(cancellate, mantenute);
        });
    }

    /**
     * @brief UC-P01. Intervallo valido nella stessa giornata, minimo null o non negativo. Solo
     * aule attive, libere nell’intervallo, capienza >= minimo; ordine crescente per capienza. Non
     * controlla anticipo né docente. Copie indipendenti, lista vuota ammessa, nessuna scrittura.
     *
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @param capienzaMinima Numero minimo di posti; null omette il filtro; valore non negativo.
     * @pre Intervallo valido nello stesso giorno, durata positiva; minimo null o non negativo.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copie delle aule attive disponibili, capienza crescente; lista vuota ammessa.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public List<Aula> cercaAuleDisponibili(
            LocalDateTime inizio,
            LocalDateTime fine,
            Integer capienzaMinima
    ) {
        verificaIntervallo(inizio, fine);
        verificaCapienzaMinima(capienzaMinima);
        return cercaAuleLibere(inizio, fine, Collections.singletonList(inizio.toLocalDate()), capienzaMinima);
    }

    /**
     * @brief UC-P01. Stesse condizioni della ricerca singola; almeno due occorrenze ogni 7 giorni
     * con termine inclusivo, aula libera in tutte. Riusa la generazione delle date; nessun
     * preavviso minimo. Copie indipendenti, ordine capienza crescente.
     *
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @param dataFineSerie Data limite inclusiva della serie settimanale.
     * @param capienzaMinima Numero minimo di posti; null omette il filtro; valore non negativo.
     * @pre Intervallo valido; almeno due occorrenze ogni 7 giorni; minimo null o non negativo.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Copie delle aule attive libere in tutte le date, capienza crescente; lista vuota
     * ammessa.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public List<Aula> cercaAuleDisponibiliSerie(
            LocalDateTime inizio,
            LocalDateTime fine,
            LocalDate dataFineSerie,
            Integer capienzaMinima
    ) {
        verificaIntervallo(inizio, fine);
        verificaCapienzaMinima(capienzaMinima);
        List<LocalDate> date = generaDateSerie(inizio.toLocalDate(), dataFineSerie);
        return cercaAuleLibere(inizio, fine, date, capienzaMinima);
    }

    /**
     * @brief UC-P04. Filtri esatti normalizzati AND, null = omesso. Solo fine > adesso, ordine
     * crescente per inizio. Lista indipendente, elementi immutabili, vuota se nessun risultato.
     * Nessuna scrittura.
     *
     * @param codiceAula Filtro facoltativo; null indica nessun filtro.
     * @param emailDocente Filtro facoltativo; null indica nessun filtro.
     * @pre Filtri identificativi facoltativi; null = omesso.
     * @post Nessuna modifica dello stato e nessuna scrittura.
     * @return Lista indipendente di prenotazioni in corso o future, per inizio crescente; lista
     * vuota ammessa.
     * @throws OperazioneNonConsentitaException Se i parametri non rispettano i vincoli
     * applicabili.
     *
     */
    public List<Prenotazione> cercaPrenotazioni(String codiceAula, String emailDocente) {
        LocalDateTime adesso = LocalDateTime.now(clock);
        String codice = codiceAula == null ? null : Aula.normalizzaCodice(codiceAula);
        String email = emailDocente == null ? null : Docente.normalizzaEmail(emailDocente);
        return gestoreStato.snapshot().getPrenotazioni().stream()
                .filter(prenotazione -> prenotazione.getFine().isAfter(adesso))
                .filter(prenotazione -> codice == null || codice.equals(prenotazione.getCodiceAula()))
                .filter(prenotazione -> email == null || email.equals(prenotazione.getEmailDocente()))
                .sorted(Comparator.comparing(Prenotazione::getInizio))
                .collect(Collectors.toList());
    }

    /**
     * @brief inizio1 < fine2 AND inizio2 < fine1; estremi contigui consentiti.
     *
     * @param inizio1 Estremo iniziale dell’intervallo 1.
     * @param fine1 Estremo finale dell’intervallo 1.
     * @param inizio2 Estremo iniziale dell’intervallo 2.
     * @param fine2 Estremo finale dell’intervallo 2.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean siSovrappongono(
            LocalDateTime inizio1,
            LocalDateTime fine1,
            LocalDateTime inizio2,
            LocalDateTime fine2
    ) {
        return inizio1.isBefore(fine2) && inizio2.isBefore(fine1);
    }

    /**
     * @brief Sovrapposizione con stessa aula OR stesso docente.
     *
     * @param prenotazioni Prenotazioni da controllare.
     * @param codiceAula Codice identificativo dell’aula.
     * @param emailDocente Email identificativa del docente responsabile.
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean haConflitti(
            List<Prenotazione> prenotazioni,
            String codiceAula,
            String emailDocente,
            LocalDateTime inizio,
            LocalDateTime fine
    ) {
        return prenotazioni.stream().anyMatch(prenotazione ->
                (codiceAula.equals(prenotazione.getCodiceAula()) || emailDocente.equals(prenotazione.getEmailDocente()))
                        && siSovrappongono(inizio, fine, prenotazione.getInizio(), prenotazione.getFine()));
    }

    /**
     * @brief Assenza di sovrapposizioni per aula; non controlla il docente.
     *
     * @param prenotazioni Prenotazioni da controllare.
     * @param codiceAula Codice identificativo dell’aula.
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param fine Data e ora di fine dell’intervallo.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean aulaDisponibile(
            List<Prenotazione> prenotazioni,
            String codiceAula,
            LocalDateTime inizio,
            LocalDateTime fine
    ) {
        return prenotazioni.stream().noneMatch(prenotazione -> codiceAula.equals(prenotazione.getCodiceAula())
                && siSovrappongono(inizio, fine, prenotazione.getInizio(), prenotazione.getFine()));
    }

    /**
     * @brief Date a distanza di 7 giorni; termine incluso; almeno due.
     *
     * @param dataInizio Data iniziale della serie.
     * @param dataFineInclusiva Data limite inclusiva della serie.
     * @return Date delle occorrenze, in ordine crescente.
     * @throws OperazioneNonConsentitaException Se la data finale è assente o il periodo è
     * troppo breve.
     *
     */
    private List<LocalDate> generaDateSerie(LocalDate dataInizio, LocalDate dataFineInclusiva) {
        if (dataFineInclusiva == null || ChronoUnit.DAYS.between(dataInizio, dataFineInclusiva) < 7) {
            throw new OperazioneNonConsentitaException("La serie deve comprendere almeno due occorrenze settimanali");
        }

        List<LocalDate> date = new ArrayList<>();
        LocalDate data = dataInizio;
        date.add(data);
        while (ChronoUnit.DAYS.between(data, dataFineInclusiva) >= 7) {
            data = data.plusWeeks(1);
            date.add(data);
        }
        return date;
    }

    /**
     * @brief Vero se inizio non precede adesso + 30 minuti.
     *
     * @param inizio Data e ora di inizio dell’intervallo.
     * @param adesso Riferimento temporale acquisito una sola volta.
     * @return true se la condizione descritta è verificata; false altrimenti.
     *
     */
    private boolean rispettaAnticipoMinimo(LocalDateTime inizio, LocalDateTime adesso) {
        return ChronoUnit.MINUTES.between(adesso, inizio) >= 30;
    }

    private static String generaIdUnico(StatoPrenotaTe stato) {
        String id;
        do {
            id = UUID.randomUUID().toString();
        } while (stato.trovaPrenotazione(id).isPresent() || stato.trovaSerie(id).isPresent());
        return id;
    }

    private static void verificaIntervallo(LocalDateTime inizio, LocalDateTime fine) {
        if (inizio == null || fine == null || !inizio.toLocalDate().equals(fine.toLocalDate())
                || !fine.isAfter(inizio)) {
            throw new OperazioneNonConsentitaException("Serve un intervallo positivo nella stessa giornata");
        }
    }

    private static void verificaRiferimentiAttivi(StatoPrenotaTe stato, String codice, String email) {
        if (!stato.trovaAula(codice).filter(Aula::isAttiva).isPresent()) {
            throw new OperazioneNonConsentitaException("Aula inesistente o inattiva");
        }
        if (!stato.trovaDocente(email).filter(Docente::isAttivo).isPresent()) {
            throw new OperazioneNonConsentitaException("Docente inesistente o inattivo");
        }
    }

    private void verificaPrenotabile(Prenotazione prenotazione, List<Prenotazione> esistenti, LocalDateTime adesso) {
        if (!rispettaAnticipoMinimo(prenotazione.getInizio(), adesso)) {
            throw new OperazioneNonConsentitaException("Servono almeno 30 minuti di anticipo per prenotare");
        }
        if (haConflitti(esistenti, prenotazione.getCodiceAula(), prenotazione.getEmailDocente(),
                prenotazione.getInizio(), prenotazione.getFine())) {
            throw new OperazioneNonConsentitaException("Aula o docente già impegnati nell’intervallo richiesto");
        }
    }

    private static Prenotazione richiediPrenotazione(StatoPrenotaTe stato, String id) {
        return stato.trovaPrenotazione(id)
                .orElseThrow(() -> new OperazioneNonConsentitaException("Prenotazione inesistente"));
    }

    private static List<Prenotazione> occorrenzeDaSelezionata(StatoPrenotaTe stato, String id) {
        Prenotazione selezionata = richiediPrenotazione(stato, id);
        String idSerie = selezionata.getIdSerie();
        if (idSerie == null) {
            throw new OperazioneNonConsentitaException("La prenotazione selezionata non appartiene a una serie");
        }
        return stato.getPrenotazioni().stream()
                .filter(prenotazione -> idSerie.equals(prenotazione.getIdSerie())
                        && !prenotazione.getInizio().isBefore(selezionata.getInizio()))
                .collect(Collectors.toList());
    }

    private static void verificaCapienzaMinima(Integer capienzaMinima) {
        if (capienzaMinima != null && capienzaMinima < 0) {
            throw new OperazioneNonConsentitaException("La capienza minima non può essere negativa");
        }
    }

    private List<Aula> cercaAuleLibere(LocalDateTime inizio, LocalDateTime fine,
            List<LocalDate> date, Integer capienzaMinima) {
        StatoPrenotaTe snapshot = gestoreStato.snapshot();
        List<Prenotazione> prenotazioni = snapshot.getPrenotazioni();
        return snapshot.getAule().stream()
                .filter(Aula::isAttiva)
                .filter(aula -> capienzaMinima == null || aula.getCapienza() >= capienzaMinima)
                .filter(aula -> date.stream().allMatch(data -> aulaDisponibile(prenotazioni, aula.getCodice(),
                        data.atTime(inizio.toLocalTime()), data.atTime(fine.toLocalTime()))))
                .sorted(Comparator.comparingInt(Aula::getCapienza))
                .collect(Collectors.toList());
    }
}
