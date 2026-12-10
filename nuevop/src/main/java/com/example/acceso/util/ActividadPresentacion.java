package com.example.acceso.util;

import com.example.acceso.model.EventoAuditoria;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.regex.Pattern;

@Component("actividadPresentacion")
public class ActividadPresentacion {
    public record Campo(String etiqueta, String valor) {}
    private static final Pattern CLIENTE = Pattern.compile("^Nombre=(.*?) documento=([0-9]{8}|[0-9]{11}) estado=(.*)$", Pattern.DOTALL);

    public List<Campo> campos(String texto, String recurso) {
        if (texto == null || texto.isBlank()) return List.of();
        if (recurso != null && recurso.startsWith("cliente/")) {
            var m = CLIENTE.matcher(texto);
            if (m.matches()) return List.of(new Campo("Nombre completo", m.group(1)),
                    new Campo(m.group(2).length() == 8 ? "DNI" : "RUC", m.group(2)),
                    new Campo("Estado", switch (m.group(3)) {
                        case "1" -> "Activo";
                        case "2" -> "Eliminado";
                        case "0" -> "Inactivo";
                        default -> m.group(3);
                    }));
        }
        return List.of(new Campo("Detalle registrado", texto));
    }

    public String resumen(EventoAuditoria e) {
        if (e.getAccion() == null) return "Actividad registrada";
        return switch (e.getAccion()) {
            case "Cliente creado" -> "Cliente registrado correctamente";
            case "Cliente modificado" -> "Datos del cliente actualizados";
            case "Cliente eliminado" -> "Cliente marcado como eliminado";
            default -> e.getAccion().startsWith("Solicitud HTTP") || e.getAccion().startsWith("SOLICITUD_")
                    ? "Solicitud al sistema; consulta el detalle" : "Consulta los datos de esta actividad";
        };
    }
    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();
    public static String serializar(java.util.Map<String, ?> datos) {
        try { return JSON.writeValueAsString(datos); }
        catch (com.fasterxml.jackson.core.JsonProcessingException ex) { throw new IllegalArgumentException("No se pudo describir el cambio", ex); }
    }

    public String actividad(EventoAuditoria e) {
        return switch(e.getAccion() == null ? "" : e.getAccion()) {
            case "Cliente creado" -> "Añadió un cliente";
            case "Cliente modificado" -> "Editó un cliente";
            case "Cliente eliminado" -> "Eliminó un cliente";
            case "Producto creado" -> "Añadió un producto";
            case "Producto modificado", "GUARDAR_PRODUCTO" -> "Editó un producto";
            case "Producto eliminado" -> "Eliminó un producto";
            case "Categoria creada" -> "Añadió una categoría";
            case "Categoria modificada" -> "Editó una categoría";
            case "Categoria eliminada" -> "Eliminó una categoría";
            case "Proveedor creado" -> "Añadió un proveedor";
            case "Proveedor modificado" -> "Editó un proveedor";
            case "Proveedor eliminado" -> "Eliminó un proveedor";
            case "Compra registrada" -> "Registró una compra";
            case "Consumo de produccion registrado" -> "Registró consumo de producción";
            case "Movimiento de inventario registrado", "Inventario de sede ajustado" -> "Actualizó el inventario";
            case "Inventario transferido" -> "Transfirió inventario";
            case "Venta registrada" -> "Realizó una venta";
            case "Venta actualizada" -> "Actualizó una venta";
            default -> e.getAccion();
        };
    }

