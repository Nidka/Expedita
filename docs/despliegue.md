# Despliegue de Expedita

Todo usa planes gratuitos, salvo el consumo de la IA (API de Claude).
Tiempo estimado: 45 a 60 minutos la primera vez.

## Todo en un lugar

| Qué | Dónde |
|---|---|
| Dirección y clave pública de Supabase, direcciones de las webs | `servicios.json` (lo leen React, Kotlin, el calendario y los comandos) |
| Claves secretas | `.env.servicios` (copia `.env.servicios.example`; Git lo ignora) |
| Avisos del SINOE y recordatorio diario | un solo script, `scripts/google/expedita-correo.gs` |

Comandos (necesitan Node 24.2 o más reciente; la primera vez, `npm install`):

| Comando | Qué hace |
|---|---|
| `npm run estado` | Revisa Supabase, las webs, GitHub y los respaldos. No cambia nada ni pide claves |
| `npm run local` | Expedita completa en esta PC, con datos de mentira y una cuenta de prueba (`-- --kmp` añade la versión Kotlin) |
| `npm run probar:local` | Prueba todos los servicios juntos en esta PC, sin tocar los publicados |
| `npm run verificar` | Tipos, estilo, pruebas, y que no se suban claves ni datos de clientes |
| `npm run respaldar` | Respaldo cifrado en `respaldos/` (`-- --abrir <archivo>` lo descifra) |
| `npm run migrar` | Aplica las migraciones que falten (`-- --ver` solo las muestra) |
| `npm run desplegar` | Verifica, compila, respalda, migra y publica, en ese orden (`-- --kmp` incluye Kotlin; `-- --simular` no publica) |

En Windows, si `npm run local` avisa que falta Visual C++: `winget install Microsoft.VCRedist.2015+.x64`.

### Publicar por primera vez con estos comandos

1. `npm run estado`: Supabase debe responder.
2. Copia `.env.servicios.example` como `.env.servicios` y completa `SUPABASE_DB_URL` y `RESPALDO_CLAVE`.
3. `npx wrangler login` (una vez).
4. `npm run desplegar -- --simular` y, si todo está bien, `npm run desplegar`.

> Un `git push` a `main` también publica la web React, pero **no** migra la base: antes ejecuta `npm run migrar`.

| Pieza | Servicio | Costo |
|---|---|---|
| Página web y calendario | Cloudflare Workers | Gratis (permite uso comercial) |
| Base de datos, acceso y funciones | Supabase | Gratis (500 MB) |
| Asistente de IA | API de Claude (Anthropic) | Pago por uso, con límite de gasto |
| Respaldo nocturno | GitHub Actions | Gratis en repositorio privado (2,000 min/mes) |

---

## Lista de control (estado al 5 de noviembre de 2026)

**Ya está hecho**

