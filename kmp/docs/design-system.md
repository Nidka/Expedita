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

## Anatomías de pantalla (plantillas)

Toda pantalla usa una de estas 6 plantillas (ver tablero «Anatomías de pantalla» del lienzo). Zonas fijas: título arriba a la izquierda, acción principal arriba a la derecha (abajo en celular), filtros bajo el título.

1. **Tablero** (Hoy, Panel, Reportes): encabezado (fecha, título serif, resumen) + 1 acción principal · captura rápida · bloque urgente (tarjetas con acciones) · bloque próximo (filas) · columna de contexto de 300 dp a la derecha desde AMPLIO; en compacto/medio va al final.
2. **Lista con detalle** (Expedientes, Notificaciones/Bandeja, Escritos, Visitas): título + cantidad · acción principal (en compacto: botón flotante abajo a la derecha, 56 dp, Tinta) · barra de herramientas (buscar en la lista, chips de filtro, orden, contador) · filas uniformes (estado · título · dato clave; seleccionada en Hoja hundida) · desde MUY_AMPLIO, panel de detalle a la derecha (420 dp) sin salir de la lista; en el resto, el detalle abre pantalla nueva. La lista conserva filtro y posición al volver.
3. **Detalle** (Ficha de expediente, Audiencia, Avance): ruta de regreso («Expedientes / 00123-…»; en compacto flecha atrás en la barra superior) · identidad (título serif, número Mono, estado) · acción principal + «⋯» (en compacto, barra fija abajo) · pestañas (desplazables en compacto) · contenido en bloques · columna de datos clave de 300 dp desde AMPLIO (en compacto, franja plegable arriba).
4. **Formulario** (Registrar acción, Nuevo/Editar expediente, Definir plazo, Programar audiencia): desde MEDIO, **panel lateral derecho de 480 dp** sobre la pantalla actual (velo Tinta 12 %), con título + Cerrar arriba, secciones con título, campos cortos en pares, ayuda en vivo en Sello, **barra fija abajo** Cancelar + Guardar (Guardar deshabilitado hasta que esté completo). En compacto: pantalla completa, Cerrar arriba, Guardar abajo.
5. **Calendario** (Agenda, Ronda, Visitas planificadas): título con el rango · navegación ← Hoy → + selector Semana/Mes/Lista + acción · rejilla con bloques de borde izquierdo de color (feriados rayados, fin de semana atenuado) · leyenda. En compacto siempre vista Lista agrupada por día con la franja de la semana arriba.
6. **Ajustes** (Ajustes, Cuenta, Equipo, Integraciones, Plazos): índice de secciones a la izquierda (220 dp) desde MEDIO; en compacto lista de secciones que abre cada una · título + explicación · filas «nombre + explicación | control» · zona delicada al final en Lacre. Guardado automático con aviso.

Estados en el lugar del contenido: **cargando** = filas fantasma del mismo alto (brillo suave 1.4 s, sin brillo si se reduce el movimiento); **vacío** = ícono de línea 32 dp en Grafito + frase serif + línea Grafito + acción opcional; **error** = ícono en Lacre + qué pasó + «Reintentar».

**Sin ilustraciones**: no se usan las imágenes de Michi (gatos). Solo íconos de línea y el símbolo de la marca.

## Movimiento

| Token | Duración | Curva | Uso |
|---|---|---|---|
| Instante | 120 ms | estándar `CubicBezierEasing(0.2f, 0f, 0f, 1f)` | hover, presionar (escala 0.98), foco, color de chips |
| Corto | 200 ms | estándar | plegar/desplegar, menú «⋯», fundidos, filas que entran/salen (`animateItem`) |
| Medio | 280 ms entrada / 200 ms salida | entrada `(0.05, 0.7, 0.1, 1)`, salida `(0.3, 0, 0.8, 0.15)` | cambio de pantalla (fundido + 8 dp hacia arriba), panel lateral (desde la derecha), diálogos (fundido + escala 0.96→1), aviso inferior (sube 16 dp) |
| Contadores | 200 ms | estándar | `AnimatedContent` vertical en números |

Nada rebota y nada pasa de 300 ms. Si el sistema pide reducir movimiento, solo fundidos.

## Accesibilidad

Pantalla **Ajustes → Accesibilidad** (también en el menú de la cuenta y con atajo `Ctrl ,`), guardado en el dispositivo y aplicado al instante con vista previa:

