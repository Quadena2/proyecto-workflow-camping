-- =====================================================================
--  DATOS INICIALES - FLUJO "SITIO DE CAMPING"
--  Se ejecuta en cada arranque (spring.sql.init.mode=always).
--  Cada INSERT usa ON CONFLICT DO NOTHING para ser idempotente:
--  si la fila ya existe, PostgreSQL la ignora en vez de lanzar error.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. USUARIOS DE PRUEBA (hashes BCrypt reales, strength 10)
--    Credenciales para probar login:
--      admin         / admin123      (ADMIN)
--      user1         / user123       (CAMPISTA)
--      user2         / user123       (CAMPISTA)
--      recepcion1    / recepcion123  (RECEPCION)
--      almacen1      / almacen123    (ALMACEN)
--      guardaparque1 / guarda123     (GUARDAPARQUE)
-- ---------------------------------------------------------------------
INSERT INTO usuarios (username, password_hash, nombre_completo, email, rol)
VALUES
    ('admin',         '$2a$10$wyfLiR5YprZalIpdIhUkk.ofDW9rbt4gQP1jwtncdYf1Yv/mTvKBa', 'Raul Salmon',          'admin@admin.com',       'ADMIN'),
    ('user1',         '$2a$10$SdjuGkRY9LVrg6.gyFj53e3.O5F9V5s96ktpVQQWOFiNVBJVCCvXG', 'Rin Yoshimoto',        'user1@user.com',        'CAMPISTA'),
    ('user2',         '$2a$10$SdjuGkRY9LVrg6.gyFj53e3.O5F9V5s96ktpVQQWOFiNVBJVCCvXG', 'Mateo Rios',           'user2@user.com',        'CAMPISTA'),
    ('recepcion1',    '$2a$10$Xe8q25y.Z80ECZPgB.xoteGMR3Ync0pFt/kYtFg8VBfo3OMp1tV9e', 'Luis Tulpa',           'recep@recep.com',       'RECEPCION'),
    ('almacen1',      '$2a$10$0.MaeyPd.mo7hkB6f159eeFXCB2iLOv.gpK601ZzryflB2.LiEs6G', 'Carla Almacen',        'almacen@campamento.com','ALMACEN'),
    ('guardaparque1', '$2a$10$7BrwQ0W2IrE81IwWwu5fZOW/uHcbcziJgIJK41xt.7MUy.w9MK/sK', 'Gabriel Guardaparque', 'guarda@campamento.com', 'GUARDAPARQUE')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------
-- 2. FLUJO PRINCIPAL (plantilla)
-- ---------------------------------------------------------------------
INSERT INTO flujos (codigo, nombre, descripcion, estado, creado_por)
VALUES (
    'CAMPING_RESERVA',
    'Flujo de reserva de camping',
    'Solicitud de reserva, validacion de cupo y pago, preparacion de kit de equipo, check-in, inspeccion de salida y cobro de penalidad.',
    'ACTIVO',
    (SELECT id FROM usuarios WHERE username = 'admin')
)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------
-- 3. PROCESOS (se insertan de atras hacia adelante para que
--    siguiente_proceso_id siempre apunte a un proceso ya existente)
-- ---------------------------------------------------------------------

