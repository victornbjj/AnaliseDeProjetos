# Relatório de decisões de implementação

**Projeto:** Barber Pro  
**Data:** 8 de dezembro de 2026  
**Branch de trabalho:** `feature/finalizacao-front`  
**Destino:** Pull request para `main`; nenhuma alteração foi aplicada diretamente em `main`.

## Resumo

O incremento transforma as telas administrativas existentes em fluxos utilizáveis e acrescenta um fluxo público de agendamento. As funcionalidades foram divididas em commits por etapa para facilitar revisão e aprovação independente. O sistema continua sendo uma aplicação Spring MVC com Thymeleaf, JPA e os modelos/repositórios que já existiam no projeto.

## Decisões por etapa

| Etapa | Decisão | Motivo e efeito |
|---|---|---|
| Execução local e documentação | Padronizar o acesso local em `8083`, atualizar README e alinhar Docker/Compose à mesma porta. | A aplicação já estava configurada para iniciar em `8083`; documentar e alinhar os pontos de entrada evita divergência entre execução local e container. |
| Autenticação administrativa | Usar Spring Security com formulário próprio, sessão e logout. Ler `ADMIN_USERNAME` e `ADMIN_PASSWORD` do ambiente; codificar a senha com BCrypt. | Evita credenciais embutidas no repositório. As rotas públicas de agendamento e assets permanecem acessíveis sem login; as demais exigem autenticação. Se apenas uma das variáveis de credencial estiver definida, a inicialização falha explicitamente. Se ambas estiverem vazias, não há conta administrativa habilitada. |
| Edição e remoção de barbeiros | Reutilizar o formulário existente para edição e adicionar exclusão por POST com confirmação visual. Atualizações substituem serviços e expediente e preservam a foto atual quando nenhuma foto nova é enviada. | Mantém consistência com o cadastro sem duplicar o formulário e permite alterar os dados configuráveis no mesmo fluxo. |
| Serviços | Permitir cadastro e edição e usar ativação/desativação, em vez de apagar o registro. | Serviços inativos deixam de ser oferecidos em novos agendamentos, mas permanecem disponíveis para referências históricas. |
| Bloqueios de horário | Oferecer bloqueio pontual por data e recorrente por dia da semana, sempre associado a um barbeiro. Alterações são feitas por POST; a listagem permite remover bloqueios. | Abrange indisponibilidades excepcionais e recorrentes sem exigir telas ou estruturas de calendário adicionais. |
| Agendamento público | Disponibilizar seleção de serviço, barbeiro e data; listar horários calculados com base no expediente, intervalo de almoço, duração, bloqueios e agendamentos existentes. Confirmar a disponibilidade novamente no POST antes de persistir. | Reduz horários inválidos e impede que o cliente confirme uma opção que já não está disponível na validação do servidor. O cliente é associado pelo e-mail normalizado; a confirmação usa um token de acesso aleatório. |
| Agenda e gestão de agendamentos | Criar consultas por data e permitir concluir, registrar falta ou cancelar um agendamento confirmado. | Mantém o ciclo operacional do atendimento próximo dos estados já definidos no domínio. A conclusão incrementa o contador de fidelidade existente. |
| Relatórios | Calcular totais por status e receita a partir dos atendimentos concluídos dentro de um intervalo de datas. | Usa dados já persistidos e evita introduzir uma camada de analytics externa. |
| Responsividade | Adaptar navegação, cartões, formulários e ações para telas estreitas, preservando a identidade visual existente. | Mantém o padrão visual do projeto e torna os fluxos administrativos e públicos utilizáveis em dispositivos móveis. |
| Persistência para desenvolvimento e testes | Manter H2 para execução local/testes e PostgreSQL no Docker Compose. | Permite iniciar e validar o projeto localmente sem exigir um servidor PostgreSQL, mantendo o caminho de execução com PostgreSQL documentado. |

## Validação realizada

- `.\mvnw.cmd test`: **22 testes aprovados**, sem falhas ou erros.
- Verificadas as rotas públicas de agendamento, login, CSS e a exigência de autenticação nas rotas administrativas.
- Os testes cobrem login válido/inválido, proteção de rotas, cadastro/edição/remoção de barbeiros, administração de serviços, bloqueios, disponibilidade e confirmação de agendamento, agenda, fidelidade e relatórios.
- `git diff --check` passou sem problemas de whitespace antes do envio da branch.

## Pontos que precisam de atenção na revisão

1. **Concorrência de agendamentos:** a confirmação verifica a disponibilidade antes de inserir, mas a consulta e a gravação não são protegidas por bloqueio transacional ou restrição única. Duas requisições simultâneas podem tentar ocupar o mesmo horário.
2. **Isolamento por barbeiro na disponibilidade:** a consulta diária usada para validar horários carrega agendamentos de todos os profissionais, e a verificação de sobreposição não compara o barbeiro do agendamento. Assim, um agendamento de outro profissional pode ocultar um horário livre. Deve ser corrigido antes de considerar a disponibilidade pronta para produção.
3. **Remoção de barbeiro com histórico:** a ação implementada é exclusão física. As relações com agendamentos podem impedir a exclusão por integridade referencial; não foi introduzida desativação/arquivamento de barbeiro.
4. **Receita histórica:** o relatório usa o preço atual do serviço associado ao atendimento concluído. Não há snapshot de preço no agendamento, portanto uma alteração futura do preço do serviço pode alterar o valor apresentado para períodos anteriores.
5. **Credenciais administrativas:** o usuário é mantido em memória e configurado por ambiente; não existe cadastro persistente, gestão de múltiplos administradores, recuperação de senha ou expiração de sessão configurável.
6. **Dados locais:** o perfil local usa H2 em memória; os registros são perdidos ao reiniciar a aplicação. O uso de PostgreSQL persistente está previsto no Compose.

## Commits enviados na branch

| Commit | Etapa |
|---|---|
| `923d80f` | Documentação e execução local |
| `9c67368` | Autenticação administrativa |
| `cb11204` | Edição e remoção de barbeiros |
| `85a54e7` | Administração de serviços |
| `31658b2` | Bloqueios de horário |
| `a9d683d` | Agendamento público |
| `2ea5771` | Agenda e gestão de agendamentos |
| `67beb5c` | Relatórios |
| `a23a780` | Ajustes responsivos |
| `f23e673` | Testes dos fluxos |

