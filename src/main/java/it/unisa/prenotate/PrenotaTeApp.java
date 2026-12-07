package it.unisa.prenotate;

import it.unisa.prenotate.persistence.GestoreIstanza;
import it.unisa.prenotate.service.GestioneAule;
import it.unisa.prenotate.service.GestioneDocenti;
import it.unisa.prenotate.service.GestionePrenotazioni;
import javafx.application.Application;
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

    private GestoreIstanza gestoreIstanza;
    private GestioneDocenti gestioneDocenti;
    private GestioneAule gestioneAule;
    private GestionePrenotazioni gestionePrenotazioni;

    /**
     * @brief Acquisisce lock, costruisce archivio e gestore (caricamento), crea Clock e servizi
     * condivisi, FXMLLoader/factory, mostra Stage. Se avvio fallisce segnala e rilascia risorse.
     *
     * @param stage Finestra primaria fornita da JavaFX.
     *
     */
    @Override
    public void start(Stage stage) {
        throw new UnsupportedOperationException("Da implementare: PrenotaTeApp.start");
    }

    /**
     * @brief Rilascia lock idempotentemente; nessun salvataggio aggiuntivo.
     *
     *
     */
    @Override
    public void stop() {
        throw new UnsupportedOperationException("Da implementare: PrenotaTeApp.stop");
    }

    /**
     * @brief Avvia Application.launch.
     *
     * @param args Argomenti della riga di comando.
     *
     */
    public static void main(String[] args) {
        throw new UnsupportedOperationException("Da implementare: PrenotaTeApp.main");
    }

    /**
     * @brief Factory che crea MainController con la factory stessa e controller di sezione con
     * servizi iniettati.
     *
     * @param tipo Classe del controller richiesto.
     * @return Risultato descritto nel contratto.
     *
     */
    private Object creaController(Class<?> tipo) {
        throw new UnsupportedOperationException("Da implementare: PrenotaTeApp.creaController");
    }

}
