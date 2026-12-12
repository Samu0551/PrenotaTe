package it.unisa.prenotate;

import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.controller.AuleController;
import it.unisa.prenotate.controller.DocentiController;
import it.unisa.prenotate.controller.MainController;
import it.unisa.prenotate.controller.PrenotazioniController;
import it.unisa.prenotate.persistence.ArchivioPrenotaTe;
import it.unisa.prenotate.persistence.GestoreIstanza;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.service.GestioneAule;
import it.unisa.prenotate.service.GestioneDocenti;
import it.unisa.prenotate.service.GestionePrenotazioni;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * @brief Composition root JavaFX, estende Application.
 *
 * @invariant Una sola istanza, stesso GestoreStato e Clock per tutti i servizi, niente Singleton o
 * variabili globali. Tutte le operazioni applicative sulla JavaFX Application Thread.
 *
 * @note Responsabile assegnato: Carmen Tesauro.
 */
public class PrenotaTeApp extends Application {

    private static final Logger LOG = Logger.getLogger(PrenotaTeApp.class.getName());

    private GestoreIstanza gestoreIstanza;
    private GestioneDocenti gestioneDocenti;
    private GestioneAule gestioneAule;
    private GestionePrenotazioni gestionePrenotazioni;

    /**
     * @brief Acquisisce lock, costruisce archivio e gestore (caricamento), crea Clock e servizi
     * condivisi e mostra la vista principale caricata con la factory.
     * @post La finestra è visibile oppure l’avvio è interrotto dopo aver rilasciato il lock.
     * @note Archivio e lock risiedono nella directory di avvio del processo.
     *
     * @param stage Finestra primaria fornita da JavaFX.
     *
     */
    @Override
    public void start(Stage stage) {
        try {
            Path directoryDati = Files.createDirectories(Paths.get("").toAbsolutePath());
            gestoreIstanza = new GestoreIstanza(directoryDati.resolve("prenotate.lock"));
            ArchivioPrenotaTe archivio = new ArchivioPrenotaTe(directoryDati.resolve("archivio.json"));
            GestoreStato gestoreStato = new GestoreStato(archivio);
            Clock clock = Clock.systemDefaultZone();
            gestioneDocenti = new GestioneDocenti(gestoreStato, clock);
            gestioneAule = new GestioneAule(gestoreStato, clock);
            gestionePrenotazioni = new GestionePrenotazioni(gestoreStato, clock);

            URL risorsa = PrenotaTeApp.class.getResource("/it/unisa/prenotate/main.fxml");
            if (risorsa == null) {
                throw new IOException("Risorsa main.fxml assente dal classpath");
            }
            FXMLLoader loader = new FXMLLoader(risorsa);
            loader.setControllerFactory(this::creaController);
            Parent vista = loader.load();
            stage.setTitle("PrenotaTe");
            stage.setMinWidth(760);
            stage.setMinHeight(500);
            stage.setScene(new Scene(vista));
            stage.show();
        } catch (PersistenzaException errore) {
            interrompiAvvio(stage, "Impossibile accedere ai dati di PrenotaTe", errore);
        } catch (IOException | RuntimeException errore) {
            interrompiAvvio(stage, "Impossibile avviare PrenotaTe", errore);
        }
    }

    /**
     * @brief Rilascia lock idempotentemente; nessun salvataggio aggiuntivo.
     *
     *
     */
    @Override
    public void stop() {
        try {
            rilasciaLock();
        } catch (PersistenzaException errore) {
            LOG.log(Level.WARNING, "Errore durante il rilascio del lock", errore);
        }
    }

    /**
     * @brief Avvia Application.launch.
     *
     * @param args Argomenti della riga di comando.
     *
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * @brief Factory che crea MainController con la factory stessa e controller di sezione con
     * servizi iniettati.
     *
     * @param tipo Classe del controller richiesto.
     * @return Nuovo controller con le dipendenze iniettate.
     * @throws IllegalArgumentException Se il tipo non appartiene alle viste di PrenotaTe.
     *
     */
    private Object creaController(Class<?> tipo) {
        if (tipo == MainController.class) {
            return new MainController(this::creaController);
        }
        if (tipo == DocentiController.class) {
            return new DocentiController(gestioneDocenti);
        }
        if (tipo == AuleController.class) {
            return new AuleController(gestioneAule);
        }
        if (tipo == PrenotazioniController.class) {
            return new PrenotazioniController(gestionePrenotazioni, gestioneDocenti, gestioneAule);
        }
        throw new IllegalArgumentException("Controller non previsto: " + tipo.getName());
    }

    private void interrompiAvvio(Stage stage, String messaggio, Exception errore) {
        try {
            rilasciaLock();
        } catch (PersistenzaException erroreChiusura) {
            errore.addSuppressed(erroreChiusura);
        }
        LOG.log(Level.SEVERE, messaggio, errore);

        try {
            Alert avviso = new Alert(Alert.AlertType.ERROR);
            if (stage.isShowing()) {
                avviso.initOwner(stage);
            }
            avviso.setTitle("Avvio di PrenotaTe");
            avviso.setHeaderText(messaggio);
            avviso.setContentText(errore.getMessage());
            avviso.showAndWait();
        } finally {
            Platform.exit();
        }
    }

    private void rilasciaLock() {
        GestoreIstanza istanza = gestoreIstanza;
        gestoreIstanza = null;
        if (istanza != null) {
            istanza.close();
        }
    }
}
