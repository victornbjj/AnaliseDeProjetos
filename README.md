# Barber Pro — primeiro incremento

Aplicação web MVC Spring Boot para iniciar o painel administrativo de uma barbearia. Esta etapa implementa as telas administrativas e o cadastro persistente de profissionais, serviços associados, expediente semanal e intervalo de almoço. O fluxo de agendamento do cliente continua sem conta ou login.

## Requisitos

- Java 21 ou superior
- O Maven Wrapper incluído (baixa o Maven 3.9.9 na primeira execução)

## Executar localmente

```powershell
.\mvnw.cmd spring-boot:run
```

Acesse `http://localhost:8080/admin/login` para a tela de acesso administrativo ou `http://localhost:8080/admin/barbeiros/novo` para cadastrar um profissional. A listagem fica em `http://localhost:8080/admin/barbeiros`.

O login administrativo é apenas a tela visual nesta etapa. A autenticação ainda não foi implementada e o formulário fica desabilitado; não há credenciais padrão nem sucesso simulado. As rotas administrativas ainda não devem ser publicadas em ambiente acessível pela internet.

## API REST

JSON em `/api`. Datas no formato ISO (`2026-12-10`, `2026-12-10T14:30:00`, `14:30`). Erros voltam como ProblemDetail (`application/problem+json`, mensagem em `detail`): 400 para dados inválidos, 404 para registro inexistente e 409 quando uma regra de negócio impede a ação (horário ocupado, prazo vencido, status que não permite).

Cliente (sem login; o agendamento é identificado pelo token do link):

| Método | Rota | Corpo / parâmetros | Requisito |
|---|---|---|---|
| GET | `/api/servicos` | `?barbeiroId=` opcional | RF03 |
| GET | `/api/horarios` | `?servicoId=&data=` e `barbeiroId=` opcional (sem ele, qualquer barbeiro) | RF04 |
| POST | `/api/agendamentos` | `{barbeiroId?, servicoId, dataHora, nome, telefone, email}` → 201 com `token` | RF05/RF06 |
| GET | `/api/agendamentos/{token}` | — | RF10 |
| POST | `/api/agendamentos/{token}/cancelar` | — | RF08 |
| POST | `/api/agendamentos/{token}/remarcar` | `{novoHorario}` | RF09 |
| POST | `/api/agendamentos/{token}/avaliacao` | `{nota, comentario?}` | RF19 |

Administração (`/api/admin/**`, **ainda sem autenticação**):

| Método | Rota | Corpo / parâmetros | Requisito |
|---|---|---|---|
| GET | `/api/admin/agenda` | `?inicio=` e `fim=`, `barbeiroId=` opcionais | RF16 |
| POST | `/api/admin/agendamentos/{id}/concluir` | — | RF16/RF20 |
| POST | `/api/admin/agendamentos/{id}/falta` | — | RF16 |
| POST | `/api/admin/servicos` | `{nome, duracaoMinutos, preco}` | RF11 |
| POST | `/api/admin/servicos/{id}/inativar` | — | RF11 |
| POST | `/api/admin/bloqueios/pontuais` | `{barbeiroId, inicio, fim}` | RF17 |
| POST | `/api/admin/bloqueios/recorrentes` | `{barbeiroId, diaSemana (1=seg … 7=dom), inicio, fim}` | RF17 |
| DELETE | `/api/admin/bloqueios/{id}` | — | RF17 |


## Testes

```powershell
.\mvnw.cmd test
```

Os testes usam um banco H2 em memória.

## Escopo desta etapa

Implementados: página de login indicativa sem autenticação falsa; formulário e listagem de barbeiros; validação de nome, serviços, dias/horários e almoço; upload opcional de foto; persistência via JPA/H2; layouts responsivos em português. Ainda não implementados: autenticação administrativa, gerenciamento de serviços, agendamento de clientes, agenda, notificações e relatórios.
