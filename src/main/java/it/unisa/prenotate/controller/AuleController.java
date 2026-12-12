package it.unisa.prenotate.controller;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.service.GestioneAule;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyIntegerWrapper;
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
 * @brief Gestisce sezione aule e dialoghi.
 *
 * @invariant Nessuna regola business duplicata, nessun accesso a StatoPrenotaTe. Conversioni GUI e
 * gestione errori; conserva input e filtri dopo errore, mantiene filtri dopo modifica riuscita,
 * reset al cambio sezione. Gli elementi FXML sono associati alla vista della sezione.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 */
public class AuleController {

    private final GestioneAule gestioneAule;
    @FXML
    private TableView<Aula> tabellaAule;
    @FXML
    private TextField filtroNome;
    @FXML
    private TextField filtroCodice;
    @FXML
    private TextField filtroCapienza;

    /**
     * @brief Inietta i servizi non nulli.
     *
     * @param gestioneAule Servizio applicativo dei aule, non nullo.
     * @pre Il servizio deve essere non nullo.
     * @throws NullPointerException Se il servizio è nullo.
     *
     */
    public AuleController(GestioneAule gestioneAule) {
        this.gestioneAule = Objects.requireNonNull(gestioneAule, "Servizio aule obbligatorio");
    }

    /**
     * @brief Configura colonne, eventuali selettori e carica dati.
     *
     *
     */
    @FXML
    private void initialize() {
        tabellaAule.setItems(FXCollections.observableArrayList());
        tabellaAule.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabellaAule.getColumns().setAll(Arrays.asList(
                colonna("Codice", Aula::getCodice),
                colonna("Nome", Aula::getNome),
                colonna("Edificio", Aula::getEdificio),
                colonna("Piano", Aula::getPiano),
                colonnaCapienza()));
        tabellaAule.setPlaceholder(new Label("Nessuna aula attiva corrisponde ai filtri."));
        aggiornaTabella();
    }

    /**
     * @brief Apre il modulo di registrazione e mantiene gli input dopo un errore.
     *
     *
     */
    @FXML
    private void registraAula() {
        apriDialogoDati(null);
    }

    /**
     * @brief Richiede un’aula selezionata e apre il modulo con i suoi dati.
     *
     *
     */
    @FXML
    private void modificaAula() {
        Aula selezionata = richiediSelezione();
        if (selezionata != null) {
            apriDialogoDati(selezionata);
        }
    }

    /**
     * @brief Richiede selezione e conferma prima della disattivazione.
     *
     *
     */
    @FXML
    private void eliminaAula() {
        Aula selezionata = richiediSelezione();
        if (selezionata == null) {
            return;
        }
        Window proprietario = finestra();
        if (conferma(proprietario, "Disattiva aula", datiAula(selezionata))
                && esegui(proprietario, () -> gestioneAule.eliminaAula(selezionata.getCodice()))) {
            dopoSalvataggio("Aula disattivata.");
        }
    }

    /**
     * @brief Applica congiuntamente i filtri correnti e segnala eventuali errori.
     *
     *
     */
    @FXML
    private void cercaAule() {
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
        filtroCodice.clear();
        filtroCapienza.clear();
        cercaAule();
    }