- [x] Proyecto de Supabase creado y migraciones aplicadas hasta `20261112000000_calendario.sql`.
- [x] Web publicada en Cloudflare Workers (https://expedita.n00345487.workers.dev). Cada `git push` la vuelve a publicar.
- [x] Acceso con contraseña, sin correo de confirmación (paso 7).
- [x] Calendario por suscripción (`/calendario/<clave>.ics`) atendido por el worker.

**Pendiente: tareas técnicas (las hace quien administra el sistema, una sola vez)**

1. [ ] **Repositorio privado** (paso 1). Es lo más urgente: el repositorio hoy es público.
2. [ ] **Cambiar la contraseña de la base de datos**: Supabase → **Project Settings → Database → Reset database password**.
   Guárdala en un gestor de contraseñas; no la pegues en chats ni en archivos del repositorio.
3. [ ] **Respaldo nocturno** (paso 6): dos secretos en GitHub y una prueba manual.
4. [ ] **IA** (paso 3), cuando se quiera activar el asistente.

**Pendiente: dentro de la aplicación (lo guía Expedita)**

Al entrar por primera vez, Expedita muestra un recorrido de bienvenida y, en **Hoy**, la tarjeta
**Primeros pasos** con el siguiente paso. La guía completa está en **Ayuda → Primeros pasos** y cada paso
se marca solo al completarlo:

1. Crear el estudio y tu contraseña.
2. Importar el cuadro de Excel (**Ajustes → Importar**).
3. Invitar al equipo (**Ajustes → Equipo**).
4. Revisar días inhábiles (**Ajustes → Plazos**).
5. Poner el membrete (**Escritos → Membrete**).
6. Opcionales: avisos del SINOE, recordatorio diario, Drive y calendario.

Cada pantalla tiene un botón **?** junto al título que explica cómo funciona.

---

## 1. GitHub (5 min)

1. En https://github.com/Nidka/Expedita → **Settings** → **General** → **Danger Zone** → **Change visibility** → **Make private**.
   Es obligatorio: los respaldos y el historial tendrán datos de clientes.

## 2. Supabase (15 min)

1. Entra a https://supabase.com con la cuenta de GitHub → **New project**.
   - Nombre: `expedita`
   - Región: **South America (São Paulo)**
   - Security: **Enable Data API** activado · **Automatically expose new tables** desactivado (el esquema otorga los permisos exactos) · **Enable automatic RLS** activado
   - Contraseña de la base de datos: genera una larga y **guárdala** (se usa para los respaldos).
2. Cuando termine de crearse, pon `SUPABASE_DB_URL` en `.env.servicios` y ejecuta `npm run migrar`
   (crea tablas, permisos por estudio, auditoría y feriados).
3. **Authentication → Sign In / Providers → Email**: deja activado *Email* y *Confirm email*.
4. **Authentication → URL Configuration**: en *Site URL* pon la dirección que te dé Cloudflare en el paso 4
   (por ejemplo `https://expedita.pages.dev`). Puedes volver a este paso al final.
5. **Project Settings → API**: copia
   - **Project URL** → `supabaseUrl` en `servicios.json`
   - **anon public** (o *publishable*) → `supabaseAnonKey` en `servicios.json`
   (la *service_role* NO se usa en la página; no la compartas).

## 3. Clave de la IA (10 min)

1. Entra a https://console.anthropic.com → **Billing**: carga saldo (5 USD alcanzan para empezar)
   y en **Limits** pon un límite mensual (por ejemplo 10 USD).
2. **API Keys → Create key** → nombre `expedita`. Copia la clave (empieza con `sk-ant-`).
3. Publica la función del asistente (desde esta PC, en la carpeta del proyecto):
   ```bash
   npx supabase login
   npx supabase link --project-ref <ID del proyecto>   # el ID está en la URL del panel de Supabase
   npx supabase secrets set ANTHROPIC_API_KEY=sk-ant-...
   npx supabase functions deploy asistente
   ```
   Opcional: `npx supabase secrets set MODELO_IA=claude-haiku-5-5` para gastar menos (por defecto usa Claude Opus 5.5).

## 4. Cloudflare Workers (10 min)

1. Entra a https://dash.cloudflare.com → **Workers & Pages → Create → Import a repository** → elige `Nidka/Expedita`.
2. Configuración de compilación:
   - Framework preset: **None**
   - Build command: `npm run build`
   - Deploy command: `npx wrangler deploy` (lee `wrangler.jsonc`: publica `dist/` y el worker del calendario)
3. **Environment variables** (Production):
   - `NODE_VERSION` = `24` (la conexión con Supabase ya va en `servicios.json`)
4. **Save and Deploy**. Al terminar te da la dirección (`https://expedita.<cuenta>.workers.dev`).
   Vuelve al paso 2.4 y pon esa dirección como *Site URL*.
5. Cada `git push` a `main` vuelve a publicar la página automáticamente.
6. Si algún día cambias de proyecto de Supabase, cambia solo `servicios.json` y vuelve a copiar el script de Google desde Ajustes.

## 5. Primer ingreso y equipo (5 min)

1. Abre la dirección de Cloudflare → escribe tu correo → **Primera vez: crear mi contraseña** → **Crear cuenta y entrar**.
2. Como eres la primera persona, la app te pide crear el estudio: serás **administradora**. Luego sigue la guía **Primeros pasos**.
3. **Ajustes → Equipo → Invitar**: agrega a las otras 3 personas (correo, nombre y rol).
   Avísales: entran con ese correo, eligen **Primera vez: crear mi contraseña** y quedan dentro del estudio automáticamente.
4. **Ajustes → Importar**: sube los dos Excel (`CUADRO DE EXPEDIEN.xlsx` como principal y el ACTUALIZADO como segundo),
   hoja **CASOS LABORALES** → **Revisar antes de importar** → **Importar**.

## 6. Respaldo nocturno (5 min)

En GitHub → **Settings → Secrets and variables → Actions → New repository secret**:

| Secreto | Valor |
|---|---|
| `SUPABASE_DB_URL` | Supabase → **Connect** → **Session pooler** → URI, reemplazando `[YOUR-PASSWORD]` por la contraseña del paso 2.1 |
| `RESPALDO_CLAVE` | Una frase larga que solo conozca el estudio. **Guárdala fuera de GitHub**: sin ella no se puede abrir el respaldo |

Pruébalo: **Actions → Respaldo nocturno → Run workflow**. Debe terminar en verde y dejar un archivo `.dump.enc`.

Para restaurar un respaldo:
```bash
openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -pass pass:'<RESPALDO_CLAVE>' -in expedita-AAAA-MM-DD.dump.enc -out respaldo.dump
pg_restore --no-owner --dbname '<SUPABASE_DB_URL>' respaldo.dump
```

## Opcional

- **Dominio propio** (`expedita.pe`): se compra en punto.pe (~S/ 100 al año) y se conecta en Cloudflare → el worker `expedita` → Settings → Domains & Routes.
- **Correos en español**: Supabase → Authentication → Email Templates.

## 7. Acceso sin correos (recomendado)

En Supabase → **Authentication → Sign In / Providers → Email** desactiva **Confirm email** y guarda.
Cada persona entra en la web con su correo → **Primera vez: crear mi contraseña** y queda dentro al instante.
Es seguro: solo ve datos quien fue invitado al estudio (Ajustes → Equipo); el resto no ve nada.

## 8. Correo propio para los enlaces de acceso (opcional)

El correo incluido en Supabase solo envía **2 correos por hora**. Para enviar desde Gmail (hasta 500 al día, gratis):

1. En la cuenta de Gmail: **myaccount.google.com → Seguridad → Verificación en 2 pasos** (activarla si no lo está).
2. **myaccount.google.com/apppasswords** → nombre `Expedita` → **Crear**. Copia la clave de 16 letras (es distinta a la contraseña de Gmail; se puede revocar cuando quieras).
3. Supabase → **Authentication → Emails → SMTP Settings** → **Enable Custom SMTP**:

| Campo | Valor |
|---|---|
| Sender email | tu Gmail |
| Sender name | `Expedita` |
| Host | `smtp.gmail.com` |
| Port | `587` |
| Username | tu Gmail |
| Password | la clave de 16 letras del paso 2 |

4. Supabase → **Authentication → Rate Limits** → *Rate limit for sending emails*: súbelo a **30** por hora.

Además, cada persona puede crear su contraseña en **Mi cuenta** (clic en su nombre, abajo a la izquierda) y entrar con «Usar mi contraseña» sin depender del correo.

## 9. Avisos del SINOE desde Gmail y documentos del Drive

Ambos se conectan desde la app (**Ajustes → SINOE** y **Ajustes → Drive**), cada uno con un script de Google
que se instala una sola vez en la cuenta correspondiente. La app muestra los pasos y el botón «Copiar script».

- **SINOE**: se autoriza una vez y Google revisa el correo cada 5 minutos, aunque la app esté cerrada. Cada aviso entra a la
  bandeja con su expediente (sin duplicados) y el equipo recibe un correo. Luego se usa «Definir plazo» para elegir el acto y
  calcular el vencimiento. El mismo script envía el recordatorio diario. Requiere la migración `20261231000000_sinoe_automatico.sql`.
- **Drive**: cada expediente muestra los archivos de la carpeta de su cliente (se empareja por nombre).

Los scripts están en `scripts/google/`. El de Drive solo lee. El del correo (SINOE y recordatorio) lee los avisos y escribe al equipo; no borra ni modifica correos. El de Drive va aparte para no pedir acceso al Drive a quien solo usa el correo.
