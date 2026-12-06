# Design system de Expedita

Base: el logo (gato asomando de una carpeta, `docs/marca/`). Estilo: tinta y papel, líneas finas en vez de sombras, un solo acento. Objetivo: comodidad para procuradores que la usan todo el día.
Lienzo de referencia (mockups): https://claude.ai/artifact/3cFeSK5sdrmjkSGpBRPx9Y

## Colores

| Token | Claro | Oscuro | Uso |
|---|---|---|---|
| Tinta | #151B2E | #ECEAE4 | texto principal, botón principal, marca |
| Papel | #F6F4EF | #0E1220 | fondo de la app |
| Hoja | #FFFFFF | #161B2B | tarjetas, campos, superficies |
| Hoja hundida | #EFECE5 | #1C2233 | hover, fondos secundarios |
| Línea | #E4E0D6 | #2A3145 | separadores, bordes de tarjeta |
| Borde de control | #D6D1C5 | #3A4259 | botón contorno, campos |
| Grafito | #6E6A62 | #9EA3B0 | texto secundario |
| Texto cuerpo | #45423C | #C9CBD2 | texto de párrafos |
| Sello | #2F4A7A | #8FA8D8 | enlaces, foco, selección, info |
| Lacre | #A8321F | #F08A78 | vencido, destructivo, error |
| Ámbar punto / texto | #D27A1C / #94520A | #E9A050 / #E9A050 | vence hoy, advertencia |
| Musgo | #3D6B4F | #7FB894 | cumplido, éxito |
| Barra lateral | #151B2E (fondo), texto #B9BDC9, activo fondo #252C42 texto #F6F4EF, grupo #7F8598 | igual | navegación de escritorio |

Material 3: primary = Tinta, onPrimary = Papel, secondary/tertiary = Sello, background = Papel, surface = Hoja, outline = Borde de control, outlineVariant = Línea, error = Lacre. Contenedores suaves: mezcla ~10 % del color sobre Hoja (sin colores chillones).

Nada de degradados, sombras grandes ni píldoras de colores. Elevación 0 en tarjetas: borde 1 dp Línea.

## Tipografía

- **Newsreader** (serif): logotipo, títulos de página (displaySmall 34–42 sp, headlineSmall 22–24 sp, titleLarge 20–22 sp). Peso 400–500.
- **Geist** (sans): toda la interfaz. bodyLarge 16 sp, bodyMedium 15 sp, bodySmall 13 sp, labelLarge 14 sp/500, labelMedium 13 sp, labelSmall 12 sp.
- **Geist Mono**: números de expediente, horas, contadores, atajos (estilo `Mono` propio, 13–14 sp).

## Forma y medidas

- Radios: 8 dp controles, 10–12 dp tarjetas, 24 dp FAB tipo píldora.
- Objetivos táctiles: 40 dp escritorio, 48 dp celular (nunca menos de 44 en celular).
- Espacios: múltiplos de 4 (4, 8, 12, 16, 20, 24, 32, 48).
- Ancho máximo de contenido: 1080 dp, centrado.

## Componentes

