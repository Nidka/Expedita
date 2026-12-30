-- Actuaciones leídas de la ficha del CEJ que copia el usuario. Sirven para detectar qué es nuevo.
-- El captcha y la validación del CEJ los hace una persona; aquí no se guardan esos datos.
create table if not exists movimientos_cej (
  id uuid primary key default gen_random_uuid(),
  org_id uuid not null references organizaciones(id) on delete cascade,
  expediente_id uuid not null references expedientes(id) on delete cascade,
  huella text not null check (char_length(huella) between 1 and 40),
  tipo text not null check (tipo in ('resolucion', 'ingreso')),
  fecha date not null,
  acto text,
  resolucion text,
  sumilla text,
  creado_en timestamptz not null default now(),
  -- Dos personas pueden leer la misma ficha a la vez: cada actuación se guarda una sola vez
  unique (org_id, expediente_id, huella)
);

alter table movimientos_cej enable row level security;
create policy movimientos_cej_ver on movimientos_cej for select using (org_id in (select mis_orgs()));
create policy movimientos_cej_crear on movimientos_cej for insert with check (
  org_id in (select mis_orgs())
  and exists (select 1 from expedientes e where e.id = expediente_id and e.org_id = movimientos_cej.org_id)
);
create policy movimientos_cej_eliminar on movimientos_cej for delete using (es_admin(org_id));
-- Sin «update»: una actuación leída no se modifica
grant select, insert, delete on movimientos_cej to authenticated;
