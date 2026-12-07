package it.unisa.prenotate.controller;

import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import javafx.util.Callback;

/**
 * @brief Navigazione e contenitore della finestra principale.
 *
 * @invariant Nessun accesso ai servizi o allo stato; nessuna cache di viste.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 * @note Scheletro basato sul modello delle classi PrenotaTe 2.1 (DA-01–DA-21).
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
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    public MainController(Callback<Class<?>, Object> controllerFactory) {
        throw new UnsupportedOperationException("Da implementare: MainController.MainController");
    }

    /**
     * @brief Inizializza finestra e sezione iniziale.
     *
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    @FXML
    private void initialize() {
        throw new UnsupportedOperationException("Da implementare: MainController.initialize");
    }

    /**
     * @brief Carica la sezione.
     *
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    @FXML
    private void mostraDocenti() {
        throw new UnsupportedOperationException("Da implementare: MainController.mostraDocenti");
    }

    /**
     * @brief Carica la sezione.
     *
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    @FXML
    private void mostraAule() {
        throw new UnsupportedOperationException("Da implementare: MainController.mostraAule");
    }

    /**
     * @brief Carica la sezione.
     *
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    @FXML
    private void mostraPrenotazioni() {
        throw new UnsupportedOperationException("Da implementare: MainController.mostraPrenotazioni");
    }

    /**
     * @brief FXMLLoader con factory; ricrea vista e controller, aggiorna dati, sostituisce centro
     * solo dopo caricamento.
     *
     * @param percorsoFxml Percorso della risorsa FXML della sezione.
     *
     * @todo Implementare e verificare il contratto nella fase successiva.
     */
    private void caricaSezione(String percorsoFxml) {
        throw new UnsupportedOperationException("Da implementare: MainController.caricaSezione");
    }

}
