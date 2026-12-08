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

Abra `http://localhost:8083/` para agendar um atendimento ou `http://localhost:8083/admin/login` para acessar o painel. A primeira tela permite cadastrar barbeiros e serviços; os horários só aparecem quando o profissional oferece o serviço e tem expediente configurado.

## Executar com Docker Compose

Configure as mesmas variáveis antes de iniciar os containers:

```powershell
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "defina-uma-senha-forte"
docker compose up --build
```

O Compose usa PostgreSQL e publica a aplicação em `http://localhost:8083`. Não coloque credenciais no código nem as versione.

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
