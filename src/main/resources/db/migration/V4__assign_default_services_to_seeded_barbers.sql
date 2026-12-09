INSERT INTO servico (nome, duracao_minutos, preco, ativo)
SELECT servico_padrao.nome, servico_padrao.duracao_minutos, servico_padrao.preco, TRUE
FROM (
    VALUES
        ('Corte de cabelo', 60, 45.00),
        ('Barba', 60, 30.00),
        ('Corte + barba', 60, 70.00),
        ('Acabamento', 60, 15.00)
) AS servico_padrao(nome, duracao_minutos, preco)
WHERE NOT EXISTS (
    SELECT 1
    FROM servico
    WHERE servico.nome = servico_padrao.nome
);

INSERT INTO barbeiro_servico (barbeiro_id, servico_id)
SELECT barbeiro.id, servico.id
FROM barbeiro
CROSS JOIN servico
WHERE barbeiro.nome IN ('Marcos', 'Theo', 'Joao', 'Thiago')
  AND servico.nome IN ('Corte de cabelo', 'Barba', 'Corte + barba', 'Acabamento')
  AND NOT EXISTS (
      SELECT 1
      FROM barbeiro_servico
      WHERE barbeiro_servico.barbeiro_id = barbeiro.id
        AND barbeiro_servico.servico_id = servico.id
  );
