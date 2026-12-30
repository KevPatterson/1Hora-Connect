# Hardware findings — 1Hora AUT212

## Identified product

- Product tested: 1Hora AUT212 true-wireless earbuds.
- Bluetooth name observed by the user: `1HORA-AUT212`.
- Bluetooth Classic BR/EDR activity was observed in HCI snoop captures from a Samsung Galaxy S24 FE.
- Remote HCI company identifier observed: `0x0642` (Bluetrum).
- Prior hardware research associated the product with the Bluetrum AB5716D family and Jinxuan Electronics. The HCI company identifier identifies a Bluetooth company namespace; by itself it does not prove the exact silicon or firmware revision.

## Behavior observed in the supplied captures

- HFP, A2DP and AVRCP traffic was present.
- The accessory sent the HFP vendor-specific battery command `+IPHONEACCEV=1,1,9` in the supplied sessions.
- With one earbud removed from the case at a time, the user observed that Samsung Bluetooth settings show the battery of the connected earbud. The HCI captures show the battery indication in both single-earbud sessions.
- AVRCP pass-through commands observed: Play `0x44`, Pause `0x46`, Forward `0x4B`, Backward `0x4C`.
- The user observed automatic connection from the charging case to the Samsung phone.

## Fuentes primarias del hardware

- [Página oficial de cumplimiento AUT212 de 1HORA](https://1hora.com/es/pages/aut212-pagina-de-cumplimiento-resolucion-737-subtel): identifica el producto AUT212, fabricante Jinxuan Electronics (Hong Kong) Co., Ltd., FCC ID `2A9HV-AUT212` y módulo AB5716D.
- [Página oficial de Bluetrum AB5716D](https://service.bluetrum.com/product/showproduct.php?id=701): describe capacidades de la familia de módulos, incluyendo BR/EDR/BLE y funciones DSP/EQ. Esta ficha sirve para conocer el potencial del módulo, no para afirmar que el firmware AUT212 expone todas esas funciones.
- [Bluetooth SIG — Assigned Numbers](https://www.bluetooth.com/specifications/assigned-numbers/): referencia para interpretar el Company Identifier HCI `0x0642` (Bluetrum) y el identificador de Apple `0x004C` usado por la extensión HFP `+IPHONEACCEV`.

## Important limits

- The two single-earbud sessions reported the same logical Bluetooth identity. The HFP battery event contains no left/right label. The app therefore displays the battery for the connected AUT212 endpoint; it does not pretend to expose two independent values at once.
- The case battery has not been observed in HFP or another public protocol in these captures.
- No usable ATT/GATT exchange or AUT212 GATT service map was found in the captures. This does not prove that the product never uses BLE.
- Firmware update, ANC, in-earbud EQ, gaming/low-latency and proprietary controls remain undocumented and must not be invoked with guessed commands.
