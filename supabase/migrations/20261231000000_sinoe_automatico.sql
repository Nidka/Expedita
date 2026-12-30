-- Avisos del SINOE sin tener la app abierta: el script de Google del estudio, autorizado una sola vez,
-- los envía aquí con la clave de integración (64 caracteres, la misma del recordatorio diario).

-- Última revisión. Va aparte de config_org para que cada revisión no genere un registro de auditoría.
create table if not exists sinoe_revisiones (
  org_id uuid primary key references organizaciones(id) on delete cascade,
  revisado_en timestamptz not null default now()
);
alter table sinoe_revisiones enable row level security;
create policy sinoe_revisiones_ver on sinoe_revisiones for select using (org_id in (select mis_orgs()));
grant select on sinoe_revisiones to authenticated;

-- p_avisos: [{ id, fecha (ISO 8601), asunto, texto }], como máximo 100 por llamada.
-- Hace lo mismo que importarAvisosSinoe en las apps: un aviso por correo, sin plazo hasta que alguien lo defina.
create or replace function public.registrar_avisos_sinoe(p_token text, p_avisos jsonb)
returns jsonb
language plpgsql volatile security definer set search_path = public
as $$
declare
  v_org uuid;
  v_nombre text;
  v_aviso jsonb;
  v_asunto text;
  v_texto text;
  m text[];
  v_numero text;
  v_exp uuid;
  v_codigo text;
  v_id uuid;
  v_nuevas jsonb := '[]'::jsonb;
  v_repetidas int := 0;
  v_sin_numero int := 0;
begin
  if p_token is null or length(p_token) < 32 then
    raise exception 'No autorizado';
  end if;
  select c.org_id, o.nombre into v_org, v_nombre
  from config_org c join organizaciones o on o.id = c.org_id
  where c.token_integracion = p_token;
  if v_org is null then
    raise exception 'No autorizado';
  end if;
  if p_avisos is null or jsonb_typeof(p_avisos) <> 'array' or jsonb_array_length(p_avisos) > 100 then
    raise exception 'Lista de avisos no válida';
  end if;

  for v_aviso in select a from jsonb_array_elements(p_avisos) a order by a->>'fecha' loop
    if coalesce(v_aviso->>'id', '') = '' then
      continue;
    end if;
    if exists (select 1 from notificaciones where org_id = v_org and origen_ref = v_aviso->>'id') then
      v_repetidas := v_repetidas + 1;
      continue;
    end if;
    v_asunto := btrim(coalesce(v_aviso->>'asunto', ''));
    v_texto := coalesce(v_aviso->>'texto', '');
    -- Mismo formato y normalización que numero-expediente.ts
    m := regexp_match(v_asunto || E'\n' || v_texto,
      '(\d{1,5})\s*-\s*(\d{4})\s*-\s*(\d{1,3})\s*-\s*(\d{4})\s*-\s*([A-Za-z]{2})\s*-\s*([A-Za-z]{2})\s*-\s*(\d{1,2})');
    if m is null then
      v_sin_numero := v_sin_numero + 1;
      continue;
    end if;
    v_numero := concat_ws('-', lpad(m[1], 5, '0'), m[2], m[3]::int::text, m[4], upper(m[5]), upper(m[6]), lpad(m[7], 2, '0'));

    insert into expedientes (org_id, numero, via, estado, origen)
    values (v_org, v_numero,
      case upper(m[6]) when 'LA' then 'lab-ord' when 'CA' then 'cont-adm' when 'PE' then 'pen-ncpp'
        when 'CI' then 'civ-con' when 'CO' then 'civ-con' else 'otra' end,
      'activo', 'Notificación')
    on conflict (org_id, numero) do nothing;
    select id, codigo into v_exp, v_codigo from expedientes where org_id = v_org and numero = v_numero;

    v_id := null;
    insert into notificaciones (org_id, expediente_id, numero, asunto, recibido, casilla, texto, origen, origen_ref)
    values (v_org, v_exp, v_numero, coalesce(nullif(v_asunto, ''), 'Aviso del SINOE'),
      ((v_aviso->>'fecha')::timestamptz at time zone 'America/Lima')::date, true, left(v_texto, 20000), 'gmail', v_aviso->>'id')
    on conflict (org_id, origen_ref) do nothing
    returning id into v_id;
    -- La app pudo registrarlo en el mismo instante
    if v_id is null then
      v_repetidas := v_repetidas + 1;
    else
      v_nuevas := v_nuevas || jsonb_build_object('asunto', coalesce(nullif(v_asunto, ''), 'Aviso del SINOE'),
        'expediente', coalesce(v_codigo || ' · ', '') || v_numero);
    end if;
  end loop;

  insert into sinoe_revisiones (org_id) values (v_org)
  on conflict (org_id) do update set revisado_en = now();

  return jsonb_build_object('estudio', v_nombre, 'nuevas', v_nuevas, 'repetidas', v_repetidas, 'sin_numero', v_sin_numero,
    'correos', coalesce((select jsonb_agg(mi.email) from miembros mi where mi.org_id = v_org), '[]'::jsonb));
end $$;

revoke execute on function public.registrar_avisos_sinoe(text, jsonb) from public;
grant execute on function public.registrar_avisos_sinoe(text, jsonb) to anon, authenticated;
