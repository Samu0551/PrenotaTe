package it.unisa.prenotate.controller;

import it.unisa.prenotate.common.EsitoCancellazioneSerie;
import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.service.GestioneAule;
import it.unisa.prenotate.service.GestioneDocenti;
import it.unisa.prenotate.service.GestionePrenotazioni;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

/**
 * @brief Gestisce sezione prenotazioni e dialoghi.
 *
 * @invariant Nessuna regola business duplicata, nessun accesso a StatoPrenotaTe. Conversioni GUI e
 * gestione errori; conserva input e filtri dopo errore, mantiene filtri dopo modifica riuscita,
 * reset al cambio sezione. Gli elementi FXML sono associati alla vista della sezione.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 */
public class PrenotazioniController {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final GestionePrenotazioni gestionePrenotazioni;
    private final GestioneDocenti gestioneDocenti;
    private final GestioneAule gestioneAule;
    @FXML
    private TableView<Prenotazione> tabellaPrenotazioni;
    @FXML
    private ComboBox<Aula> filtroAula;
    @FXML
    private ComboBox<Docente> filtroDocente;

    /**
     * @brief Inietta i servizi non nulli.
     *
     * @param gestionePrenotazioni Servizio applicativo delle prenotazioni, non nullo.
     * @param gestioneDocenti Servizio applicativo dei docenti, non nullo.
     * @param gestioneAule Servizio applicativo delle aule, non nullo.
     * @pre Tutte le dipendenze devono essere non nulle.
     * @throws NullPointerException Se un servizio è nullo.
     *
     */
    public PrenotazioniController(
            GestionePrenotazioni gestionePrenotazioni,
            GestioneDocenti gestioneDocenti,
            GestioneAule gestioneAule
    ) {
        this.gestionePrenotazioni = Objects.requireNonNull(gestionePrenotazioni, "Servizio prenotazioni obbligatorio");
        this.gestioneDocenti = Objects.requireNonNull(gestioneDocenti, "Servizio docenti obbligatorio");
        this.gestioneAule = Objects.requireNonNull(gestioneAule, "Servizio aule obbligatorio");
    }

    /**
     * @brief Configura colonne, eventuali selettori e carica dati.
     *
     *
     */
    @FXML
    private void initialize() {
        configuraSelettore(filtroAula, PrenotazioniController::descriviAula);
        configuraSelettore(filtroDocente, PrenotazioniController::descriviDocente);
        filtroAula.getItems().setAll(gestioneAule.cercaAule(null, null, null));
        filtroDocente.getItems().setAll(gestioneDocenti.cercaDocenti(null, null, null));

        tabellaPrenotazioni.setItems(FXCollections.observableArrayList());
        tabellaPrenotazioni.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tabellaPrenotazioni.getColumns().setAll(Arrays.asList(
                colonna("Inizio", 135, prenotazione -> formatta(prenotazione.getInizio())),
                colonna("Fine", 135, prenotazione -> formatta(prenotazione.getFine())),
                colonna("Aula", 155, this::aulaPrenotata),
                colonna("Docente", 210, this::docenteResponsabile),
                colonna("Tipo attività", 115, Prenotazione::getTipoAttivita),
                colonna("Denominazione", 160, Prenotazione::getDenominazione),
                colonna("Ricorrenza", 105, prenotazione -> prenotazione.getIdSerie() != null ? "Settimanale" : "Singola")));
        tabellaPrenotazioni.setPlaceholder(new Label("Nessuna prenotazione in corso o futura corrisponde ai filtri."));
        aggiornaTabella();
    }

    /**
     * @brief Apre il modulo per registrare una prenotazione singola.
     *
     *
     */
    @FXML
    private void registraSingola() {
        apriRegistrazione(false);
    }

    /**
     * @brief Apre il modulo per registrare una serie settimanale con termine inclusivo.
     *
     *
     */
    @FXML
    private void registraSerie() {
        apriRegistrazione(true);
    }

