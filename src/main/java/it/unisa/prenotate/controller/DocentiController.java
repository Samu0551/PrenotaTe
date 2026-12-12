package it.unisa.prenotate.controller;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.service.GestioneDocenti;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

/**
 * @brief Gestisce sezione docenti e dialoghi.
 *
 * @invariant Nessuna regola business duplicata, nessun accesso a StatoPrenotaTe. Conversioni GUI e
 * gestione errori; conserva input e filtri dopo errore, mantiene filtri dopo modifica riuscita,
 * reset al cambio sezione. Gli elementi FXML sono associati alla vista della sezione.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 */
public class DocentiController {

    private final GestioneDocenti gestioneDocenti;
    @FXML
    private TableView<Docente> tabellaDocenti;
    @FXML
    private TextField filtroNome;
    @FXML
    private TextField filtroCognome;
    @FXML
    private TextField filtroEmail;

    /**
     * @brief Inietta i servizi non nulli.
     *
     * @param gestioneDocenti Servizio applicativo dei docenti, non nullo.
     * @pre Il servizio deve essere non nullo.
     * @throws NullPointerException Se il servizio è nullo.
     *
     */
    public DocentiController(GestioneDocenti gestioneDocenti) {
        this.gestioneDocenti = Objects.requireNonNull(gestioneDocenti, "Servizio docenti obbligatorio");
    }

    /**
     * @brief Configura colonne, eventuali selettori e carica dati.
     *
     *
     */
    @FXML
    private void initialize() {
        tabellaDocenti.setItems(FXCollections.observableArrayList());
        tabellaDocenti.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabellaDocenti.getColumns().setAll(Arrays.asList(
                colonna("Cognome", Docente::getCognome),
                colonna("Nome", Docente::getNome),
                colonna("Email", Docente::getEmail)));
        tabellaDocenti.setPlaceholder(new Label("Nessun docente attivo corrisponde ai filtri."));
        aggiornaTabella();
    }

    /**
     * @brief Apre il modulo di registrazione e mantiene gli input dopo un errore.
     *
     *
     */
    @FXML
    private void registraDocente() {
        apriDialogoDati(null);
    }

    /**
     * @brief Richiede un docente selezionato e apre il modulo con i suoi dati.
     *
     *
     */
    @FXML
    private void modificaDocente() {
        Docente selezionato = richiediSelezione();
        if (selezionato != null) {
            apriDialogoDati(selezionato);
        }
    }

    /**
     * @brief Richiede selezione e conferma prima della disattivazione.
     *
     *
     */
    @FXML
    private void eliminaDocente() {
        Docente selezionato = richiediSelezione();
        if (selezionato == null) {
            return;
        }
        Window proprietario = finestra();
        if (conferma(proprietario, "Disattiva docente", datiDocente(selezionato))
                && esegui(proprietario, () -> gestioneDocenti.eliminaDocente(selezionato.getEmail()))) {
            dopoSalvataggio("Docente disattivato.");
        }
    }

    /**
     * @brief Applica congiuntamente i filtri correnti e segnala eventuali errori.
     *
     *
     */
    @FXML
    private void cercaDocenti() {
        esegui(finestra(), this::aggiornaTabella);
    }

    /**
     * @brief Azzera filtri e ricarica tabella.
     *
     *
     */
    @FXML
    private void azzeraFiltri() {
        filtroNome.clear();
        filtroCognome.clear();
        filtroEmail.clear();
        cercaDocenti();
    }

