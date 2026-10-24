package com.example.acceso.util;

import com.example.acceso.model.Producto;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PrecioCantidadTest {
    @Test void paquetesYUnidadesSobrantes() {
        Producto p=new Producto();p.setOfertaCantidad(3);p.setOfertaPrecio(32.0);
        assertEquals(12.0,PrecioCantidad.total(p,1,12));assertEquals(24.0,PrecioCantidad.total(p,2,12));
        assertEquals(32.0,PrecioCantidad.total(p,3,12));assertEquals(44.0,PrecioCantidad.total(p,4,12));
        assertEquals(64.0,PrecioCantidad.total(p,6,12));assertEquals(76.0,PrecioCantidad.total(p,7,12));
        assertEquals(32.0,PrecioCantidad.total(p,3,13));
    }
    @Test void conservaPromocionUnitariaSiEsMasBarataYRedondeaCentavos() {
        Producto p=new Producto();p.setOfertaCantidad(3);p.setOfertaPrecio(32.0);
        assertEquals(30.0,PrecioCantidad.total(p,3,10));
        assertEquals(40.0,PrecioCantidad.total(p,4,9.9975));
        p.setOfertaCantidad(null);assertEquals(36.0,PrecioCantidad.total(p,3,12));
    }
}
