# Barber Pro

Aplicação web MVC em Spring Boot para barbearias. Inclui painel administrativo protegido e fluxo público de agendamento.

## Requisitos

- Java 21 ou superior
- Maven Wrapper incluído (baixa o Maven 3.9.9 na primeira execução)

## Executar localmente

Configure as credenciais administrativas no ambiente e inicie a aplicação:

```powershell
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "defina-uma-senha-forte"
.\mvnw.cmd spring-boot:run
```

O perfil local padrão usa H2 em memória. Sem `ADMIN_USERNAME` e `ADMIN_PASSWORD`, a aplicação inicia sem habilitar uma conta administrativa; as duas variáveis precisam ser informadas juntas. A senha é codificada com BCrypt em memória. Não há credenciais padrão.

Abra `http://localhost:8080/` para agendar um atendimento ou `http://localhost:8080/admin/login` para acessar o painel. A primeira tela permite cadastrar barbeiros e serviços; os horários só aparecem quando o profissional oferece o serviço e tem expediente configurado.

## Executar com Docker Compose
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


Configure as mesmas variáveis antes de iniciar os containers:

```powershell
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "defina-uma-senha-forte"
docker compose up --build
```

O Compose usa PostgreSQL e publica a aplicação em `http://localhost:8080`. Não coloque credenciais no código nem as versione.

## Funcionalidades

- Login administrativo com proteção das rotas e logout.
- Cadastro, edição e exclusão de barbeiros; cadastro inclui serviços, expediente, almoço e foto opcional.
- Cadastro e edição de serviços; desativação preserva o histórico.
- Bloqueios pontuais e recorrentes por barbeiro.
- Agendamento público com disponibilidade calculada a partir do expediente, almoço, bloqueios e agendamentos existentes.
- Painel de agenda e atualização de situação do agendamento; conclusão registra atendimento para fidelidade.
- Relatório por período com totais, status e receita dos atendimentos concluídos.
- Layout responsivo em português.

## Testes

```powershell
.\mvnw.cmd test
```

Os testes usam H2 em memória e cobrem autenticação, CRUD, agendamento, agenda, relatórios e validações.
