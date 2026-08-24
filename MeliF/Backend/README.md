# 🍯 MeliF — Plataforma de Análise Físico-Química de Méis

Aplicação **Spring Boot + Thymeleaf + MySQL** para registro, busca e exportação
de análises físico-químicas de mel, com base nos parâmetros do
**Instituto Adolf Lutz — Capítulo 7**.

---

## Pré-requisitos

Instale antes de começar:

1. **JDK 17** ou superior — [Adoptium Temurin](https://adoptium.net/)
2. **Maven** (ou use o Maven que vem embutido no VSCode/plugin Java)
3. **MySQL Server 8** (ou compatível) rodando localmente — pode instalar via
   [MySQL Installer](https://dev.mysql.com/downloads/installer/) ou Docker:
   ```bash
   docker run --name melif-mysql -e MYSQL_ROOT_PASSWORD=sua_senha_aqui -p 3306:3306 -d mysql:8
   ```
4. **VSCode** com as extensões (o projeto já sugere instalá-las automaticamente
   ao abrir a pasta — aceite quando aparecer o aviso, ou instale manualmente):
   - **Extension Pack for Java** (`vscjava.vscode-java-pack`)
   - **Spring Boot Extension Pack** (`vmware.vscode-spring-boot`)
   - **Lombok Annotations Support** (`vscjava.vscode-lombok`)

---

## 1. Configurar o banco de dados

Você **não precisa criar o banco manualmente** — a URL de conexão já usa
`createDatabaseIfNotExist=true`, então o schema `melif_db` é criado
automaticamente na primeira conexão (desde que o usuário do MySQL tenha
permissão para criar bancos).

Se preferir criar manualmente:
```sql
CREATE DATABASE melif_db CHARACTER SET utf8mb4;
```

## 2. Configurar as credenciais

Edite `src/main/resources/application.properties` e ajuste usuário/senha do
MySQL, **ou** (recomendado) defina variáveis de ambiente antes de rodar, sem
precisar editar o arquivo:

```bash
export DB_USERNAME=root
export DB_PASSWORD=sua_senha_aqui
```

No Windows (PowerShell):
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="sua_senha_aqui"
```

## 3. Abrir e rodar no VSCode

1. Abra esta pasta (`melif-backend`) no VSCode: `File > Open Folder...`
2. Aguarde o VSCode importar o projeto Maven (barra de status mostra
   "Java: importação de projetos" até terminar).
3. Rode de uma das formas:
   - Abra `src/main/java/br/edu/melif/MelifApplication.java` e clique em
     **Run** (▶) acima do método `main`.
   - Ou use a aba **Spring Boot Dashboard** (ícone na barra lateral) e clique
     em ▶ ao lado de `melif`.
   - Ou pelo terminal integrado:
     ```bash
     mvn spring-boot:run
     ```

A aplicação sobe em **http://localhost:8080**. As tabelas do MySQL são
criadas automaticamente pelo Hibernate (`ddl-auto=update`) no primeiro start.

## 4. Fazer login

Na primeira execução, um usuário administrador é criado automaticamente:

| E-mail | Senha |
|---|---|
| `admin@melif.edu.br` | `admin123` |

> Troque essa senha (ou crie outro admin e desative este) depois do primeiro
> acesso — veja a área **Administração** no menu.

Ou crie uma conta nova em **http://localhost:8080/auth/register**.

---

## Estrutura do projeto

```
src/main/java/br/edu/melif/
 ├─ config/         SecurityConfig (login/logout), DataInitializer (seed do admin)
 ├─ controller/     AuthController, DashboardController, AnalysisController, AdminController
 ├─ dto/            AnalysisFilterDTO
 ├─ model/          User, Analysis (entidades JPA)
 ├─ repository/     UserRepository, AnalysisRepository
 └─ service/        UserService, AnalysisService, AnalysisSpecification

src/main/resources/
 ├─ application.properties
 ├─ templates/       páginas Thymeleaf (auth, dashboard, analysis, admin)
 └─ static/css/      estilos (tema mel)
```

## Funcionalidades

- **Login/cadastro** com Spring Security (senhas com BCrypt)
- **Dashboard** com resumo das análises do usuário (ou de todos, se admin)
- **Nova análise**: formulário com todos os parâmetros do Cap. 7 do Instituto
  Adolf Lutz (umidade, açúcares redutores, HMF, atividade diastásica, pH etc.)
- **Busca/filtro** por código, ano, espécie e analista (admin)
- **Exportação para Excel (.xlsx)** dos resultados filtrados
- **Sala de aula**: visão do professor/admin sobre as análises de cada aluno
- **Administração**: gestão de usuários (criar / desativar)

## Solução de problemas

- **Erro de conexão com o MySQL**: confirme que o serviço está rodando
  (`mysql -u root -p` deve conectar) e que usuário/senha em
  `application.properties` (ou nas variáveis de ambiente) estão corretos.
- **Porta 8080 em uso**: defina `SERVER_PORT=8081` como variável de ambiente,
  ou edite `server.port` no `application.properties`.
- **Lombok não reconhecido no VSCode** (erros em `@Data`, `@RequiredArgsConstructor`):
  instale a extensão `vscjava.vscode-lombok` e recarregue a janela
  (`Developer: Reload Window`).
