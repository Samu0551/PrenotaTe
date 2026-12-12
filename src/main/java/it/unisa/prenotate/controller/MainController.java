package it.unisa.prenotate.controller;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.util.Callback;

/**
 * @brief Navigazione e contenitore della finestra principale.
 *
 * @invariant Nessun accesso ai servizi o allo stato; nessuna cache di viste.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 */
public class MainController {

    @FXML
    private BorderPane contenitorePrincipale;
    private final Callback<Class<?>, Object> controllerFactory;

    /**
     * @brief Riceve factory non nulla.
     *
     * @param controllerFactory Factory utilizzata da FXMLLoader, non nulla.
     * @pre Tutte le dipendenze devono essere non nulle.
     * @throws NullPointerException Se la factory è nulla.
     *
     */
    public MainController(Callback<Class<?>, Object> controllerFactory) {
        this.controllerFactory = Objects.requireNonNull(controllerFactory, "Factory dei controller obbligatoria");
    }

    /**
     * @brief Carica la sezione Docenti all’apertura della finestra.
     * @throws IllegalStateException Se la sezione iniziale non può essere caricata.
     *
     *
     */
    @FXML
    private void initialize() {
        mostraDocenti();
    }

    /**
     * @brief Carica la sezione Docenti.
     *
     *
     */
    @FXML
    private void mostraDocenti() {
        caricaSezione("/it/unisa/prenotate/docenti.fxml");
    }

    /**
     * @brief Carica la sezione Aule.
     *
     *
     */
    @FXML
    private void mostraAule() {
        caricaSezione("/it/unisa/prenotate/aule.fxml");
    }

    /**
     * @brief Carica la sezione Prenotazioni.
     *
     *
     */
    @FXML
    private void mostraPrenotazioni() {
        caricaSezione("/it/unisa/prenotate/prenotazioni.fxml");
    }

    /**
     * @brief Usa FXMLLoader con la factory condivisa e sostituisce il centro solo a
     * caricamento riuscito. In navigazione segnala l’errore mantenendo la vista corrente.
     *
     * @param percorsoFxml Percorso assoluto nel classpath della risorsa FXML.
     * @throws IllegalStateException Se il primo caricamento non riesce.
     *
     */
    private void caricaSezione(String percorsoFxml) {
        try {
            URL risorsa = MainController.class.getResource(percorsoFxml);
            if (risorsa == null) {
                throw new IOException("Risorsa FXML assente: " + percorsoFxml);
            }
            FXMLLoader loader = new FXMLLoader(risorsa);
            loader.setControllerFactory(controllerFactory);
            Parent sezione = loader.load();
            contenitorePrincipale.setCenter(sezione);
        } catch (IOException causa) {
            if (contenitorePrincipale.getCenter() == null) {
                throw new IllegalStateException("Impossibile caricare la sezione iniziale", causa);
            }
            Logger.getLogger(MainController.class.getName()).log(
                    Level.WARNING, "Impossibile caricare " + percorsoFxml, causa);
            Alert avviso = new Alert(Alert.AlertType.ERROR);
            avviso.setTitle("Errore di navigazione");
            avviso.setHeaderText("Impossibile aprire la sezione richiesta");
            avviso.setContentText("La sezione corrente resta disponibile.");
            avviso.initOwner(contenitorePrincipale.getScene().getWindow());
            avviso.showAndWait();
        }
    }

}