-- 3.1 Nodos terminales (FIN)
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, orden, es_inicial, resultado_final)
VALUES
    ((SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'), 'FIN_RECHAZADO',  'Fin: Reserva rechazada',    'Reserva rechazada por falta de cupo o pago invalido.', 'FIN', 90, FALSE, 'RESERVA_RECHAZADA'),
    ((SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'), 'FIN_COMPLETADO', 'Fin: Estadia completada',   'Estadia finalizada sin danos ni faltantes.',           'FIN', 91, FALSE, 'ESTADIA_COMPLETADA'),
    ((SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'), 'FIN_CARGO',      'Fin: Completado con cargo', 'Estadia finalizada con recibo de penalidad cobrado.',  'FIN', 92, FALSE, 'COMPLETADO_CON_CARGO')
ON CONFLICT DO NOTHING;

-- 3.2 P6: Calculo y cobro de penalidad (RECEPCION) -> FIN_CARGO
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P6',
    'Calculo y cobro de penalidad',
    'Calcula el recargo por danos o faltantes y registra el recibo de penalidad.',
    'TAREA',
    'RECEPCION',
    6,
    FALSE,
    (SELECT id FROM procesos WHERE codigo = 'FIN_CARGO'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
    'Registrar pago de recargo',
    '{"pasos":[{"numero":1,"titulo":"Recibo de penalidad","campos":[
        {"nombre":"monto_penalidad","etiqueta":"Monto de penalidad","tipo":"number","requerido":true,"min":0},
        {"nombre":"motivo_penalidad","etiqueta":"Motivo del cargo","tipo":"textarea","requerido":true},
        {"nombre":"fecha_cobro","etiqueta":"Fecha de cobro","tipo":"date","requerido":true},
        {"nombre":"numero_recibo","etiqueta":"Numero de recibo","tipo":"text","requerido":true}
    ]}]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- 3.3 P5: Inspeccion de salida (GUARDAPARQUE) -> sale por condicion C3
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P5',
    'Inspeccion de salida (Check-out)',
    'Verifica el estado de la parcela y el equipo devuelto al finalizar la estadia.',
    'TAREA',
    'GUARDAPARQUE',
    5,
    FALSE,
    NULL,
    'Registrar inspeccion',
    '{"pasos":[{"numero":1,"titulo":"Inspeccion de salida","campos":[
        {"nombre":"estado_parcela","etiqueta":"Estado de la parcela","tipo":"textarea","requerido":true},
        {"nombre":"items_faltantes","etiqueta":"Detalle de danos o faltantes","tipo":"textarea","requerido":false}
    ]}]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- 3.4 P4: Check-in y asignacion de parcela (GUARDAPARQUE) -> P5
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P4',
    'Check-in y asignacion de parcela',
    'Registra el ingreso del campista y la parcela asignada. Al finalizar la estadia pasa a inspeccion.',
    'TAREA',
    'GUARDAPARQUE',
    4,
    FALSE,
    (SELECT id FROM procesos WHERE codigo = 'P5'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
    'Terminar estadia',
    '{"pasos":[{"numero":1,"titulo":"Registro de Check-in","campos":[
        {"nombre":"parcela_asignada","etiqueta":"Parcela asignada","tipo":"text","requerido":true},
        {"nombre":"fecha_hora_ingreso","etiqueta":"Fecha y hora de ingreso","tipo":"datetime-local","requerido":true},
        {"nombre":"observaciones_checkin","etiqueta":"Observaciones","tipo":"textarea","requerido":false}
    ]}]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- 3.5 P3: Preparacion de kit (ALMACEN) -> P4
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P3',
    'Preparacion de kit (carpas, bolsas, linternas)',
    'Verifica stock de equipo y prepara la orden de entrega.',
    'TAREA',
    'ALMACEN',
    3,
    FALSE,
    (SELECT id FROM procesos WHERE codigo = 'P4'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
    'Marcar kit listo',
    '{"pasos":[{"numero":1,"titulo":"Orden de entrega de equipo","campos":[
        {"nombre":"stock_verificado","etiqueta":"Stock verificado","tipo":"boolean","requerido":true},
        {"nombre":"items_preparados","etiqueta":"Items preparados","tipo":"multiselect","requerido":true,
         "opciones":["Carpa","Bolsa de dormir","Linterna","Colchoneta","Cocinilla"]},
        {"nombre":"numero_orden_entrega","etiqueta":"Numero de orden de entrega","tipo":"text","requerido":true}
    ]}]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- 3.6 P2: Validacion de cupo y comprobante de pago (RECEPCION) -> sale por condicion C1
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P2',
    'Revision y validacion de cupo y pago',
    'Verifica disponibilidad de la parcela y validez del comprobante de pago.',
    'TAREA',
    'RECEPCION',
    2,
    FALSE,
    NULL,
    'Registrar validacion',
    '{"pasos":[{"numero":1,"titulo":"Validacion de cupo y pago","campos":[
        {"nombre":"monto_verificado","etiqueta":"Monto verificado","tipo":"number","requerido":false,"min":0},
        {"nombre":"observacion_recepcion","etiqueta":"Observaciones","tipo":"textarea","requerido":false}
    ]}]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- 3.7 P1: Solicitud de reserva (CAMPISTA, proceso inicial multipaso) -> P2
INSERT INTO procesos (flujo_id, codigo, nombre, descripcion, tipo, rol_responsable, orden, es_inicial, siguiente_proceso_id, etiqueta_accion, formulario)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'P1',
    'Solicitar reserva',
    'Ingreso de fechas, parcela y equipo con soporte de borrador (Atras/Siguiente).',
    'TAREA',
    'CAMPISTA',
    1,
    TRUE,
    (SELECT id FROM procesos WHERE codigo = 'P2'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
    'Confirmar solicitud',
    '{"pasos":[
        {"numero":1,"titulo":"Fechas de estadia","campos":[
            {"nombre":"fecha_ingreso","etiqueta":"Fecha de ingreso","tipo":"date","requerido":true},
            {"nombre":"fecha_salida","etiqueta":"Fecha de salida","tipo":"date","requerido":true},
            {"nombre":"cantidad_personas","etiqueta":"Cantidad de personas","tipo":"number","requerido":true,"min":1,"max":8}
        ]},
        {"numero":2,"titulo":"Seleccion de parcela","campos":[
            {"nombre":"parcela","etiqueta":"Parcela","tipo":"select","requerido":true,
             "opciones":["A-01 Bosque","A-02 Bosque","B-01 Rio","B-02 Rio","C-01 Mirador"]},
            {"nombre":"tipo_alojamiento","etiqueta":"Tipo de alojamiento","tipo":"select","requerido":true,
             "opciones":["Carpa","Casa rodante","Hamaca"]}
        ]},
        {"numero":3,"titulo":"Equipo y comprobante de pago","campos":[
            {"nombre":"alquila_equipo","etiqueta":"Alquila equipo de camping?","tipo":"boolean","requerido":true},
            {"nombre":"equipo_solicitado","etiqueta":"Equipo solicitado","tipo":"multiselect","requerido":false,
             "opciones":["Carpa","Bolsa de dormir","Linterna","Colchoneta","Cocinilla"]},
            {"nombre":"comprobante_pago","etiqueta":"Numero de comprobante de pago","tipo":"text","requerido":true}
        ]}
    ]}'::jsonb
)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------
-- 4. CONDICIONES (rombos de decision)
-- ---------------------------------------------------------------------