    private java.util.Map<String,String> datos(String texto, String recurso) {
        var resultado = new java.util.LinkedHashMap<String,String>();
        if(texto == null || texto.isBlank())return resultado;
        if(texto.stripLeading().startsWith("{")) {
            try {
                var nodo=JSON.readTree(texto);
                if(nodo.isObject()) { nodo.fields().forEachRemaining(f -> resultado.put(f.getKey().toLowerCase(java.util.Locale.ROOT),f.getValue().isNull()?"":f.getValue().isArray()?java.util.stream.StreamSupport.stream(f.getValue().spliterator(),false).map(com.fasterxml.jackson.databind.JsonNode::asText).collect(java.util.stream.Collectors.joining("; ")):f.getValue().asText())); return resultado; }
            } catch(com.fasterxml.jackson.core.JsonProcessingException ignored) { }
        }
        var cliente=CLIENTE.matcher(texto);
        if(recurso != null && recurso.startsWith("cliente/") && cliente.matches()) {
            resultado.put("nombre",cliente.group(1));resultado.put("documento",cliente.group(2));resultado.put("estado",cliente.group(3));return resultado;
        }
        var pares=Pattern.compile("([A-Za-z_]+)=(.*?)(?=\\s+[A-Za-z_]+=|$)",Pattern.DOTALL).matcher(texto);
        while(pares.find())resultado.put(pares.group(1).toLowerCase(java.util.Locale.ROOT),pares.group(2).trim());
        return resultado;
    }
    private String etiqueta(String campo) {
        return switch(campo) {
            case "nombre" -> "Nombre";case "documento" -> "Documento";case "celular" -> "Celular";
            case "correo" -> "Correo";case "direccion" -> "Dirección";case "precio" -> "Precio";
            case "stock" -> "Existencias";case "estado" -> "Estado";case "activo" -> "Activo";
            default -> campo.replace('_',' ');
        };
    }
    private String valor(String campo,String texto) {
        if(texto == null || texto.isBlank())return "Sin dato";
        if(campo.equals("activo"))return "true".equalsIgnoreCase(texto)?"Sí":"false".equalsIgnoreCase(texto)?"No":texto;
        if(campo.equals("estado"))return switch(texto){case "1" -> "Activo";case "2" -> "Eliminado";case "0" -> "Inactivo";default -> texto;};
        return texto;
    }
    public List<String> resultado(EventoAuditoria e) {
        var antes=datos(e.getAnterior(),e.getRecurso());var despues=datos(e.getPosterior(),e.getRecurso());
        String accion=e.getAccion()==null?"":e.getAccion();
        String nombre=despues.getOrDefault("nombre",antes.getOrDefault("nombre",e.getRecurso()));
        if(accion.equals("Cliente creado"))return List.of("Se añadió el cliente " + nombre + (despues.containsKey("documento")?" (documento "+despues.get("documento")+")":"")+".");
        if(accion.equals("Categoria creada"))return List.of("Se añadió la categoría "+nombre+".");
        if(accion.equals("Proveedor creado"))return List.of("Se añadió el proveedor "+nombre+".");
        if(accion.equals("Producto creado"))return List.of("Se añadió el producto " + nombre + ".");
        var cambios=new java.util.ArrayList<String>();
        if(!antes.isEmpty() && !despues.isEmpty()) {
            for(var campo:despues.entrySet()) {
                if(antes.containsKey(campo.getKey()) && !equivalentes(campo.getKey(),antes.get(campo.getKey()),campo.getValue()))
                    cambios.add(etiqueta(campo.getKey())+": de "+valor(campo.getKey(),antes.get(campo.getKey()))+" a "+valor(campo.getKey(),campo.getValue())+".");
            }
            if(!cambios.isEmpty()) { cambios.add(0,"Registro afectado: "+nombre+" ("+e.getRecurso()+").");return cambios; }
        }
        if(accion.equals("Cliente eliminado"))return List.of("Se eliminó el cliente "+nombre+".");
        if(accion.equals("Venta registrada"))cambios.add("Se registró la venta "+e.getRecurso()+".");
        if(!despues.isEmpty()) {
            for(var campo:despues.entrySet())cambios.add(etiqueta(campo.getKey())+": "+valor(campo.getKey(),campo.getValue())+".");
        } else if(e.getAnterior()!=null && e.getPosterior()!=null) {
            cambios.add("Antes: "+e.getAnterior()+". Ahora: "+e.getPosterior()+".");
        } else if(e.getPosterior()!=null && !e.getPosterior().isBlank())cambios.add(e.getPosterior());
        if(cambios.isEmpty())cambios.add("Registro afectado: "+e.getRecurso()+".");
        return cambios;
    }
    private boolean equivalentes(String campo,String a,String b) {
        if(java.util.Objects.equals(a,b))return true;
        if(!java.util.Set.of("precio","stock","estado","total","monto").contains(campo))return false;
        try { return new java.math.BigDecimal(a).compareTo(new java.math.BigDecimal(b))==0; }
        catch(RuntimeException ignored){ return false; }
    }

}