- **Tamaño del texto**: 90 %, 100 %, 115 %, 130 % (escala de fuente global, sin cortar textos: todo con maxLines + «…» o que crezca).
- **Tema**: Sistema / Claro / Oscuro.
- **Contraste alto**: Grafito → #3F3B35, Línea → #B8B2A5, bordes de control 1.5 dp, texto secundario nunca por debajo de 7:1; en oscuro, equivalentes.
- **Reducir movimiento**: Sistema / Sí / No (si Sí, solo fundidos de 120 ms).
- **Espaciado**: Cómodo (por defecto) / Compacto (filas −25 %, solo en escritorio).
- **Subrayar enlaces** siempre.
- **Objetivos grandes**: botones y filas de 48 dp también en escritorio.
- **Foco visible**: anillo de 2 dp en Sello alrededor de todo lo enfocable con teclado (siempre activo; no es opción).

Siempre: todo ícono suelto tiene nombre accesible (contentDescription), estados con palabra además del color, orden de tabulación lógico, Esc cierra paneles/diálogos, los avisos se anuncian (liveRegion).

## Entrada tranquila (no saturar)

Al abrir la app se ve **solo lo que hay que hacer hoy**. Reglas:

- **Hoy** muestra, en este orden y nada más: saludo + resumen de una frase · captura rápida · «Atender ahora» (máx. 3, luego «Ver los N») · «Esta semana» (franja + máx. 5) · columna derecha con «Nuevo en el SINOE» (máx. 2) y «Próxima audiencia» (1). Todo lo demás (seguimiento, métricas, últimas acciones, primeros pasos) va a **Panel** o a un bloque plegado «Más de tu día» cerrado por defecto.
- Si no hay nada urgente, «Atender ahora» se reemplaza por una sola línea serena («Nada urgente hoy»), no por un bloque vacío.
- **Sin avisos automáticos al entrar** (nada de snackbar «Llegó 1 aviso…»): basta la insignia del menú.
- **Bienvenida**: máximo 3 pasos, solo la primera vez, saltable; después, una tarjeta pequeña y descartable «Empieza aquí» en Hoy.
- **Navegación**: 4 destinos principales siempre visibles (Hoy, Notificaciones, Agenda, Expedientes). El resto en dos grupos plegables, recordando su estado: «Herramientas» (Registrar, Escritos, Calculadora, Visitas, Ronda CEJ) y «Estudio» (Panel, Reportes, Equipo, Ajustes). Ayuda y la cuenta abajo.
- Cada pantalla: una acción principal, máximo 2 niveles de información visibles; lo avanzado detrás de «Más opciones» o «⋯».
- Animación de entrada de Hoy: los bloques aparecen en cascada (fundido + 8 dp, 40 ms entre bloques, total < 300 ms), solo la primera vez por sesión.

## Vida y guía (patrones de buena UX aplicados)

Referencia: «15 UX design examples worth stealing» (Appcues). Traducción a Expedita:

| Patrón (origen) | En Expedita |
|---|---|
| Deshacer en vez de confirmar (Gmail) | Toda acción reversible (Hecho, Atendida, Archivar, Posponer, Quitar) se ejecuta al instante con aviso «Deshacer» de 8 s. Confirmación solo para lo irreversible. |
| Ayuda en el momento justo (Slack, Netflix) | **Sugerencias contextuales** en línea, nunca modales: notificación sin plazo → «Sugerido: 5 días hábiles · vence vie 11 · Definir»; expediente sin movimiento 30+ días → «¿Revisar el CEJ?»; audiencia mañana → «Prepara: …». Se descartan y no vuelven. |
| Menú «/» (Notion) | **Paleta de comandos** `Ctrl K`: además de ir a pantallas, ejecuta acciones («Registrar acción», «Nuevo expediente», «Calcular plazo», «Programar audiencia», «Cambiar tema») y busca expedientes. En la captura rápida, escribir `/` abre la misma lista. Cada comando muestra su atajo. |
| Filtros por situación (Airbnb) | **Vistas rápidas** como chips arriba de las listas: «Vencen esta semana», «Sin movimiento +30 días», «Con audiencia próxima», «Nuevos del SINOE», con su cantidad. |
| Datos con significado (Spotify Wrapped) | **Tu semana** (lunes, en Hoy, descartable; y en Panel): «Cumpliste 14 plazos a tiempo · 0 vencidos · 3 audiencias», con mini gráfico de barras por día. |
| Racha que sirve a la meta (Duolingo) | **Días al día**: contador discreto de días seguidos sin plazos vencidos, junto al resumen de Hoy («12 días al día»), con hito sutil cada 7 días. Nunca culpa: si se rompe, solo vuelve a 0 sin mensaje negativo. |
| Confianza en flujos críticos (Stripe) | Validación en línea al salir del campo, mensajes que explican sin culpar («El número debe tener 23 caracteres: 00123-2024-0-1801-JR-CI-01»), formato automático del número de expediente al escribir. |
| Aprender haciendo (Loom) | «Empieza aquí» como **lista de pasos con barra de progreso**; cada paso lleva directo a hacerlo; al completar, se marca con animación y la tarjeta se va sola al terminar todo. |
| Expertos primero (Linear) | Atajos visibles en tooltips de botones (`Hecho · H`), navegación por teclado en listas (↑ ↓ Enter, `H` hecho, `P` posponer). |

