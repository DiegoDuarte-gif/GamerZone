package com.trabalhomontanha.gamerzone;

import com.trabalhomontanha.gamerzone.dao.DatabaseManager;
import com.trabalhomontanha.gamerzone.model.Game;
import com.trabalhomontanha.gamerzone.model.User;
import com.trabalhomontanha.gamerzone.service.AuthService;
import com.trabalhomontanha.gamerzone.service.GameService;
import com.trabalhomontanha.gamerzone.ui.ConsoleUI;
import java.util.*;

public class Main {
    private static final AuthService authService = new AuthService();
    private static final GameService gameService = new GameService();
    private static final Scanner scanner = new Scanner(System.in);
    private static User currentUser = null;

    // ────────────────────────────────────────────────────────────────────────
    // ENTRY POINT
    // ────────────────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        DatabaseManager.initializeDatabase();
        ConsoleUI.printBanner();

        // Seed games if DB is empty
        if (gameService.countGames() == 0) {
            ConsoleUI.printInfo("Banco de dados vazio. Fazendo sync inicial com a Steam API...");
            ConsoleUI.printInfo("(Isso pode levar ~2 minutos na primeira execução)");
            gameService.syncGamesFromSteam(30);
        }

        // Auth loop
        while (currentUser == null) {
            showAuthMenu();
        }

        // Main app loop
        while (true) {
            showMainMenu();
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // AUTH MENU
    // ────────────────────────────────────────────────────────────────────────
    private static void showAuthMenu() {
        ConsoleUI.printSectionHeader("ACESSO");
        ConsoleUI.printMenuOption("1", "Fazer Login");
        ConsoleUI.printMenuOption("2", "Criar Conta");
        ConsoleUI.printMenuOption("0", "Sair");
        System.out.println();
        String choice = readLine("Escolha: ");
        switch (choice) {
            case "1" -> doLogin();
            case "2" -> doRegister();
            case "0" -> {
                ConsoleUI.printInfo("Até logo!");
                DatabaseManager.close();
                System.exit(0);
            }
            default -> ConsoleUI.printError("Opção inválida.");
        }
    }

    private static void doLogin() {
        ConsoleUI.printSectionHeader("LOGIN");
        String username = readLine("Usuário: ");
        String password = ConsoleUI.promptPassword("Senha: ");
        User user = authService.login(username, password);
        if (user == null) {
            ConsoleUI.printError("Usuário ou senha inválidos.");
        } else {
            currentUser = user;
            ConsoleUI.printSuccess("Bem-vindo(a), " + user.getUsername() + "!");
        }
    }

    private static void doRegister() {
        ConsoleUI.printSectionHeader("CRIAR CONTA");
        String username = readLine("Usuário: ");
        String password = ConsoleUI.promptPassword("Senha (mín. 4 caracteres): ");
        if (password.length() < 4) {
            ConsoleUI.printError("Senha muito curta (mínimo 4 caracteres).");
            return;
        }
        boolean ok = authService.register(username, password);
        if (ok) {
            ConsoleUI.printSuccess("Conta criada com sucesso! Faça login para continuar.");
        } else {
            ConsoleUI.printError("Nome de usuário já existe ou inválido.");
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // MAIN MENU
    // ────────────────────────────────────────────────────────────────────────
    private static void showMainMenu() {
        ConsoleUI.printSectionHeader("MENU PRINCIPAL • " + currentUser.getUsername());
        ConsoleUI.printMenuOption("1", "Explorar Catálogo de Jogos");
        ConsoleUI.printMenuOption("2", "Pesquisar Jogo");
        ConsoleUI.printMenuOption("3", "Minha Biblioteca (" + gameService.getLibrary(currentUser.getId()).size() + " jogos)");
        ConsoleUI.printMenuOption("4", "Recomendações para Mim");
        ConsoleUI.printMenuOption("5", "Atualizar Catálogo (Steam API)");
        ConsoleUI.printMenuOption("0", "Sair / Trocar Conta");
        System.out.println();
        String choice = readLine("Escolha: ");
        switch (choice) {
            case "1" -> showCatalogue();
            case "2" -> showSearch();
            case "3" -> showLibrary();
            case "4" -> showRecommendations();
            case "5" -> doSync();
            case "0" -> {
                currentUser = null;
                ConsoleUI.printInfo("Sessão encerrada.");
            }
            default -> ConsoleUI.printError("Opção inválida.");
        }
    }

    // (O resto do código continua igual...)
    // Copie o restante do seu código antigo a partir daqui (showCatalogue, showSearch, etc.)