    /**
     * @brief Cerca per codice esatto un’aula inattiva e richiede conferma prima di riattivarla.
     *
     *
     */
    @FXML
    private void riattivaAula() {
        TextField codice = new TextField();
        codice.setPromptText("Codice aula");
        GridPane modulo = modulo();
        aggiungiCampo(modulo, 0, "Codice", codice);
        ButtonType cerca = new ButtonType("Cerca", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialogo = dialogo("Riattiva aula", modulo, cerca);
        dialogo.getDialogPane().lookupButton(cerca).addEventFilter(ActionEvent.ACTION, evento -> {
            Window proprietario = dialogo.getDialogPane().getScene().getWindow();
            if (!esegui(proprietario, () -> {
                Aula inattiva = gestioneAule.trovaAulaDaRiattivare(codice.getText());
                if (conferma(proprietario, "Conferma riattivazione", datiAula(inattiva))) {
                    gestioneAule.riattivaAula(inattiva.getCodice());
                } else {
                    evento.consume();
                }
            })) {
                evento.consume();
            }
        });
        if (dialogo.showAndWait().filter(cerca::equals).isPresent()) {
            dopoSalvataggio("Aula riattivata.");
        }
    }

    /**
     * @brief Sostituisce i risultati solo dopo la ricerca riuscita; conserva i filtri.
     *
     *
     */
    private void aggiornaTabella() {
        String filtro = filtroFacoltativo(filtroCapienza);
        Integer minimo = filtro == null ? null : Integer.valueOf(filtro.trim());
        tabellaAule.getItems().setAll(gestioneAule.cercaAule(
                filtroFacoltativo(filtroNome), filtroFacoltativo(filtroCodice), minimo));
    }

    private static TableColumn<Aula, String> colonna(String titolo, Function<Aula, String> valore) {
        TableColumn<Aula, String> colonna = new TableColumn<>(titolo);
        colonna.setCellValueFactory(cella -> new ReadOnlyStringWrapper(valore.apply(cella.getValue())));
        colonna.setSortable(false);
        return colonna;
    }

    private static TableColumn<Aula, Number> colonnaCapienza() {
        TableColumn<Aula, Number> colonna = new TableColumn<>("Capienza");
        colonna.setCellValueFactory(cella -> new ReadOnlyIntegerWrapper(cella.getValue().getCapienza()));
        colonna.setSortable(false);
        return colonna;
    }

    private void apriDialogoDati(Aula aula) {
        TextField codice = new TextField();
        TextField nome = new TextField();
        TextField edificio = new TextField();
        TextField piano = new TextField();
        TextField capienza = new TextField();
        if (aula != null) {
            codice.setText(aula.getCodice());
            nome.setText(aula.getNome());
            edificio.setText(aula.getEdificio());
            piano.setText(aula.getPiano());
            capienza.setText(Integer.toString(aula.getCapienza()));
        }
        GridPane modulo = modulo();
        aggiungiCampo(modulo, 0, "Codice", codice);
        aggiungiCampo(modulo, 1, "Nome", nome);
        aggiungiCampo(modulo, 2, "Edificio", edificio);
        aggiungiCampo(modulo, 3, "Piano", piano);
        aggiungiCampo(modulo, 4, "Capienza", capienza);

        ButtonType salva = new ButtonType("Salva", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialogo = dialogo(aula == null ? "Registra aula" : "Modifica aula", modulo, salva);
        dialogo.getDialogPane().lookupButton(salva).addEventFilter(ActionEvent.ACTION, evento -> {
            Window proprietario = dialogo.getDialogPane().getScene().getWindow();
            if (!esegui(proprietario, () -> {
                int posti = Integer.parseInt(capienza.getText().trim());
                if (aula == null) {
                    gestioneAule.registraAula(codice.getText(), nome.getText(), edificio.getText(), piano.getText(), posti);
                } else {
                    gestioneAule.modificaAula(aula.getCodice(), codice.getText(), nome.getText(),
                            edificio.getText(), piano.getText(), posti);
                }
            })) {
                evento.consume();
            }
        });
        if (dialogo.showAndWait().filter(salva::equals).isPresent()) {
            dopoSalvataggio(aula == null ? "Aula registrata." : "Dati dell’aula aggiornati.");
        }
    }

    private void dopoSalvataggio(String messaggio) {
        if (esegui(finestra(), this::aggiornaTabella)) {
            mostraAvviso(finestra(), Alert.AlertType.INFORMATION, "Aule", messaggio);
        } else {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Aule",
                    messaggio + " La tabella non è stata aggiornata. Controlla i filtri e ripeti la ricerca.");
        }
    }

    private Aula richiediSelezione() {
        Aula aula = tabellaAule.getSelectionModel().getSelectedItem();
        if (aula == null) {
            mostraAvviso(finestra(), Alert.AlertType.WARNING, "Aule", "Seleziona un’aula nella tabella.");
        }
        return aula;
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
        } catch (NumberFormatException errore) {
            mostraAvviso(proprietario, Alert.AlertType.WARNING, "Capienza non valida",
                    "Inserisci un numero intero nel campo capienza.");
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

    private static String datiAula(Aula aula) {
        return aula.getCodice() + " — " + aula.getNome()
                + "\nEdificio " + aula.getEdificio() + ", piano " + aula.getPiano()
                + "\nCapienza: " + aula.getCapienza();
    }

    private static String filtroFacoltativo(TextField campo) {
        String valore = campo.getText();
        return valore.isEmpty() ? null : valore;
    }

    private Window finestra() {
        return tabellaAule.getScene().getWindow();
    }
}
