package cl.sonidovivo.usuarios;

import cl.sonidovivo.usuarios.service.RunUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunUtilTest {

    @Test
    void aceptaRunValidoConYSinFormato() {
        assertTrue(RunUtil.esValido("156782343"));
        assertTrue(RunUtil.esValido("15.678.234-3"));
        assertTrue(RunUtil.esValido("19011029k"));
    }

    @Test
    void rechazaDigitoVerificadorIncorrecto() {
        assertFalse(RunUtil.esValido("156782344"));
        assertFalse(RunUtil.esValido(""));
        assertFalse(RunUtil.esValido(null));
    }

    @Test
    void calculaDigitoVerificador() {
        assertEquals("3", RunUtil.calcularDv("15678234"));
        assertEquals("K", RunUtil.calcularDv("19011029"));
    }

    @Test
    void validaDominioDeCorreo() {
        assertTrue(RunUtil.dominioPermitido("ana@duoc.cl"));
        assertTrue(RunUtil.dominioPermitido("profe@profesor.duoc.cl"));
        assertFalse(RunUtil.dominioPermitido("ana@hotmail.com"));
    }
}