- **Botón principal**: fondo Tinta, texto Papel, alto 40/48, radio 8. Uno solo por pantalla.
- **Botón contorno**: fondo Hoja, borde 1 dp Borde de control, texto Tinta.
- **Botón texto**: texto Sello.
- **Destructivo**: contorno con texto Lacre.
- **Estado de plazo**: punto de 8 dp + palabra, del mismo color. Vencido (Lacre), Vence hoy (Ámbar), Próximo (aro de 1.5 dp en texto cuerpo, sin relleno), Cumplido (Musgo). Siempre con texto ("Vencido ayer", "Vence hoy", "Lun 7 · faltan 2 días hábiles").
- **Fila de plazo**: estado (≈150 dp) | título 16 sp/500 + línea secundaria (expediente en Mono · juzgado, en Grafito) | acciones visibles "Hecho" (con check) y "Posponer". En celular: tarjeta Hoja con borde, acciones a lo ancho de 44–48 dp.
- **Captura rápida**: barra de 52 dp, Hoja con borde, ícono +, texto "Pega una notificación o escribe lo que hiciste…" y atajo `Ctrl K` en Mono. Abre registrar / buscador.
- **Barra lateral** (escritorio, ≥ 840 dp): fondo Tinta, logo arriba, ítems de 40 dp con ícono + palabra + contador a la derecha, grupos en mayúsculas pequeñas, usuario abajo con avatar en Sello.
- **Barra inferior** (celular): fondo Hoja, borde superior Línea, 4 destinos con ícono 22 dp + etiqueta, insignia de conteo en Lacre.
- **Aviso (snackbar)**: fondo Tinta, texto Papel, acción "Deshacer" subrayada. Preferir deshacer a confirmar.
- **Estado vacío**: símbolo de Michi (o ilustración existente) + frase serif + línea en Grafito.
- **Pestañas**: subrayado de 2 dp Tinta bajo la activa; inactivas en Grafito.
- **Campos**: alto 44 dp, Hoja, borde Borde de control, foco borde 1.5 dp Sello. Etiqueta arriba 13 sp/500.

## Distribución de Hoy

1. Fecha (Grafito) · saludo serif "Buenos días, Rosa." · resumen en una frase ("Dos cosas que atender hoy. Lo demás está en orden.") · botón principal "Registrar acción".
2. Captura rápida.
3. **Atender ahora**: vencidos + vencen hoy, como tarjetas con acciones.
4. **Esta semana**: franja de 7 días (fin de semana y feriados atenuados) + filas de próximos con "Abrir".
5. Columna derecha (escritorio) / debajo (celular): **Nuevo en el SINOE** con "Definir plazo", y **Audiencias**.

## Responsivo

Cuatro clases de ancho (medidas sobre el ancho de la ventana), expuestas como `LocalClaseAncho` (`ClaseAncho.COMPACTO/MEDIO/AMPLIO/MUY_AMPLIO`). `LocalAnchoAmplio` se mantiene y equivale a `>= AMPLIO`.

| Clase | Ancho | Navegación | Margen lateral | Contenido |
|---|---|---|---|---|
| Compacto | < 600 dp (celular) | barra inferior (4 destinos + «Más») y barra superior con logo + buscar | 16 dp | una columna; filas como tarjetas; acciones a lo ancho (48 dp); diálogos a pantalla completa |
| Medio | 600–839 dp (tablet vertical, ventana angosta) | riel lateral de 80 dp en tinta: ícono + etiqueta corta, contador en insignia | 24 dp | una columna; filas en formato de lista; grillas de 2 columnas; diálogos centrados de 560 dp máx. |
| Amplio | 840–1279 dp (laptop) | barra lateral de 248 dp | 40 dp | Hoy y Ficha en 2 columnas (principal + 300 dp); ancho máx. 1080 dp |
| Muy amplio | ≥ 1280 dp | barra lateral | 56 dp | igual que amplio; Expedientes puede mostrar lista + detalle; ancho máx. 1200 dp |

Reglas:
- Ningún texto ni botón se corta: títulos hasta 2 líneas con «…», líneas secundarias 1 línea con «…».
- Tablas → tarjetas apiladas en compacto (cada celda como «Etiqueta: valor»).
- Encabezado de página: título a la izquierda y acciones a la derecha; en compacto las acciones bajan debajo del título, y solo queda una acción principal visible (las demás en un menú «⋯»).
- Una sola acción «Registrar acción» por pantalla: en compacto es el botón flotante/encabezado, no se repite en la barra superior.
- Objetivos táctiles: 48 dp en compacto, 40 dp en el resto.
- Formularios: campos a lo ancho en compacto; en medio y amplio, 2 columnas cuando son campos cortos (fecha + hora, número + juzgado).
- Diálogos: en compacto, pantalla completa con barra superior «Cerrar / Guardar».

## Voz

Frases cortas, segunda persona, sin alarmas. Decir qué pasó y qué hacer.
