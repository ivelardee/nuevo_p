package com.example.acceso.util;

import com.example.acceso.model.Producto;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PrecioCantidad {
    private PrecioCantidad() {}
    public static double total(Producto producto,int cantidad,double precioUnitario) {
        if(cantidad<1 || !Double.isFinite(precioUnitario) || precioUnitario<0)
            throw new IllegalArgumentException("Cantidad o precio inválido.");
        BigDecimal unitario=BigDecimal.valueOf(precioUnitario).setScale(2,RoundingMode.HALF_UP);
        BigDecimal total=unitario.multiply(BigDecimal.valueOf(cantidad));
        Integer grupo=producto.getOfertaCantidad();Double precio=producto.getOfertaPrecio();
        if(grupo!=null && grupo>=2 && precio!=null && Double.isFinite(precio) && precio>0 && cantidad>=grupo) {
            BigDecimal oferta=BigDecimal.valueOf(precio).setScale(2,RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(cantidad/grupo))
                .add(unitario.multiply(BigDecimal.valueOf(cantidad%grupo)));
            total=total.min(oferta);
        }
        return total.setScale(2,RoundingMode.HALF_UP).doubleValue();
    }
}
