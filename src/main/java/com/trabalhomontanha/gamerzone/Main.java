package com.trabalhomontanha.gamerzone;

import com.trabalhomontanha.gamerzone.dao.DatabaseManager;
import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.model.GameRecommendation;
import com.trabalhomontanha.gamerzone.model.User;
import com.trabalhomontanha.gamerzone.service.AuthService;
import com.trabalhomontanha.gamerzone.service.GameService;
import com.trabalhomontanha.gamerzone.ui.ConsoleUI;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final AuthService authService = new AuthService();
    private static final GameService gameService = new GameService();
    private static final Scanner scanner = new Scanner(System.in);
    private static User currentUser;

    public static void main(String[] args) {
        DatabaseManager.initializeDatabase();
        ConsoleUI.printBanner();

        if (gameService.countGames() == 0) {
            ConsoleUI.printInfo("Banco de dados vazio. Sincronizando jogos da Steam...");
            gameService.syncGamesFromSteam(30);
        }

        while (true) {
            while (currentUser == null) {
                showAuthMenu();
            }
            showMainMenu();
        }
    }

    private static void showAuthMenu() {
        ConsoleUI.printSectionHeader("ACESSO");
        ConsoleUI.printMenuOption("1", "Fazer login");
        ConsoleUI.printMenuOption("2", "Criar conta");
        ConsoleUI.printMenuOption("0", "Sair");

        switch (readLine("Escolha: ")) {
            case "1" -> doLogin();
            case "2" -> doRegister();
            case "0" -> exit();
            default -> ConsoleUI.printError("Opcao invalida.");
        }
    }

    private static void doLogin() {
        ConsoleUI.printSectionHeader("LOGIN");
        String username = readLine("Usuario: ");
        String password = readPassword("Senha: ");
        User user = authService.login(username, password);
        if (user == null) {
            ConsoleUI.printError("Usuario ou senha invalidos.");
            return;
        }
        currentUser = user;
        ConsoleUI.printSuccess("Bem-vindo(a), " + user.getUsername() + "!");
    }

    private static void doRegister() {
        ConsoleUI.printSectionHeader("CRIAR CONTA");
        String username = readLine("Usuario: ");
        String password = readPassword("Senha (min. 4 caracteres): ");
        if (password.length() < 4) {
            ConsoleUI.printError("Senha muito curta.");
            return;
        }
        if (authService.register(username, password)) {
            ConsoleUI.printSuccess("Conta criada. Faca login para continuar.");
        } else {
            ConsoleUI.printError("Nome de usuario ja existe ou e invalido.");
        }
    }

    private static void showMainMenu() {
        ConsoleUI.printSectionHeader("MENU PRINCIPAL - " + currentUser.getUsername());
        ConsoleUI.printMenuOption("1", "Explorar catalogo de jogos");
        ConsoleUI.printMenuOption("2", "Pesquisar jogo");
        ConsoleUI.printMenuOption("3", "Minha biblioteca (" + gameService.getLibrary(currentUser.getId()).size() + " jogos)");
        ConsoleUI.printMenuOption("4", "Recomendacoes para mim");
        ConsoleUI.printMenuOption("5", "Sincronizar mais jogos (Steam API)");
        ConsoleUI.printMenuOption("0", "Sair / trocar conta");

        switch (readLine("Escolha: ")) {
            case "1" -> showCatalogue();
            case "2" -> showSearch();
            case "3" -> showLibrary();
            case "4" -> showRecommendations();
            case "5" -> doSync();
            case "0" -> {
                currentUser = null;
                ConsoleUI.printInfo("Sessao encerrada.");
            }
            default -> ConsoleUI.printError("Opcao invalida.");
        }
    }

    private static void showCatalogue() {
        showGameList("CATALOGO", gameService.getAllGames(), true);
    }

    private static void showSearch() {
        String term = readLine("Buscar por nome: ");
        showGameList("RESULTADOS", gameService.searchGames(term), true);
    }

    private static void showLibrary() {
        showGameList("MINHA BIBLIOTECA", gameService.getLibrary(currentUser.getId()), false);
    }

    private static void showRecommendations() {
        List<GameRecommendation> recommendations = gameService.getRecommendations(currentUser.getId());
        ConsoleUI.printSectionHeader("RECOMENDACOES");
        if (recommendations.isEmpty()) {
            ConsoleUI.printInfo("Nenhuma recomendacao encontrada.");
            return;
        }

        int page = 0;
        int pageSize = 10;
        while (true) {
            ConsoleUI.printRecommendationsPage(recommendations, currentUser.getId(), gameService, page, pageSize);
            System.out.println();
            ConsoleUI.printMenuOption("n", "Proxima pagina");
            ConsoleUI.printMenuOption("p", "Pagina anterior");
            ConsoleUI.printMenuOption("a", "Adicionar jogo a biblioteca");
            ConsoleUI.printMenuOption("0", "Voltar");

            String choice = readLine("Escolha: ").trim().toLowerCase();
            if ("0".equals(choice)) return;
            if ("n".equals(choice) && (page + 1) * pageSize < recommendations.size()) page++;
            else if ("p".equals(choice) && page > 0) page--;
            else if ("a".equals(choice)) addRecommendationToLibrary(recommendations);
            else ConsoleUI.printError("Opcao invalida.");
        }
    }

    private static void showGameList(String title, List<Game> games, boolean allowAdd) {
        ConsoleUI.printSectionHeader(title);
        if (games.isEmpty()) {
            ConsoleUI.printInfo("Nenhum jogo encontrado.");
            return;
        }

        int page = 0;
        int pageSize = 10;
        while (true) {
            ConsoleUI.printGamesPage(games, currentUser.getId(), gameService, page, pageSize);
            System.out.println();
            ConsoleUI.printMenuOption("n", "Proxima pagina");
            ConsoleUI.printMenuOption("p", "Pagina anterior");
            ConsoleUI.printMenuOption("a", allowAdd ? "Adicionar jogo a biblioteca" : "Remover jogo da biblioteca");
            ConsoleUI.printMenuOption("0", "Voltar");

            String choice = readLine("Escolha: ").trim().toLowerCase();
            if ("0".equals(choice)) return;
            if ("n".equals(choice) && (page + 1) * pageSize < games.size()) page++;
            else if ("p".equals(choice) && page > 0) page--;
            else if ("a".equals(choice)) toggleLibrary(games, allowAdd);
            else ConsoleUI.printError("Opcao invalida.");
        }
    }

    private static void toggleLibrary(List<Game> games, boolean add) {
        int index = readInt("Numero do jogo: ") - 1;
        if (index < 0 || index >= games.size()) {
            ConsoleUI.printError("Jogo invalido.");
            return;
        }

        Game game = games.get(index);
        boolean changed = add
            ? gameService.favoriteGame(currentUser.getId(), game.getAppId())
            : gameService.unfavoriteGame(currentUser.getId(), game.getAppId());

        if (changed) {
            ConsoleUI.printSuccess(add ? "Jogo adicionado a biblioteca." : "Jogo removido da biblioteca.");
        } else {
            ConsoleUI.printInfo(add ? "Esse jogo ja esta na biblioteca." : "Esse jogo nao estava na biblioteca.");
        }
    }

    private static void addRecommendationToLibrary(List<GameRecommendation> recommendations) {
        int index = readInt("Numero do jogo: ") - 1;
        if (index < 0 || index >= recommendations.size()) {
            ConsoleUI.printError("Jogo invalido.");
            return;
        }

        Game game = recommendations.get(index).getGame();
        boolean changed = gameService.favoriteGame(currentUser.getId(), game.getAppId());
        if (changed) {
            ConsoleUI.printSuccess("Jogo adicionado a biblioteca.");
        } else {
            ConsoleUI.printInfo("Esse jogo ja esta na biblioteca.");
        }
    }

    private static void doSync() {
        int count = readInt("Quantos jogos novos sincronizar? ");
        if (count <= 0) {
            ConsoleUI.printError("Informe um numero maior que zero.");
            return;
        }
        gameService.syncGamesFromSteam(count);
    }

    private static String readLine(String label) {
        System.out.print(label);
        return scanner.nextLine().trim();
    }

    private static String readPassword(String label) {
        return readLine(label);
    }

    private static int readInt(String label) {
        try {
            return Integer.parseInt(readLine(label));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void exit() {
        ConsoleUI.printInfo("Ate logo!");
        scanner.close();
        DatabaseManager.close();
        System.exit(0);
    }
}
