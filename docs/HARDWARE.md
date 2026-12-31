# Hallazgos de hardware — 1Hora AUT212

## Producto identificado

- Producto probado: auriculares true-wireless 1Hora AUT212.
- Nombre Bluetooth observado por el usuario: `1HORA-AUT212`.
- Se observó actividad Bluetooth Classic BR/EDR en capturas HCI snoop de un Samsung Galaxy S24 FE.
- Identificador de compañía HCI remoto observado: `0x0642` (Bluetrum).
- Investigación previa de hardware asoció el producto con la familia Bluetrum AB5716D y Jinxuan Electronics. El identificador de compañía HCI identifica un espacio de nombres de compañía Bluetooth; por sí solo no demuestra el silicio exacto ni la revisión de firmware.

## Comportamiento observado en las capturas disponibles

- Había tráfico HFP, A2DP y AVRCP.
- El accesorio envió el comando vendor-specific HFP `+IPHONEACCEV=1,1,9` en las sesiones disponibles. En una prueba posterior con el auricular derecho solo se observó `+IPHONEACCEV=1,1,8` (90 %).
- Con un solo auricular fuera del estuche cada vez, el usuario observó que los ajustes Bluetooth de Samsung muestran la batería del auricular conectado. Las capturas HCI muestran el indicador de batería en ambas sesiones de un solo auricular.
- Comandos AVRCP pass-through observados: Play `0x44`, Pausa `0x46`, Siguiente `0x4B`, Anterior `0x4C`.
- El usuario observó conexión automática del estuche de carga al teléfono Samsung.

## Fuentes primarias del hardware

- [Página oficial de cumplimiento AUT212 de 1HORA](https://1hora.com/es/pages/aut212-pagina-de-cumplimiento-resolucion-737-subtel): identifica el producto AUT212, fabricante Jinxuan Electronics (Hong Kong) Co., Ltd., FCC ID `2A9HV-AUT212` y módulo AB5716D.
- [Página oficial de Bluetrum AB5716D](https://service.bluetrum.com/product/showproduct.php?id=701): describe capacidades de la familia de módulos, incluyendo BR/EDR/BLE y funciones DSP/EQ. Esta ficha sirve para conocer el potencial del módulo, no para afirmar que el firmware AUT212 expone todas esas funciones.
- [Bluetooth SIG — Assigned Numbers](https://www.bluetooth.com/specifications/assigned-numbers/): referencia para interpretar el Company Identifier HCI `0x0642` (Bluetrum) y el identificador de Apple `0x004C` usado por la extensión HFP `+IPHONEACCEV`.

## Límites importantes

- Las dos sesiones de un solo auricular informaron la misma identidad lógica Bluetooth. El evento HFP de batería no contiene etiqueta izquierda/derecha. Por eso la app muestra la batería del endpoint AUT212 conectado y no finge exponer dos valores independientes a la vez. Las sesiones de autonomía piden al usuario que declare el modo (`Izquierdo`, `Derecho` o `Ambos`).
- La batería del estuche no se ha observado por HFP ni por otro protocolo público en estas capturas.
- No se encontró intercambio ATT/GATT utilizable ni mapa de servicios GATT del AUT212 en las capturas. Esto no demuestra que el producto nunca use BLE.
- La actualización de firmware, ANC, EQ dentro del auricular, modo gaming/baja latencia y controles propietarios siguen sin documentar y no deben invocarse con comandos adivinados.