    /**
     * @brief Cerca per email esatta un docente inattivo e richiede conferma prima di riattivarlo.
     *
     *
     */
    @FXML
    private void riattivaDocente() {
        TextField email = new TextField();
        email.setPromptText("Email istituzionale");
        GridPane modulo = modulo();
        aggiungiCampo(modulo, 0, "Email", email);
        ButtonType cerca = new ButtonType("Cerca", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialogo = dialogo("Riattiva docente", modulo, cerca);
        dialogo.getDialogPane().lookupButton(cerca).addEventFilter(ActionEvent.ACTION, evento -> {
            Window proprietario = dialogo.getDialogPane().getScene().getWindow();
            if (!esegui(proprietario, () -> {
                Docente inattivo = gestioneDocenti.trovaDocenteDaRiattivare(email.getText());
                if (conferma(proprietario, "Conferma riattivazione", datiDocente(inattivo))) {
                    gestioneDocenti.riattivaDocente(inattivo.getEmail());
                } else {
                    evento.consume();
                }
            })) {
                evento.consume();
            }
        });
        if (dialogo.showAndWait().filter(cerca::equals).isPresent()) {
            dopoSalvataggio("Docente riattivato.");
        }
    }

    /**
     * @brief Sostituisce i risultati solo dopo la ricerca riuscita; conserva i filtri.
     *
     *
     */
    private void aggiornaTabella() {
        tabellaDocenti.getItems().setAll(gestioneDocenti.cercaDocenti(
                filtroFacoltativo(filtroNome), filtroFacoltativo(filtroCognome), filtroFacoltativo(filtroEmail)));
    }

    private static TableColumn<Docente, String> colonna(String titolo, Function<Docente, String> valore) {
        TableColumn<Docente, String> colonna = new TableColumn<>(titolo);
        colonna.setCellValueFactory(cella -> new ReadOnlyStringWrapper(valore.apply(cella.getValue())));
        colonna.setSortable(false);
        return colonna;
    }

    private void apriDialogoDati(Docente docente) {
        TextField nome = new TextField();
        TextField cognome = new TextField();
        TextField email = new TextField();
        if (docente != null) {
            nome.setText(docente.getNome());
            cognome.setText(docente.getCognome());
            email.setText(docente.getEmail());
        }
        GridPane modulo = modulo();
        aggiungiCampo(modulo, 0, "Nome", nome);
        aggiungiCampo(modulo, 1, "Cognome", cognome);
        aggiungiCampo(modulo, 2, "Email", email);

        ButtonType salva = new ButtonType("Salva", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialogo = dialogo(docente == null ? "Registra docente" : "Modifica docente", modulo, salva);
        dialogo.getDialogPane().lookupButton(salva).addEventFilter(ActionEvent.ACTION, evento -> {
            Window proprietario = dialogo.getDialogPane().getScene().getWindow();
            if (!esegui(proprietario, () -> {
                if (docente == null) {
                    gestioneDocenti.registraDocente(nome.getText(), cognome.getText(), email.getText());
                } else {
                    gestioneDocenti.modificaDocente(docente.getEmail(), nome.getText(), cognome.getText(),
                            email.getText());
                }
            })) {
                evento.consume();
            }
        });
        if (dialogo.showAndWait().filter(salva::equals).isPresent()) {
            dopoSalvataggio(docente == null ? "Docente registrato." : "Dati del docente aggiornati.");
        }
    }

    private void dopoSalvataggio(String messaggio) {
        if (esegui(finestra(), this::aggiornaTabella)) {
            mostraAvviso(finestra(), Alert.AlertType.INFORMATION, "Docenti", messaggio);
        } else {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Docenti",
                    messaggio + " La tabella non è stata aggiornata. Controlla i filtri e ripeti la ricerca.");
        }
    }

    private Docente richiediSelezione() {
        Docente docente = tabellaDocenti.getSelectionModel().getSelectedItem();
        if (docente == null) {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Docenti", "Seleziona un docente nella tabella.");
        }
        return docente;
    }

    private Dialog<ButtonType> dialogo(String titolo, GridPane modulo, ButtonType azione) {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.initOwner(finestra());
        dialogo.setTitle(titolo);
        dialogo.getDialogPane().setContent(modulo);
        dialogo.getDialogPane().getButtonTypes().setAll(azione,
                new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE));
        return dialogo;
    }

    private static GridPane modulo() {
        GridPane modulo = new GridPane();
        modulo.setHgap(12);
        modulo.setVgap(10);
        return modulo;
    }

    private static void aggiungiCampo(GridPane modulo, int riga, String nomeCampo, TextField campo) {
        Label etichetta = new Label(nomeCampo);
        etichetta.setLabelFor(campo);
        campo.setPrefColumnCount(24);
        modulo.addRow(riga, etichetta, campo);
    }

    private static boolean esegui(Window proprietario, Runnable operazione) {
        try {
            operazione.run();
            return true;
        } catch (OperazioneNonConsentitaException errore) {
            mostraAvviso(proprietario, Alert.AlertType.WARNING, "Operazione non consentita", errore.getMessage());
        } catch (PersistenzaException errore) {
            mostraAvviso(proprietario, Alert.AlertType.ERROR, "Errore di salvataggio", errore.getMessage());
        }
        return false;
    }

    private static boolean conferma(Window proprietario, String titolo, String messaggio) {
        ButtonType conferma = new ButtonType("Conferma", ButtonBar.ButtonData.OK_DONE);
        ButtonType annulla = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert avviso = new Alert(Alert.AlertType.CONFIRMATION, messaggio, conferma, annulla);
        avviso.initOwner(proprietario);
        avviso.setTitle(titolo);
        avviso.setHeaderText(titolo);
        return avviso.showAndWait().filter(conferma::equals).isPresent();
    }

    private static void mostraAvviso(Window proprietario, Alert.AlertType tipo, String titolo, String messaggio) {
        Alert avviso = new Alert(tipo, messaggio, ButtonType.OK);
        avviso.initOwner(proprietario);
        avviso.setTitle(titolo);
        avviso.setHeaderText(null);
        avviso.showAndWait();
    }

    private static String datiDocente(Docente docente) {
        return docente.getNome() + " " + docente.getCognome() + "\n" + docente.getEmail();
    }

    private static String filtroFacoltativo(TextField campo) {
        String valore = campo.getText();
        return valore.isEmpty() ? null : valore;
    }

    private Window finestra() {
        return tabellaDocenti.getScene().getWindow();
    }
}