-- C3: Danos o faltantes? (MANUAL al completar P5)
INSERT INTO condiciones (flujo_id, codigo, pregunta, tipo_evaluacion, campo_evaluado, proceso_origen_id)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'C3',
    'Danos o faltantes?',
    'MANUAL',
    NULL,
    (SELECT id FROM procesos WHERE codigo = 'P5'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'))
)
ON CONFLICT DO NOTHING;

-- C2: Alquila equipo de camping? (AUTOMATICA sobre datos.alquila_equipo, encadenada desde C1)
INSERT INTO condiciones (flujo_id, codigo, pregunta, tipo_evaluacion, campo_evaluado, proceso_origen_id)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'C2',
    'Alquila equipo de camping?',
    'AUTOMATICA',
    'alquila_equipo',
    NULL
)
ON CONFLICT DO NOTHING;

-- C1: Cupo y pago validos? (MANUAL al completar P2)
INSERT INTO condiciones (flujo_id, codigo, pregunta, tipo_evaluacion, campo_evaluado, proceso_origen_id)
VALUES (
    (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'),
    'C1',
    'Cupo y pago validos?',
    'MANUAL',
    NULL,
    (SELECT id FROM procesos WHERE codigo = 'P2'
        AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA'))
)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------
-- 5. OPCIONES / RAMAS DE CADA CONDICION (regla XOR: proceso o condicion)
-- ---------------------------------------------------------------------

-- Ramas de C1 (Cupo y pago validos?)
INSERT INTO condicion_opciones (condicion_id, valor, etiqueta, orden, proceso_destino_id, condicion_destino_id, requiere_comentario)
VALUES
    (
        (SELECT id FROM condiciones WHERE codigo = 'C1' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'CORREGIR',
        'Error corregible (devolver al campista)',
        1,
        (SELECT id FROM procesos WHERE codigo = 'P1' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        TRUE
    ),
    (
        (SELECT id FROM condiciones WHERE codigo = 'C1' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'RECHAZAR',
        'Sin cupo / Invalido',
        2,
        (SELECT id FROM procesos WHERE codigo = 'FIN_RECHAZADO' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        TRUE
    ),
    (
        (SELECT id FROM condiciones WHERE codigo = 'C1' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'APROBAR',
        'Aprobado',
        3,
        NULL,
        (SELECT id FROM condiciones WHERE codigo = 'C2' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        FALSE
    )
ON CONFLICT DO NOTHING;

-- Ramas de C2 (Alquila equipo de camping? - evaluacion automatica)
INSERT INTO condicion_opciones (condicion_id, valor, etiqueta, orden, proceso_destino_id, condicion_destino_id, requiere_comentario)
VALUES
    (
        (SELECT id FROM condiciones WHERE codigo = 'C2' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'true',
        'Si, alquila equipo',
        1,
        (SELECT id FROM procesos WHERE codigo = 'P3' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        FALSE
    ),
    (
        (SELECT id FROM condiciones WHERE codigo = 'C2' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'false',
        'No (salto directo a check-in)',
        2,
        (SELECT id FROM procesos WHERE codigo = 'P4' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        FALSE
    )
ON CONFLICT DO NOTHING;

-- Ramas de C3 (Danos o faltantes?)
INSERT INTO condicion_opciones (condicion_id, valor, etiqueta, orden, proceso_destino_id, condicion_destino_id, requiere_comentario)
VALUES
    (
        (SELECT id FROM condiciones WHERE codigo = 'C3' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'NO',
        'No, todo en orden',
        1,
        (SELECT id FROM procesos WHERE codigo = 'FIN_COMPLETADO' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        FALSE
    ),
    (
        (SELECT id FROM condiciones WHERE codigo = 'C3' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        'SI',
        'Si, hay danos o faltantes',
        2,
        (SELECT id FROM procesos WHERE codigo = 'P6' AND flujo_id = (SELECT id FROM flujos WHERE codigo = 'CAMPING_RESERVA')),
        NULL,
        TRUE
    )
ON CONFLICT DO NOTHING;
