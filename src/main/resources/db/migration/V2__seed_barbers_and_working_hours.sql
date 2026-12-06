INSERT INTO barbeiro (nome, tentativas_login_falhas)
VALUES
    ('Marcos', 0),
    ('Theo', 0),
    ('Joao', 0),
    ('Thiago', 0);

INSERT INTO horario_trabalho (
    barbeiro_id,
    dia_semana,
    horario_inicio,
    hora_fim,
    inicio_almoco,
    fim_almoco
)
SELECT
    barbeiro.id,
    dias.dia_semana,
    TIME '08:00:00',
    TIME '18:00:00',
    TIME '12:00:00',
    TIME '13:00:00'
FROM barbeiro
CROSS JOIN (VALUES (1), (2), (3), (4), (5), (6)) AS dias(dia_semana)
WHERE barbeiro.nome IN ('Marcos', 'Theo', 'Joao', 'Thiago');