### Componentes con vida

- **AnilloProgreso** (40–64 dp): progreso del día en Hoy («2 de 5 hechos»), trazo Tinta sobre Línea, anima al cambiar (280 ms).
- **BarrasSemana**: en la franja de la semana, una mini barra por día con la carga (plazos + audiencias), Lacre si hay vencidos.
- **Sparkline** en tarjetas de métricas de Panel/Reportes (tendencia 8 semanas).
- **CheckAnimado**: al marcar Hecho, el check se dibuja (trazo animado 280 ms) antes de plegar la fila.
- **TodoAlDia**: cuando no queda nada urgente, un estado sereno con check dibujado y frase serif («Todo al día. Buen trabajo.»), sin confeti.
- **PuntoNuevo**: punto Sello con pulso suave (2 ciclos y se detiene) en lo recién llegado del SINOE.
- **Iniciales** de responsables en círculo (color derivado del nombre dentro de una paleta sobria de 6 tonos apagados).
- **Tooltip** con texto + atajo, 400 ms de espera.
- **BarraProgreso** fina (2 dp, Sello) arriba del contenido mientras se sincroniza/guarda.

### Esqueletos de carga

Toda vista que carga datos muestra esqueletos con la **forma exacta** de su contenido (no un spinner): Hoy (encabezado, franja de 7 días, 3 filas, tarjetas laterales), listas (filas con estado, título y línea secundaria), Ficha (cabecera, pestañas, bloques), Agenda (rejilla), Panel (tarjetas de métrica). Brillo suave 1.4 s; estático si se reduce el movimiento. Aparecen solo si la carga tarda más de 150 ms (evitar parpadeo) y se reemplazan con fundido de 200 ms.

## Voz

Frases cortas, segunda persona, sin alarmas. Decir qué pasó y qué hacer.

## Ondas de tinta (cintas irregulares en haz)

Recurso visual de marca: cintas orgánicas que van juntas, en un haz por la franja central. Cada una tiene su carácter (gruesa, media o fina pero firme) y engorda en un punto distinto, como pinceladas. Se dibujan con código (`componentes/Ondas.kt`), no con imágenes.

- `OndasTinta(intensidad)`: `MARCADA` (12 cintas, 2,4–16 dp; por defecto) o `SUTIL` (14 cintas, 2–10 dp). El grosor va en dp, así nunca se ven pixeladas. `SEDA` (hilos que se tuercen, estilo cabecera de Word) queda como alternativa.
- `BandaOndas(fondo, …)`: fondo + ondas + velo del lado del texto y un leve desvanecido en el borde derecho. En anchos < 600 dp el velo cubre casi todo y las ondas quedan como textura.
- `SuperficieTinta { }`: lo de adentro usa la paleta oscura (texto claro, botones invertidos). Fondo: `colores.fondoBandaTinta`.
- Movimiento: deriva muy lenta (un ciclo por minuto); con «reducir movimiento» quedan quietas.
- Dónde: saludo de Hoy y panel de Acceso (≥ 840 dp) en `MARCADA`; «Tu semana» (tinta) y «Todo al día» (en claro, Grafito tenue) en `SUTIL`.
