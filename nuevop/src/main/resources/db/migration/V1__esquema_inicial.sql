
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `caja_sesion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `abierta` bit(1) NOT NULL,
  `fecha` date NOT NULL,
  `monto_inicial` decimal(12,2) NOT NULL,
  `turno` varchar(2) COLLATE utf8mb4_general_ci NOT NULL,
  `cajero_id` bigint NOT NULL,
  `operador_id` bigint NOT NULL,
  `tienda_id` bigint NOT NULL,
  `diferencia` decimal(12,2) DEFAULT NULL,
  `efectivo_contado` decimal(12,2) DEFAULT NULL,
  `efectivo_esperado` decimal(12,2) DEFAULT NULL,
  `fecha_cierre` datetime DEFAULT NULL,
  `observacion_cierre` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKtgk2sqxqxpp5wvk5x6ockhlr8` (`cajero_id`),
  KEY `FKs45060oamaquidh2t0t7iru31` (`operador_id`),
  KEY `FK9skmdqn48y94myb7dyq20owsk` (`tienda_id`),
  CONSTRAINT `FK9skmdqn48y94myb7dyq20owsk` FOREIGN KEY (`tienda_id`) REFERENCES `ubicacion_inventario` (`id`),
  CONSTRAINT `FKs45060oamaquidh2t0t7iru31` FOREIGN KEY (`operador_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKtgk2sqxqxpp5wvk5x6ockhlr8` FOREIGN KEY (`cajero_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categorias` (
  `activo` bit(1) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clientes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `celular` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `direccion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `documento` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `correo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47fj0e5fbq2l3b80ij3rn1qss` (`documento`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `compra_detalles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `costo_unitario` double NOT NULL,
  `subtotal` double NOT NULL,
  `compra_id` bigint NOT NULL,
  `producto_id` bigint NOT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `lote` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKsfye8hj6tynp0w1ut6gjt98oc` (`compra_id`),
  KEY `FK3kjnngouelutdr7a9s20k6oai` (`producto_id`),
  CONSTRAINT `FK3kjnngouelutdr7a9s20k6oai` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FKsfye8hj6tynp0w1ut6gjt98oc` FOREIGN KEY (`compra_id`) REFERENCES `compras` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=44 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `compras` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `numero_comprobante` varchar(50) COLLATE utf8mb4_general_ci NOT NULL,
  `total` double NOT NULL,
  `proveedor_id` bigint NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKabfd3b61ss0f7ebhao6evn5ec` (`proveedor_id`),
  KEY `FK4lnkw9964v2gf3b2sjbaealqw` (`usuario_id`),
  CONSTRAINT `FK4lnkw9964v2gf3b2sjbaealqw` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKabfd3b61ss0f7ebhao6evn5ec` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `configuracion_descuento` (
  `id` bigint NOT NULL,
  `clave_hash` varchar(100) COLLATE utf8mb4_general_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cotizacion_detalle` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int DEFAULT NULL,
  `precio_unitario` double DEFAULT NULL,
  `subtotal` double DEFAULT NULL,
  `cotizacion_id` bigint DEFAULT NULL,
  `producto_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKcrcr7avipq5a8hqmw3lg5nil2` (`cotizacion_id`),
  KEY `FKnsbbtx99bcxr0a841d4kxidum` (`producto_id`),
  CONSTRAINT `FKcrcr7avipq5a8hqmw3lg5nil2` FOREIGN KEY (`cotizacion_id`) REFERENCES `cotizaciones` (`id`),
  CONSTRAINT `FKnsbbtx99bcxr0a841d4kxidum` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cotizaciones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `documento_cliente` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `nombre_cliente` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `numero` varchar(40) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `observacion` text COLLATE utf8mb4_general_ci,
  `total` double DEFAULT NULL,
  `usuario_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKgeapj7l30bi8adj45q0r4y5t5` (`numero`),
  KEY `FKebibyu4tc2ih9xcstk300ubc5` (`usuario_id`),
  CONSTRAINT `FKebibyu4tc2ih9xcstk300ubc5` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cuotas` (
  `fecha_vencimiento` date DEFAULT NULL,
  `monto` double DEFAULT NULL,
  `numero_cuota` int DEFAULT NULL,
  `fecha_pago` datetime DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `venta_credito_id` bigint DEFAULT NULL,
  `estado` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `medio_pago` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK2vmwnr54928k8nsfy3dqnju6x` (`venta_credito_id`),
  CONSTRAINT `FK2vmwnr54928k8nsfy3dqnju6x` FOREIGN KEY (`venta_credito_id`) REFERENCES `venta_credito` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cupones_convenio` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `codigo` varchar(60) NOT NULL,
  `convenio` varchar(120) NOT NULL,
  `fecha_fin` date NOT NULL,
  `fecha_inicio` date NOT NULL,
  `porcentaje` double NOT NULL,
  `productos_ids` varchar(1000) NOT NULL,
  `usos_actuales` int NOT NULL,
  `usos_maximos` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK28njrgccp3n06m0x3sabd74yd` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `evento_auditoria` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `accion` varchar(80) NOT NULL,
  `anterior` text,
  `fecha` datetime NOT NULL,
  `posterior` text,
  `recurso` varchar(250) NOT NULL,
  `usuario` varchar(150) DEFAULT NULL,
  `usuario_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `historial_ingreso` (
  `cantidad` int DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `fecha_ingreso` datetime DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `id_producto` bigint DEFAULT NULL,
  `id_usuario` bigint DEFAULT NULL,
  `lote` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKmwqwpk6q5yly6sr5fx76ptfff` (`id_producto`),
  KEY `FKf6wss282xkogt79wm24197i6k` (`id_usuario`),
  CONSTRAINT `FKf6wss282xkogt79wm24197i6k` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKmwqwpk6q5yly6sr5fx76ptfff` FOREIGN KEY (`id_producto`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=45 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inventario_ubicacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `stock` int NOT NULL,
  `stock_minimo` int NOT NULL,
  `producto_id` bigint NOT NULL,
  `ubicacion_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK7rsi5iivd3ssoib8eo2opxpjc` (`producto_id`,`ubicacion_id`),
  KEY `FKuudii3y1i0j49one5oft0bxu` (`ubicacion_id`),
  CONSTRAINT `FKmon4igv393hqtvrbb7olt3y9q` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FKuudii3y1i0j49one5oft0bxu` FOREIGN KEY (`ubicacion_id`) REFERENCES `ubicacion_inventario` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=93 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `logo_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre_empresa` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `ruta_logo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `color_primario` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `color_secundario` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `correo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `direccion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `facebook` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `instagram` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `ruta_logo_catalogo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `slogan` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `telefono` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `tiktok` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `whatsapp` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `youtube` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lote_stock` (
  `cantidad` int DEFAULT NULL,
  `cantidad_restante` int DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `fecha_ingreso` datetime DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `id_producto` bigint DEFAULT NULL,
  `numero_lote` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKibu8p8wbquaps0xm73508s04f` (`id_producto`),
  CONSTRAINT `FKibu8p8wbquaps0xm73508s04f` FOREIGN KEY (`id_producto`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=43 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lote_stock_operacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `codigo` varchar(80) NOT NULL,
  `vencimiento` date NOT NULL,
  `producto_id` bigint NOT NULL,
  `ubicacion_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKfrhsv6455c52d5nhj9b58y8qm` (`producto_id`,`ubicacion_id`,`codigo`),
  KEY `FKcfdpbg1e7rkd9mjlo0pf3kouq` (`ubicacion_id`),
  CONSTRAINT `FKcfdpbg1e7rkd9mjlo0pf3kouq` FOREIGN KEY (`ubicacion_id`) REFERENCES `ubicacion_inventario` (`id`),
  CONSTRAINT `FKcj6vrnfkyf76qs4ju6v1cowm3` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_caja` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `monto` decimal(12,2) NOT NULL,
  `motivo` varchar(250) NOT NULL,
  `tipo` varchar(10) NOT NULL,
  `caja_id` bigint NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKga1rj5vfixpbpw6p26yjb5ws8` (`caja_id`),
  KEY `FK7xbv8sud5neq2v7gcemj5ujo6` (`usuario_id`),
  CONSTRAINT `FK7xbv8sud5neq2v7gcemj5ujo6` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKga1rj5vfixpbpw6p26yjb5ws8` FOREIGN KEY (`caja_id`) REFERENCES `caja_sesion` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_inventario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `fecha_movimiento` datetime NOT NULL,
  `motivo` varchar(40) COLLATE utf8mb4_general_ci NOT NULL,
  `observacion` text COLLATE utf8mb4_general_ci,
  `stock_anterior` int NOT NULL,
  `stock_posterior` int NOT NULL,
  `tipo` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `id_lote` bigint DEFAULT NULL,
  `id_producto` bigint NOT NULL,
  `id_usuario` bigint DEFAULT NULL,
  `id_venta` bigint DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `lote` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4gnvgnten10amauixtqpfn79b` (`id_lote`),
  KEY `FKlkde1yc6teblf62ro9slw9qdw` (`id_producto`),
  KEY `FKeq1m1apqidefd7ti3qfyabu0a` (`id_usuario`),
  KEY `FK77m58tvl37fbmeoumij5o69mf` (`id_venta`),
  CONSTRAINT `FK4gnvgnten10amauixtqpfn79b` FOREIGN KEY (`id_lote`) REFERENCES `lote_stock` (`id`),
  CONSTRAINT `FK77m58tvl37fbmeoumij5o69mf` FOREIGN KEY (`id_venta`) REFERENCES `ventas` (`id`),
  CONSTRAINT `FKeq1m1apqidefd7ti3qfyabu0a` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKlkde1yc6teblf62ro9slw9qdw` FOREIGN KEY (`id_producto`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_lote` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `devuelto` int NOT NULL,
  `fecha` datetime NOT NULL,
  `tipo` varchar(30) NOT NULL,
  `lote_id` bigint NOT NULL,
  `venta_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKa1d6y5gn1fo90y6rlrscvhuja` (`lote_id`),
  KEY `FKexg5rhy5mahfyoat542nqoxt5` (`venta_id`),
  CONSTRAINT `FKa1d6y5gn1fo90y6rlrscvhuja` FOREIGN KEY (`lote_id`) REFERENCES `lote_stock_operacion` (`id`),
  CONSTRAINT `FKexg5rhy5mahfyoat542nqoxt5` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_ubicacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `fecha` datetime NOT NULL,
  `motivo` varchar(30) COLLATE utf8mb4_general_ci NOT NULL,
  `observacion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `referencia` varchar(60) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `stock_anterior` int NOT NULL,
  `stock_posterior` int NOT NULL,
  `tipo` varchar(10) COLLATE utf8mb4_general_ci NOT NULL,
  `producto_id` bigint NOT NULL,
  `ubicacion_id` bigint NOT NULL,
  `usuario_id` bigint DEFAULT NULL,
  `responsable_produccion_id` bigint DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `lote` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKldj3wnwahmru2pbyjxwq1ml1y` (`producto_id`),
  KEY `FKdx7c18bb20uxo32l27knkpcsb` (`ubicacion_id`),
  KEY `FK3holwygiwux594oxhwxfl672v` (`usuario_id`),
  KEY `FK9gh370eocjrbh1snigcn7e00d` (`responsable_produccion_id`),
  CONSTRAINT `FK3holwygiwux594oxhwxfl672v` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FK9gh370eocjrbh1snigcn7e00d` FOREIGN KEY (`responsable_produccion_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKdx7c18bb20uxo32l27knkpcsb` FOREIGN KEY (`ubicacion_id`) REFERENCES `ubicacion_inventario` (`id`),
  CONSTRAINT `FKldj3wnwahmru2pbyjxwq1ml1y` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nota_credito_detalles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `destino` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `precio_unitario` double NOT NULL,
  `nota_credito_id` bigint NOT NULL,
  `producto_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK931q5qhjg2iwerbgx0kjfeq89` (`nota_credito_id`),
  KEY `FKjbrevut35l4gysyq86mp2386h` (`producto_id`),
  CONSTRAINT `FK931q5qhjg2iwerbgx0kjfeq89` FOREIGN KEY (`nota_credito_id`) REFERENCES `notas_credito` (`id`),
  CONSTRAINT `FKjbrevut35l4gysyq86mp2386h` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notas_credito` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `alcance` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `codigo_motivo` varchar(2) COLLATE utf8mb4_general_ci NOT NULL,
  `estado_sunat` varchar(30) COLLATE utf8mb4_general_ci NOT NULL,
  `fecha` datetime NOT NULL,
  `motivo` varchar(250) COLLATE utf8mb4_general_ci NOT NULL,
  `numero` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `total` double NOT NULL,
  `usuario_id` bigint NOT NULL,
  `venta_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKsoj6oweqy21fnm8v4y4k1era4` (`venta_id`),
  UNIQUE KEY `UKbjpc0d4xytt39jlcqtxw37wf4` (`numero`),
  KEY `FKnsh2ilonvoug4b3paob8lsunw` (`usuario_id`),
  CONSTRAINT `FK1h2ad0uef3ucslb4k0uvhdwrd` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`),
  CONSTRAINT `FKnsh2ilonvoug4b3paob8lsunw` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `opcion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pagos_mercadopago_prueba` (
  `id` varchar(36) NOT NULL,
  `actualizado` datetime DEFAULT NULL,
  `creado` datetime NOT NULL,
  `detalle` varchar(80) DEFAULT NULL,
  `estado` varchar(20) NOT NULL,
  `importe` decimal(14,2) NOT NULL,
  `orden_id` varchar(80) DEFAULT NULL,
  `siguiente_consulta` datetime DEFAULT NULL,
  `solicitud` text,
  `vendedor_id` varchar(40) DEFAULT NULL,
  `pedido_id` bigint NOT NULL,
  `produccion` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKokydh5etwy1cu3letaqt86qpe` (`orden_id`),
  KEY `idx_mp_pedido` (`pedido_id`),
  CONSTRAINT `FKglp85qk7bqdqy4tvv88gubax0` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pedido_detalle` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `precio_unitario` double NOT NULL,
  `subtotal` double NOT NULL,
  `pedido_id` bigint NOT NULL,
  `producto_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK5fb9uc8mohjyjfgc8aln5q7ee` (`pedido_id`),
  KEY `FK1j7gbjddi7optchuybejr8ul3` (`producto_id`),
  CONSTRAINT `FK1j7gbjddi7optchuybejr8ul3` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FK5fb9uc8mohjyjfgc8aln5q7ee` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pedidos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `direccion_entrega` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` varchar(30) COLLATE utf8mb4_general_ci NOT NULL,
  `fecha` date DEFAULT NULL,
  `hora` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `nota` text COLLATE utf8mb4_general_ci,
  `subtotal` double DEFAULT NULL,
  `tipo_entrega` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `total` double DEFAULT NULL,
  `cliente_id` bigint NOT NULL,
  `usuario_id` bigint DEFAULT NULL,
  `notificado_listo` bit(1) DEFAULT NULL,
  `venta_id` bigint DEFAULT NULL,
  `metodo_pago` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `captura_pago` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `codigo_operacion` varchar(60) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado_pago` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `fecha_verificacion_pago` date DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6d0gq1jqgcumyruhbragbuo3b` (`venta_id`),
  KEY `FKg7202lk0hwxn04bmdl2thth5b` (`cliente_id`),
  KEY `FK5g0es69v35nmkmpi8uewbphs2` (`usuario_id`),
  CONSTRAINT `FK5g0es69v35nmkmpi8uewbphs2` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKg7202lk0hwxn04bmdl2thth5b` FOREIGN KEY (`cliente_id`) REFERENCES `clientes` (`id`),
  CONSTRAINT `FKpfhrus5i2ah1029ngyexs8cbt` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `perfiles` (
  `activo` bit(1) NOT NULL,
  `es_super_admin` bit(1) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `permiso` (
  `puede_crear` bit(1) NOT NULL,
  `puede_editar` bit(1) NOT NULL,
  `puede_eliminar` bit(1) NOT NULL,
  `puede_ver` bit(1) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `opcion_id` bigint NOT NULL,
  `perfil_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKls0crevav6uvahyw8644ttxda` (`opcion_id`),
  KEY `FK328qswh14oqefon0bl8q1xpwo` (`perfil_id`),
  CONSTRAINT `FK328qswh14oqefon0bl8q1xpwo` FOREIGN KEY (`perfil_id`) REFERENCES `perfiles` (`id`),
  CONSTRAINT `FKls0crevav6uvahyw8644ttxda` FOREIGN KEY (`opcion_id`) REFERENCES `opcion` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=59 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto` (
  `estado` int NOT NULL,
  `precio` double DEFAULT NULL,
  `stock` int DEFAULT NULL,
  `stock_minimo` int DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `id_categoria` bigint DEFAULT NULL,
  `descripcion` text COLLATE utf8mb4_general_ci,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `proveedor_id` bigint DEFAULT NULL,
  `costo_ficha` double DEFAULT NULL,
  `marca` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `unidad_master` int DEFAULT NULL,
  `unidad_medida` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `codigo_barras` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `oferta_cantidad` int DEFAULT NULL,
  `oferta_precio` double DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnrobij4fg0dpdfcro7t2ystd1` (`codigo_barras`),
  KEY `FK7ecb6ylnupmgh6om5mbtqrpm4` (`id_categoria`),
  KEY `FKkx5nv2so3uot283mn48qfpl8h` (`proveedor_id`),
  CONSTRAINT `FK7ecb6ylnupmgh6om5mbtqrpm4` FOREIGN KEY (`id_categoria`) REFERENCES `categorias` (`id`),
  CONSTRAINT `FKkx5nv2so3uot283mn48qfpl8h` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=46 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto_imagenes` (
  `es_principal` bit(1) DEFAULT NULL,
  `id` int NOT NULL AUTO_INCREMENT,
  `producto_id` bigint NOT NULL,
  `ruta_imagen` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `orden` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKnk0cdqce1v38931q0jo75jknn` (`producto_id`),
  CONSTRAINT `FKnk0cdqce1v38931q0jo75jknn` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=72 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `promociones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `alcance` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `fecha_fin` date NOT NULL,
  `fecha_inicio` date NOT NULL,
  `nombre` varchar(120) COLLATE utf8mb4_general_ci NOT NULL,
  `periodo` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `porcentaje` double NOT NULL,
  `categoria_id` bigint DEFAULT NULL,
  `producto_id` bigint DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKhn945l38v07bjkw6ldfua9j9m` (`categoria_id`),
  KEY `FK9pqwuwbubls2cm5r6jxotnelw` (`producto_id`),
  CONSTRAINT `FK9pqwuwbubls2cm5r6jxotnelw` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FKhn945l38v07bjkw6ldfua9j9m` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedores` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `correo` varchar(120) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `direccion` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `documento` varchar(11) COLLATE utf8mb4_general_ci NOT NULL,
  `razon_social` varchar(150) COLLATE utf8mb4_general_ci NOT NULL,
  `telefono` varchar(9) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKffj6y49mpe4t7pj6klbksla0t` (`documento`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reserva_stock` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activa` bit(1) NOT NULL,
  `cantidad` int NOT NULL,
  `hasta` datetime NOT NULL,
  `retenida` bit(1) NOT NULL,
  `pedido_id` bigint NOT NULL,
  `producto_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKreowsjxrjmlw88owhyl53b4u3` (`pedido_id`,`producto_id`),
  KEY `FKb3b4d5uo1qfm6wdsnxdr8oa04` (`producto_id`),
  CONSTRAINT `FK1fpj072e72jfq074s1lcnmomf` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`),
  CONSTRAINT `FKb3b4d5uo1qfm6wdsnxdr8oa04` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `serie_comprobante` (
  `activo` bit(1) DEFAULT NULL,
  `correlativo_actual` int DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `codigo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `slider` (
  `activo` bit(1) NOT NULL,
  `orden` int DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `ruta_imagen` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `titulo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `enlace` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `texto_boton` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` int NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transferencia_inventario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `estado` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `fecha` datetime NOT NULL,
  `observacion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `destino_id` bigint NOT NULL,
  `origen_id` bigint NOT NULL,
  `producto_id` bigint NOT NULL,
  `usuario_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKlk557fpebicyhr2btsvpcmj62` (`destino_id`),
  KEY `FKt5e0x2ni8daf6ll4dy2nw9ovx` (`origen_id`),
  KEY `FK3p75u7k21lvyqqktgt99thibp` (`producto_id`),
  KEY `FK3wy0oiieu52t8yw8hmvacqoms` (`usuario_id`),
  CONSTRAINT `FK3p75u7k21lvyqqktgt99thibp` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FK3wy0oiieu52t8yw8hmvacqoms` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKlk557fpebicyhr2btsvpcmj62` FOREIGN KEY (`destino_id`) REFERENCES `ubicacion_inventario` (`id`),
  CONSTRAINT `FKt5e0x2ni8daf6ll4dy2nw9ovx` FOREIGN KEY (`origen_id`) REFERENCES `ubicacion_inventario` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ubicacion_inventario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `codigo` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `direccion` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `nombre` varchar(120) COLLATE utf8mb4_general_ci NOT NULL,
  `telefono` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `tipo` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKq7ea5037ok5io2shep223vijb` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `activo` bit(1) NOT NULL,
  `es_super_admin` bit(1) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `perfil_id` bigint DEFAULT NULL,
  `clave` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `correo` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `foto` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `nombre` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `username` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `estado` int NOT NULL,
  `celular` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `cliente_id` bigint DEFAULT NULL,
  `debe_cambiar_clave` bit(1) NOT NULL,
  `ubicacion_inventario_id` bigint DEFAULT NULL,
  `cuenta_sucursal` bit(1) DEFAULT NULL,
  `trabajador` bit(1) DEFAULT NULL,
  `dni_trabajador` varchar(8) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKm2dvbwfge291euvmk6vkkocao` (`username`),
  UNIQUE KEY `UKcdmw5hxlfj78uf4997i3qyyw5` (`correo`),
  UNIQUE KEY `UKsuh64qcx0h83ynm45sm2r2lk7` (`cliente_id`),
  UNIQUE KEY `UKlptbvanb95drar0i0bb03ep7` (`dni_trabajador`),
  KEY `FKq3a59nsli56gq634i3235693d` (`perfil_id`),
  KEY `FKf11gxqkwpv10wg62t10g7u2os` (`ubicacion_inventario_id`),
  CONSTRAINT `FKdx76w4skuwj8wldmr7ebfyegq` FOREIGN KEY (`cliente_id`) REFERENCES `clientes` (`id`),
  CONSTRAINT `FKf11gxqkwpv10wg62t10g7u2os` FOREIGN KEY (`ubicacion_inventario_id`) REFERENCES `ubicacion_inventario` (`id`),
  CONSTRAINT `FKq3a59nsli56gq634i3235693d` FOREIGN KEY (`perfil_id`) REFERENCES `perfiles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `venta_credito` (
  `deuda_restante` double DEFAULT NULL,
  `monto_por_cuota` double DEFAULT NULL,
  `numero_cuotas` int DEFAULT NULL,
  `pago_inicial` double DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `venta_id` bigint DEFAULT NULL,
  `estado` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `intervalo_pago` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `metodo_pago_inicial` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKobeb5aw38wev2j51vpg3qb7hx` (`venta_id`),
  CONSTRAINT `FKd1pc8p79fushactcv1aw8ohok` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `venta_detalle` (
  `cantidad` int DEFAULT NULL,
  `precio_unitario` double DEFAULT NULL,
  `subtotal` double DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `producto_id` bigint DEFAULT NULL,
  `venta_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9xigtgxpuxtk73l37ch7j61al` (`producto_id`),
  KEY `FKcpfenuesve3ibi5gkenhm5gix` (`venta_id`),
  CONSTRAINT `FK9xigtgxpuxtk73l37ch7j61al` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `FKcpfenuesve3ibi5gkenhm5gix` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `venta_pagos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `metodo` varchar(20) NOT NULL,
  `monto` decimal(12,2) NOT NULL,
  `recibido` decimal(12,2) DEFAULT NULL,
  `referencia` varchar(100) DEFAULT NULL,
  `venta_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKjm0ha6v57hylg9ikecurp60ew` (`venta_id`),
  CONSTRAINT `FKjm0ha6v57hylg9ikecurp60ew` FOREIGN KEY (`venta_id`) REFERENCES `ventas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ventas` (
  `cantidad` int DEFAULT NULL,
  `deuda` double DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `precio_venta` double DEFAULT NULL,
  `total` double DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `producto_id` bigint DEFAULT NULL,
  `serie_comprobante_id` bigint DEFAULT NULL,
  `usuario_id` bigint DEFAULT NULL,
  `numero_documento` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `documento_cliente` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `estado` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `forma_pago` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `hora` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `nombre_cliente` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `tipo_comprobante` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `cotizacion_id` bigint DEFAULT NULL,
  `nota` text COLLATE utf8mb4_general_ci,
  `descuento` double DEFAULT NULL,
  `subtotal` double DEFAULT NULL,
  `tipo_descuento` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `metodo_pago` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `monto_recibido` double DEFAULT NULL,
  `vuelto` double DEFAULT NULL,
  `caja_sesion_id` bigint DEFAULT NULL,
  `vendedor_id` bigint DEFAULT NULL,
  `stock_sucursal` bit(1) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKgbk2iu4mc9wgokbmt0ax0qfr0` (`producto_id`),
  KEY `FK81qv9vnq7xf1w2rgwa2oekwhw` (`serie_comprobante_id`),
  KEY `FKco9r9xjcdqtgd4nvnnolsr6ei` (`usuario_id`),
  KEY `FK3k5xo755cxl9rugd62bl4ekxf` (`caja_sesion_id`),
  KEY `FKd8o7ohiydlogp9sivbesgc61l` (`vendedor_id`),
  CONSTRAINT `FK3k5xo755cxl9rugd62bl4ekxf` FOREIGN KEY (`caja_sesion_id`) REFERENCES `caja_sesion` (`id`),
  CONSTRAINT `FK81qv9vnq7xf1w2rgwa2oekwhw` FOREIGN KEY (`serie_comprobante_id`) REFERENCES `serie_comprobante` (`id`),
  CONSTRAINT `FKco9r9xjcdqtgd4nvnnolsr6ei` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKd8o7ohiydlogp9sivbesgc61l` FOREIGN KEY (`vendedor_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKgbk2iu4mc9wgokbmt0ax0qfr0` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