    /**
     * @brief Cerca aule disponibili sull’intervallo singolo o settimanale richiesto.
     *
     *
     */
    @FXML
    private void cercaAuleDisponibili() {
        GridPane modulo = modulo();
        DatePicker giorno = selettoreData();
        TextField oraInizio = campoOrario();
        TextField oraFine = campoOrario();
        DatePicker termine = selettoreData();
        TextField capienza = new TextField();
        CheckBox settimanale = new CheckBox("Serie settimanale");
        termine.disableProperty().bind(settimanale.selectedProperty().not());
        aggiungiCampo(modulo, 0, "Data", giorno);
        aggiungiCampo(modulo, 1, "Ora di inizio", oraInizio);
        aggiungiCampo(modulo, 2, "Ora di fine", oraFine);
        aggiungiCampo(modulo, 3, "Capienza minima (facoltativa)", capienza);
        modulo.add(settimanale, 1, 4);
        aggiungiCampo(modulo, 5, "Termine inclusivo", termine);

        ListView<Aula> risultati = new ListView<>();
        risultati.setPrefHeight(145);
        risultati.setPlaceholder(new Label("Esegui una ricerca per vedere le aule disponibili."));
        risultati.setCellFactory(lista -> cella(PrenotazioniController::descriviDisponibilita));
        ButtonType cerca = new ButtonType("Cerca", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialogo = dialogo("Cerca aule disponibili", new VBox(12, modulo, risultati), cerca,
                new ButtonType("Chiudi", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialogo.getDialogPane().lookupButton(cerca).addEventFilter(ActionEvent.ACTION, evento -> {
            evento.consume();
            esegui(finestra(dialogo), () -> {
                LocalDate data = leggiData(giorno);
                LocalDateTime inizio = leggiOrario(data, oraInizio);
                LocalDateTime fine = leggiOrario(data, oraFine);
                String testoCapienza = capienza.getText();
                Integer minimo = testoCapienza.isEmpty() ? null : Integer.valueOf(testoCapienza.trim());
                List<Aula> aule = settimanale.isSelected()
                        ? gestionePrenotazioni.cercaAuleDisponibiliSerie(inizio, fine, leggiData(termine), minimo)
                        : gestionePrenotazioni.cercaAuleDisponibili(inizio, fine, minimo);
                risultati.getItems().setAll(aule);
                risultati.setPlaceholder(new Label("Nessuna aula disponibile con questi criteri."));
            });
        });
        dialogo.showAndWait();
    }

    /**
     * @brief Richiede selezione e conferma prima di cancellare una prenotazione.
     *
     *
     */
    @FXML
    private void cancellaSingola() {
        Prenotazione selezionata = richiediSelezione();
        if (selezionata == null) {
            return;
        }
        if (conferma("Cancella prenotazione", descriviPrenotazione(selezionata))
                && esegui(finestra(), () -> gestionePrenotazioni.cancellaSingola(selezionata.getId()))) {
            dopoSalvataggio("Prenotazione cancellata.");
        }
    }

    /**
     * @brief Richiede conferma e presenta l’esito distinto per occorrenze cancellate e mantenute.
     *
     *
     */
    @FXML
    private void cancellaDaOccorrenza() {
        Prenotazione selezionata = richiediSelezione();
        if (selezionata == null) {
            return;
        }
        if (selezionata.getIdSerie() == null) {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Cancellazione serie",
                    "Seleziona un’occorrenza di una serie settimanale.");
            return;
        }
        if (conferma("Cancella da questa occorrenza", descriviPrenotazione(selezionata))) {
            EsitoCancellazioneSerie esito;
            try {
                esito = gestionePrenotazioni.cancellaDaOccorrenza(selezionata.getId());
            } catch (OperazioneNonConsentitaException errore) {
                mostraAvviso(finestra(), Alert.AlertType.WARNING, "Operazione non consentita", errore.getMessage());
                return;
            } catch (PersistenzaException errore) {
                mostraAvviso(finestra(), Alert.AlertType.ERROR, "Errore di salvataggio", errore.getMessage());
                return;
            }
            if (!esito.getCancellate().isEmpty()) {
                esegui(finestra(), this::aggiornaTabella);
            }
            mostraEsitoCancellazione(esito);
        }
    }

    /**
     * @brief Aggiorna l’elenco con i filtri combinati correnti.
     *
     *
     */
    @FXML
    private void cercaPrenotazioni() {
        esegui(finestra(), this::aggiornaTabella);
    }

    /**
     * @brief Azzera filtri e ricarica tabella.
     *
     *
     */
    @FXML
    private void azzeraFiltri() {
        filtroAula.setValue(null);
        filtroDocente.setValue(null);
        cercaPrenotazioni();
    }

    /**
     * @brief Invoca ricerca con filtri correnti e aggiorna ObservableList.
     *
     *
     */
    private void aggiornaTabella() {
        Aula aula = filtroAula.getValue();
        Docente docente = filtroDocente.getValue();
        List<Prenotazione> risultati = gestionePrenotazioni.cercaPrenotazioni(
                aula == null ? null : aula.getCodice(), docente == null ? null : docente.getEmail());
        tabellaPrenotazioni.getItems().setAll(risultati);
    }

    /**
     * @brief Presenta cancellate e mantenute.
     *
     * @param esito Risultato da presentare all’utente.
     *
     */
    private void mostraEsitoCancellazione(EsitoCancellazioneSerie esito) {
        String esiti = "Cancellate\n" + formattaElenco(esito.getCancellate())
                + "\n\nMantenute\n" + formattaElenco(esito.getMantenute());
        TextArea riepilogo = new TextArea(esiti);
        riepilogo.setEditable(false);
        riepilogo.setWrapText(true);
        riepilogo.setPrefRowCount(10);
        Alert avviso = new Alert(Alert.AlertType.INFORMATION, "", ButtonType.OK);
        avviso.initOwner(finestra());
        avviso.setTitle("Esito cancellazione serie");
        avviso.setHeaderText(esito.getCancellate().isEmpty()
                ? "Nessuna occorrenza cancellata" : "Occorrenze della serie");
        avviso.getDialogPane().setContent(riepilogo);
        avviso.showAndWait();
    }

    private void apriRegistrazione(boolean serie) {
        ComboBox<Aula> aula = new ComboBox<>();
        ComboBox<Docente> docente = new ComboBox<>();
        configuraSelettore(aula, PrenotazioniController::descriviAula);
        configuraSelettore(docente, PrenotazioniController::descriviDocente);
        aula.getItems().setAll(gestioneAule.cercaAule(null, null, null));
        docente.getItems().setAll(gestioneDocenti.cercaDocenti(null, null, null));
        TextField tipo = new TextField();
        TextField denominazione = new TextField();
        DatePicker giorno = selettoreData();
        TextField oraInizio = campoOrario();
        TextField oraFine = campoOrario();
        DatePicker termine = selettoreData();

        GridPane modulo = modulo();
        aggiungiCampo(modulo, 0, "Aula", aula);
        aggiungiCampo(modulo, 1, "Docente", docente);
        aggiungiCampo(modulo, 2, "Tipo attività", tipo);
        aggiungiCampo(modulo, 3, "Denominazione", denominazione);
        aggiungiCampo(modulo, 4, "Data", giorno);
        aggiungiCampo(modulo, 5, "Ora di inizio", oraInizio);
        aggiungiCampo(modulo, 6, "Ora di fine", oraFine);
        if (serie) {
            aggiungiCampo(modulo, 7, "Termine inclusivo", termine);
        }

        ButtonType salva = new ButtonType("Salva", ButtonBar.ButtonData.OK_DONE);
        ButtonType annulla = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<ButtonType> dialogo = dialogo(serie ? "Registra serie settimanale" : "Registra prenotazione",
                modulo, salva, annulla);
        dialogo.getDialogPane().lookupButton(salva).addEventFilter(ActionEvent.ACTION, evento -> {
            Window proprietario = finestra(dialogo);
            Aula sceltaAula = aula.getValue();
            Docente sceltoDocente = docente.getValue();
            if (sceltaAula == null || sceltoDocente == null) {
                mostraAvviso(proprietario, Alert.AlertType.WARNING, "Dati obbligatori", "Seleziona un’aula e un docente.");
                evento.consume();
                return;
            }
            if (!esegui(proprietario, () -> {
                LocalDate data = leggiData(giorno);
                LocalDateTime inizio = leggiOrario(data, oraInizio);
                LocalDateTime fine = leggiOrario(data, oraFine);
                if (serie) {
                    gestionePrenotazioni.registraSerie(sceltaAula.getCodice(), sceltoDocente.getEmail(),
                            tipo.getText(), denominazione.getText(), inizio, fine, leggiData(termine));
                } else {
                    gestionePrenotazioni.registraSingola(sceltaAula.getCodice(), sceltoDocente.getEmail(),
                            tipo.getText(), denominazione.getText(), inizio, fine);
                }
            })) {
                evento.consume();
            }
        });
        if (dialogo.showAndWait().filter(salva::equals).isPresent()) {
            dopoSalvataggio(serie ? "Serie registrata." : "Prenotazione registrata.");
        }
    }

    private static TableColumn<Prenotazione, String> colonna(
            String titolo, double larghezza, Function<Prenotazione, String> valore) {
        TableColumn<Prenotazione, String> colonna = new TableColumn<>(titolo);
        colonna.setPrefWidth(larghezza);
        colonna.setCellValueFactory(cella -> new ReadOnlyStringWrapper(valore.apply(cella.getValue())));
        colonna.setSortable(false);
        return colonna;
    }

    private static <T> void configuraSelettore(ComboBox<T> selettore, Function<T, String> descrizione) {
        selettore.setCellFactory(lista -> cella(descrizione));
        selettore.setButtonCell(cella(descrizione));
    }

    private static <T> ListCell<T> cella(Function<T, String> descrizione) {
        return new ListCell<T>() {
            @Override
            protected void updateItem(T elemento, boolean vuota) {
                super.updateItem(elemento, vuota);
                setText(vuota || elemento == null ? null : descrizione.apply(elemento));
            }
        };
    }

    private static String descriviAula(Aula aula) {
        return aula.getCodice() + " — " + aula.getNome();
    }

    private static String descriviDisponibilita(Aula aula) {
        return descriviAula(aula) + " · " + aula.getCapienza() + " posti";
    }

    private static String descriviDocente(Docente docente) {
        return docente.getCognome() + " " + docente.getNome() + " (" + docente.getEmail() + ")";
    }

    private String aulaPrenotata(Prenotazione prenotazione) {
        String codice = prenotazione.getCodiceAula();
        return filtroAula.getItems().stream().filter(aula -> codice.equals(aula.getCodice())).findFirst()
                .map(PrenotazioniController::descriviAula).orElse(codice);
    }

    private String docenteResponsabile(Prenotazione prenotazione) {
        String email = prenotazione.getEmailDocente();
        return filtroDocente.getItems().stream().filter(docente -> email.equals(docente.getEmail())).findFirst()
                .map(PrenotazioniController::descriviDocente).orElse(email);
    }

    private Prenotazione richiediSelezione() {
        Prenotazione selezionata = tabellaPrenotazioni.getSelectionModel().getSelectedItem();
        if (selezionata == null) {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Prenotazioni", "Seleziona una prenotazione nella tabella.");
        }
        return selezionata;
    }

    private String descriviPrenotazione(Prenotazione prenotazione) {
        return prenotazione.getDenominazione() + "\n" + formatta(prenotazione.getInizio())
                + "\n" + aulaPrenotata(prenotazione) + "\n" + docenteResponsabile(prenotazione);
    }

    private static String formattaElenco(List<LocalDateTime> orari) {
        return orari.isEmpty() ? "Nessuna" : orari.stream().sorted()
                .map(PrenotazioniController::formatta).collect(Collectors.joining("\n"));
    }

    private static String formatta(LocalDateTime istante) {
        return FORMATO_DATA.format(istante.toLocalDate()) + " " + istante.toLocalTime();
    }

    private void dopoSalvataggio(String messaggio) {
        if (esegui(finestra(), this::aggiornaTabella)) {
            mostraAvviso(finestra(), Alert.AlertType.INFORMATION, "Prenotazioni", messaggio);
        } else {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Prenotazioni",
                    messaggio + " La tabella non è stata aggiornata. Ripeti la ricerca.");
        }
    }

    private static DatePicker selettoreData() {
        DatePicker data = new DatePicker();
        data.setPromptText("gg/mm/aaaa");
        data.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate valore) {
                return valore == null ? "" : FORMATO_DATA.format(valore);
            }

            @Override
            public LocalDate fromString(String testo) {
                return testo == null || testo.trim().isEmpty() ? null : LocalDate.parse(testo.trim(), FORMATO_DATA);
            }
        });
        return data;
    }

    private static LocalDate leggiData(DatePicker campo) {
        return LocalDate.parse(campo.getEditor().getText().trim(), FORMATO_DATA);
    }

    private static LocalDateTime leggiOrario(LocalDate giorno, TextField campo) {
        return giorno.atTime(LocalTime.parse(campo.getText().trim()));
    }

    private static TextField campoOrario() {
        TextField orario = new TextField();
        orario.setPromptText("HH:mm");
        return orario;
    }

    private static GridPane modulo() {
        GridPane modulo = new GridPane();
        modulo.setHgap(12);
        modulo.setVgap(10);
        return modulo;
    }

    private static void aggiungiCampo(GridPane modulo, int riga, String nomeCampo, Node campo) {
        Label etichetta = new Label(nomeCampo);
        etichetta.setLabelFor(campo);
        modulo.addRow(riga, etichetta, campo);
    }

    private Dialog<ButtonType> dialogo(String titolo, Node contenuto, ButtonType azione, ButtonType chiusura) {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.initOwner(finestra());
        dialogo.setTitle(titolo);
        dialogo.getDialogPane().setContent(contenuto);
        dialogo.getDialogPane().getButtonTypes().setAll(azione, chiusura);
        return dialogo;
    }

    private boolean conferma(String titolo, String messaggio) {
        ButtonType conferma = new ButtonType("Conferma", ButtonBar.ButtonData.OK_DONE);
        ButtonType annulla = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert avviso = new Alert(Alert.AlertType.CONFIRMATION, messaggio, conferma, annulla);
        avviso.initOwner(finestra());
        avviso.setTitle(titolo);
        avviso.setHeaderText(titolo);
        return avviso.showAndWait().filter(conferma::equals).isPresent();
    }

    private static boolean esegui(Window proprietario, Runnable operazione) {
        try {
            operazione.run();
            return true;
        } catch (DateTimeParseException errore) {
            mostraAvviso(proprietario, Alert.AlertType.WARNING, "Data o orario non valido",
                    "Usa gg/mm/aaaa per le date e HH:mm per gli orari.");
        } catch (NumberFormatException errore) {
            mostraAvviso(proprietario, Alert.AlertType.WARNING, "Capienza non valida",
                    "Inserisci un numero intero per la capienza minima.");
        } catch (OperazioneNonConsentitaException errore) {
            mostraAvviso(proprietario, Alert.AlertType.WARNING, "Operazione non consentita", errore.getMessage());
        } catch (PersistenzaException errore) {
            mostraAvviso(proprietario, Alert.AlertType.ERROR, "Errore di salvataggio", errore.getMessage());
        }
        return false;
    }

    private static void mostraAvviso(Window proprietario, Alert.AlertType tipo, String titolo, String messaggio) {
        Alert avviso = new Alert(tipo, messaggio, ButtonType.OK);
        avviso.initOwner(proprietario);
        avviso.setTitle(titolo);
        avviso.setHeaderText(null);
        avviso.showAndWait();
    }

    private Window finestra() {
        return tabellaPrenotazioni.getScene().getWindow();
    }

    private static Window finestra(Dialog<?> dialogo) {
        return dialogo.getDialogPane().getScene().getWindow();
    }
}
