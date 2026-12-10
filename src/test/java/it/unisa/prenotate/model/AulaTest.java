package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AulaTest {

    @Test
    void creaAulaAttivaConCodiceNormalizzatoECapienzaMinima() {
        Aula aula = new Aula("  i-1 ", "Laboratorio", "F", "0", 1);

        assertDati(aula, "I-1", "Laboratorio", "F", "0", 1);
        assertTrue(aula.isAttiva());
    }

    @Test
    void ricostruisceUnAulaInattivaConCapienzaMassima() {
        Aula aula = new Aula("  a1 ", "Laboratorio", "F", "0", Integer.MAX_VALUE, false);

        assertDati(aula, "A1", "Laboratorio", "F", "0", Integer.MAX_VALUE);
        assertFalse(aula.isAttiva());
    }

    @Test
    void normalizzaIlCodiceIndipendentementeDalLocaleDiSistema() {
        Locale precedente = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));

            assertEquals("I-1", Aula.normalizzaCodice("  i-1  "));
        } finally {
            Locale.setDefault(precedente);
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\u2003"})
    void rifiutaOgniCampoTestualeNulloOBianco(String testo) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Aula(testo, "Laboratorio", "F", "0", 1));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Aula("A1", testo, "F", "0", 1));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Aula("A1", "Laboratorio", testo, "0", 1));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Aula("A1", "Laboratorio", "F", testo, 1));
        assertThrows(OperazioneNonConsentitaException.class, () -> Aula.normalizzaCodice(testo));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rifiutaCapienzeNonPositive(int capienza) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Aula("A1", "Laboratorio", "F", "0", capienza));
    }

    @Test
    void aggiornaTuttiIDatiMantenendoLoStatoDiAttivazione() {
        Aula aula = new Aula("A1", "Laboratorio", "F", "0", 1, false);

        aula.aggiornaDati(" b2 ", "Aula Magna", "H", "1", 100);

        assertDati(aula, "B2", "Aula Magna", "H", "1", 100);
        assertFalse(aula.isAttiva());
    }

    @Test
    void unaCapienzaInvalidaLasciaTuttiIDatiInvariati() {
        Aula aula = new Aula("A1", "Laboratorio", "F", "0", 1);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> aula.aggiornaDati("B2", "Aula Magna", "H", "1", 0));

        assertDati(aula, "A1", "Laboratorio", "F", "0", 1);
        assertTrue(aula.isAttiva());
    }

    @Test
    void laCopiaMantieneGliAttributiDopoLeModificheDellOriginale() {
        Aula originale = new Aula("A1", "Laboratorio", "F", "0", 1, false);
        Aula copia = new Aula(originale);

        originale.aggiornaDati("B2", "Aula Magna", "H", "1", 100);
        originale.riattiva();

        assertDati(copia, "A1", "Laboratorio", "F", "0", 1);
        assertFalse(copia.isAttiva());
    }

    @Test
    void rifiutaUnaSorgenteDiCopiaNulla() {
        assertThrows(OperazioneNonConsentitaException.class, () -> new Aula(null));
    }

    @Test
    void disattivaERiattivaRifiutandoLeTransizioniRipetute() {
        Aula aula = new Aula("A1", "Laboratorio", "F", "0", 1);

        assertThrows(OperazioneNonConsentitaException.class, aula::riattiva);
        assertTrue(aula.isAttiva());
        aula.disattiva();
        assertFalse(aula.isAttiva());
        assertThrows(OperazioneNonConsentitaException.class, aula::disattiva);
        assertFalse(aula.isAttiva());
        aula.riattiva();
        assertTrue(aula.isAttiva());
    }

    private static void assertDati(Aula aula, String codice, String nome, String edificio, String piano, int capienza) {
        assertEquals(codice, aula.getCodice());
        assertEquals(nome, aula.getNome());
        assertEquals(edificio, aula.getEdificio());
        assertEquals(piano, aula.getPiano());
        assertEquals(capienza, aula.getCapienza());
    }
}

//ciaooo