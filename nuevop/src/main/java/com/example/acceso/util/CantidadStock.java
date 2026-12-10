package com.example.acceso.util;

public final class CantidadStock {
    private CantidadStock() {}
    public static int sumar(int actual,int cantidad) {
        if(actual<0 || cantidad<=0)throw new IllegalArgumentException("Existencias o cantidad invalidas.");
        try{return Math.addExact(actual,cantidad);}
        catch(ArithmeticException e){throw new IllegalArgumentException("La entrada excede el limite permitido de existencias.");}
    }
}
